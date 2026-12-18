// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.android.updates

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Instant
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Test

class GitHubReleaseClientTest {

  private lateinit var server: HttpServer
  private lateinit var baseUrl: String
  private lateinit var client: GitHubReleaseClient

  @Before
  fun setUp() {
    server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.start()
    baseUrl = "http://127.0.0.1:${server.address.port}"
    val okHttp = OkHttpClient.Builder()
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
    client = GitHubReleaseClient(
      okHttpClient = okHttp,
      apiBaseUrl = baseUrl,
      webBaseUrl = baseUrl,
    )
  }

  @After
  fun tearDown() {
    server.stop(0)
  }

  @Test
  fun etag304NotModified_reusesCachedReleaseWithoutError() {
    val requestCount = AtomicInteger(0)
    val lastIfNoneMatch = AtomicReference<String?>()

    server.createContext("/repos/Cobolt78/Campfire/releases") { exchange ->
      val call = requestCount.incrementAndGet()
      lastIfNoneMatch.set(exchange.requestHeaders.getFirst("If-None-Match"))
      if (call == 1) {
        val body = """
          [
            {
              "tag_name": "v1.3.1-rc4",
              "name": "Campfire v1.3.1-rc4",
              "draft": false,
              "prerelease": true,
              "html_url": "https://github.com/Cobolt78/Campfire/releases/tag/v1.3.1-rc4",
              "published_at": "2026-12-07T02:00:00Z",
              "body": "Changelog notes",
              "assets": [
                {
                  "name": "campfire-standard-release.apk",
                  "browser_download_url": "https://example.test/campfire-standard-release.apk",
                  "size": 20152385
                }
              ]
            }
          ]
        """.trimIndent().toByteArray()
        exchange.responseHeaders.add("ETag", "\"etag-rc4\"")
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
      } else {
        exchange.sendResponseHeaders(304, -1)
        exchange.close()
      }
    }

    val first = client.fetchBestCandidate(
      repo = "Cobolt78/Campfire",
      currentVersionCode = 1030102L,
      userAgent = "Campfire/1.3.1-rc2",
      isFoss = false,
      isPrereleaseBuild = true,
      force = true,
    )
    assertThat(first).isInstanceOf<FetchResult.Success>()
    assertThat((first as FetchResult.Success).candidate?.versionName).isEqualTo("1.3.1-rc4")

    val second = client.fetchBestCandidate(
      repo = "Cobolt78/Campfire",
      currentVersionCode = 1030102L,
      userAgent = "Campfire/1.3.1-rc2",
      isFoss = false,
      isPrereleaseBuild = true,
      force = true,
    )
    assertThat(lastIfNoneMatch.get()).isEqualTo("\"etag-rc4\"")
    assertThat(second).isInstanceOf<FetchResult.Success>()
    val candidate = (second as FetchResult.Success).candidate
    assertThat(candidate).isNotNull()
    assertThat(candidate!!.versionCode).isEqualTo(1030104L)
    assertThat(candidate.downloadUrl).isEqualTo("https://example.test/campfire-standard-release.apk")
  }

  @Test
  fun http403RateLimit_fallsBackToAtomAndExpandedAssetsForRcBuilds() {
    server.createContext("/repos/Cobolt78/Campfire/releases") { exchange ->
      val body = """{"message":"API rate limit exceeded"}""".toByteArray()
      exchange.sendResponseHeaders(403, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }

    server.createContext("/Cobolt78/Campfire/releases.atom") { exchange ->
      val atom = """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom">
          <entry>
            <id>tag:github.com,2008:Repository/1/v1.3.1-rc4</id>
            <updated>2026-12-07T02:10:00Z</updated>
            <link rel="alternate" type="text/html" href="$baseUrl/Cobolt78/Campfire/releases/tag/v1.3.1-rc4"/>
            <title>Campfire v1.3.1-rc4</title>
            <content type="html">&lt;h3&gt;Fixes&lt;/h3&gt;&lt;ul&gt;&lt;li&gt;Added &amp;amp; verified fallback&lt;/li&gt;&lt;/ul&gt;</content>
          </entry>
          <entry>
            <id>tag:github.com,2008:Repository/1/v1.3.1-rc3</id>
            <updated>2026-12-07T01:32:56Z</updated>
            <link rel="alternate" type="text/html" href="$baseUrl/Cobolt78/Campfire/releases/tag/v1.3.1-rc3"/>
            <title>Campfire v1.3.1-rc3</title>
            <content type="html">&lt;p&gt;Older&lt;/p&gt;</content>
          </entry>
        </feed>
      """.trimIndent().toByteArray()
      exchange.sendResponseHeaders(200, atom.size.toLong())
      exchange.responseBody.use { it.write(atom) }
    }

    server.createContext("/Cobolt78/Campfire/releases/expanded_assets/v1.3.1-rc4") { exchange ->
      val html = """
        <ul>
          <li><a href="/Cobolt78/Campfire/releases/download/v1.3.1-rc4/campfire-foss-release.apk">FOSS</a></li>
          <li><a href="/Cobolt78/Campfire/releases/download/v1.3.1-rc4/campfire-standard-release.apk">Standard</a></li>
          <li><a href="/Cobolt78/Campfire/releases/download/v1.3.1-rc4/custom_changes.patch">Patch</a></li>
        </ul>
      """.trimIndent().toByteArray()
      exchange.sendResponseHeaders(200, html.size.toLong())
      exchange.responseBody.use { it.write(html) }
    }

    val standardResult = client.fetchBestCandidate(
      repo = "Cobolt78/Campfire",
      currentVersionCode = 1030102L,
      userAgent = "Campfire/1.3.1-rc2",
      isFoss = false,
      isPrereleaseBuild = true,
      force = true,
    )
    assertThat(standardResult).isInstanceOf<FetchResult.Success>()
    val standardCandidate = (standardResult as FetchResult.Success).candidate
    assertThat(standardCandidate).isNotNull()
    assertThat(standardCandidate!!.versionCode).isEqualTo(1030104L)
    assertThat(standardCandidate.versionName).isEqualTo("1.3.1-rc4")
    assertThat(standardCandidate.downloadUrl)
      .isEqualTo("$baseUrl/Cobolt78/Campfire/releases/download/v1.3.1-rc4/campfire-standard-release.apk")
    assertThat(standardCandidate.publishedAt).isEqualTo(Instant.parse("2026-12-07T02:10:00Z"))
    assertThat(standardCandidate.releaseNotes.orEmpty()).contains("Added & verified fallback")

    val fossResult = client.fetchBestCandidate(
      repo = "Cobolt78/Campfire",
      currentVersionCode = 1030102L,
      userAgent = "Campfire/1.3.1-rc2",
      isFoss = true,
      isPrereleaseBuild = true,
      force = true,
    )
    val fossCandidate = (fossResult as FetchResult.Success).candidate
    assertThat(fossCandidate?.downloadUrl)
      .isEqualTo("$baseUrl/Cobolt78/Campfire/releases/download/v1.3.1-rc4/campfire-foss-release.apk")
  }

  @Test
  fun http429RateLimit_stableBuildUsesLatestRedirectAndIgnoresPrereleases() {
    server.createContext("/repos/Cobolt78/Campfire/releases") { exchange ->
      exchange.sendResponseHeaders(429, 0)
      exchange.close()
    }

    server.createContext("/Cobolt78/Campfire/releases/latest") { exchange ->
      exchange.responseHeaders.add("Location", "$baseUrl/Cobolt78/Campfire/releases/tag/v1.3.1-rc4")
      exchange.sendResponseHeaders(302, -1)
      exchange.close()
    }

    server.createContext("/Cobolt78/Campfire/releases/tag/v1.3.1-rc4") { exchange ->
      val body = "<html>ok</html>".toByteArray()
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }

    val result = client.fetchBestCandidate(
      repo = "Cobolt78/Campfire",
      currentVersionCode = 1030099L,
      userAgent = "Campfire/1.3.0",
      isFoss = false,
      isPrereleaseBuild = false,
      force = true,
    )
    assertThat(result).isInstanceOf<FetchResult.Success>()
    assertThat((result as FetchResult.Success).candidate).isNull()
  }

  @Test
  fun parseVersionCode_rejectsNonRcPrereleasesAndOutOfBoundsSegments() {
    assertThat(GitHubReleaseClient.parseVersionCode("v1.3.3-rc4")).isEqualTo(1030304L)
    assertThat(GitHubReleaseClient.parseVersionCode("v1.3.3")).isEqualTo(1030399L)
    assertThat(GitHubReleaseClient.parseVersionCode("v1.3.3-test1")).isNull()
    assertThat(GitHubReleaseClient.parseVersionCode("v1.3.3-beta1")).isNull()
    assertThat(GitHubReleaseClient.parseVersionCode("v1.3.100")).isNull()
    assertThat(GitHubReleaseClient.parseVersionCode("v1.100.0")).isNull()
    assertThat(GitHubReleaseClient.parseVersionCode("v1.3.3-rc0")).isNull()
  }

  @Test
  fun parseApiReleases_extractsSha256DigestAndRejectsUnflaggedPrereleaseTagsForStable() {
    val digest = "a".repeat(64)
    val json = """
      [
        {
          "tag_name": "v1.3.5-rc1",
          "name": "Campfire v1.3.5-rc1",
          "draft": false,
          "prerelease": false,
          "assets": [
            {
              "name": "campfire-standard-release.apk",
              "browser_download_url": "https://github.com/Cobolt78/Campfire/releases/download/v1.3.5-rc1/campfire-standard-release.apk",
              "digest": "sha256:$digest",
              "size": 123456
            }
          ]
        },
        {
          "tag_name": "v1.3.4",
          "name": "Campfire v1.3.4",
          "draft": false,
          "prerelease": false,
          "assets": [
            {
              "name": "campfire-standard-release.apk",
              "browser_download_url": "https://github.com/Cobolt78/Campfire/releases/download/v1.3.4/campfire-standard-release.apk",
              "digest": "sha256:$digest",
              "size": 123456
            }
          ]
        }
      ]
    """.trimIndent()

    val stable = GitHubReleaseClient.parseApiReleases(
      jsonString = json,
      currentVersionCode = 1030299L,
      isPrereleaseBuild = false,
      isFoss = false,
    )
    assertThat(stable?.versionName).isEqualTo("1.3.4")
    assertThat(stable?.sha256Digest).isEqualTo(digest)
  }
}
