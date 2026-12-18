// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.android.updates

import app.campfire.core.logging.LogPriority
import app.campfire.core.logging.bark
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.time.Instant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource

internal data class ReleaseCandidate(
  val versionCode: Long,
  val versionName: String,
  val downloadUrl: String,
  val htmlUrl: String?,
  val sizeBytes: Long?,
  val publishedAt: Instant?,
  val releaseNotes: String?,
  val sha256Digest: String? = null,
)

internal data class ReleaseAsset(
  val name: String,
  val downloadUrl: String,
  val sizeBytes: Long? = null,
  val sha256Digest: String? = null,
)

internal data class AtomReleaseEntry(
  val tagName: String,
  val title: String,
  val htmlUrl: String?,
  val publishedAt: Instant?,
  val releaseNotes: String?,
)

internal sealed interface FetchResult {
  data class Success(val candidate: ReleaseCandidate?) : FetchResult
  data class HttpError(val code: Int) : FetchResult
}

internal class GitHubReleaseClient(
  private val okHttpClient: OkHttpClient,
  private val apiBaseUrl: String = GITHUB_API_BASE_URL,
  private val webBaseUrl: String = GITHUB_WEB_BASE_URL,
) {

  @Volatile
  private var cachedReleasesEtag: String? = null

  @Volatile
  private var cachedReleasesJson: String? = null

  fun fetchBestCandidate(
    repo: String,
    currentVersionCode: Long,
    userAgent: String,
    isFoss: Boolean,
    isPrereleaseBuild: Boolean,
    force: Boolean,
  ): FetchResult {
    val apiUrl = "${apiBaseUrl.trimEnd('/')}/repos/$repo/releases?per_page=10"
    val previousJson = cachedReleasesJson
    val previousEtag = cachedReleasesEtag

    val request = Request.Builder()
      .url(apiUrl)
      .header("Accept", "application/vnd.github+json")
      .header("User-Agent", userAgent)
      .apply {
        if (previousEtag != null && previousJson != null) {
          header("If-None-Match", previousEtag)
        }
        if (force) {
          cacheControl(CacheControl.FORCE_NETWORK)
        }
      }
      .build()

    return okHttpClient.newCall(request).execute().use { response ->
      when {
        response.code == 304 && previousJson != null -> {
          val candidate = parseApiReleases(
            jsonString = previousJson,
            currentVersionCode = currentVersionCode,
            isPrereleaseBuild = isPrereleaseBuild,
            isFoss = isFoss,
          )
          FetchResult.Success(candidate)
        }

        response.isSuccessful -> {
          val jsonString = response.body.string().trim()
          cachedReleasesJson = jsonString
          cachedReleasesEtag = response.header("ETag")
          val candidate = parseApiReleases(
            jsonString = jsonString,
            currentVersionCode = currentVersionCode,
            isPrereleaseBuild = isPrereleaseBuild,
            isFoss = isFoss,
          )
          FetchResult.Success(candidate)
        }

        response.code == 403 || response.code == 429 -> {
          bark(LogPriority.WARN) {
            "GitHub Releases API returned HTTP ${response.code}; falling back to web release feed"
          }
          fetchCandidateFromWeb(
            repo = repo,
            currentVersionCode = currentVersionCode,
            userAgent = userAgent,
            isFoss = isFoss,
            isPrereleaseBuild = isPrereleaseBuild,
            force = force,
          )
        }

        else -> {
          bark(LogPriority.WARN) { "GitHub Releases API returned HTTP ${response.code}" }
          FetchResult.HttpError(response.code)
        }
      }
    }
  }

  private fun fetchCandidateFromWeb(
    repo: String,
    currentVersionCode: Long,
    userAgent: String,
    isFoss: Boolean,
    isPrereleaseBuild: Boolean,
    force: Boolean,
  ): FetchResult {
    val cleanWebBase = webBaseUrl.trimEnd('/')
    if (!isPrereleaseBuild) {
      val latestRequest = Request.Builder()
        .url("$cleanWebBase/$repo/releases/latest")
        .header("User-Agent", userAgent)
        .apply {
          if (force) {
            cacheControl(CacheControl.FORCE_NETWORK)
          }
        }
        .build()

      var latestTag = ""
      var latestHtmlUrl: String? = null
      okHttpClient.newCall(latestRequest).execute().use { latestResponse ->
        if (!latestResponse.isSuccessful) {
          return FetchResult.HttpError(latestResponse.code)
        }
        val finalUrl = latestResponse.request.url
        val segments = finalUrl.pathSegments
        val tagIdx = segments.indexOf("tag")
        if (tagIdx >= 0 && tagIdx + 1 < segments.size) {
          latestTag = segments[tagIdx + 1].trim()
          latestHtmlUrl = finalUrl.toString()
        }
      }

      if (latestTag.isBlank() || isPrereleaseTag(latestTag)) {
        return FetchResult.Success(null)
      }

      val vCode = parseVersionCode(latestTag) ?: return FetchResult.Success(null)
      if (vCode <= currentVersionCode) {
        return FetchResult.Success(null)
      }

      val assetsResult = fetchExpandedAssets(repo, latestTag, userAgent, force)
        ?: return FetchResult.HttpError(502)
      val matchedAsset = selectMatchingAsset(assetsResult, isFoss)
        ?: return FetchResult.Success(null)

      val atomEntry = runCatching { fetchAtomEntries(repo, userAgent, force) }
        .getOrNull()
        ?.firstOrNull { it.tagName == latestTag }

      val vName = parseVersionName(latestTag).ifEmpty { latestTag.removePrefix("v") }
      return FetchResult.Success(
        ReleaseCandidate(
          versionCode = vCode,
          versionName = vName,
          downloadUrl = matchedAsset.downloadUrl,
          htmlUrl = atomEntry?.htmlUrl ?: latestHtmlUrl ?: "$cleanWebBase/$repo/releases/tag/$latestTag",
          sizeBytes = matchedAsset.sizeBytes,
          publishedAt = atomEntry?.publishedAt,
          releaseNotes = atomEntry?.releaseNotes,
        ),
      )
    }

    val atomRequest = Request.Builder()
      .url("$cleanWebBase/$repo/releases.atom")
      .header("Accept", "application/atom+xml, application/xml")
      .header("User-Agent", userAgent)
      .apply {
        if (force) {
          cacheControl(CacheControl.FORCE_NETWORK)
        }
      }
      .build()

    val entries = okHttpClient.newCall(atomRequest).execute().use { atomResponse ->
      if (!atomResponse.isSuccessful) {
        return FetchResult.HttpError(atomResponse.code)
      }
      parseAtomEntries(atomResponse.body.string())
    }

    val rankedCandidates = entries.mapNotNull { entry ->
      val vCode = parseVersionCode(entry.tagName) ?: parseVersionCode(entry.title) ?: return@mapNotNull null
      if (vCode <= currentVersionCode) return@mapNotNull null
      entry to vCode
    }.sortedByDescending { it.second }

    var sawAssetFetchFailure = false
    for ((entry, vCode) in rankedCandidates) {
      val assets = fetchExpandedAssets(repo, entry.tagName, userAgent, force)
      if (assets == null) {
        sawAssetFetchFailure = true
        continue
      }
      val matchedAsset = selectMatchingAsset(assets, isFoss) ?: continue
      val vName = parseVersionName(entry.tagName)
        .ifEmpty { parseVersionName(entry.title) }
        .ifEmpty { entry.tagName.removePrefix("v") }
      return FetchResult.Success(
        ReleaseCandidate(
          versionCode = vCode,
          versionName = vName,
          downloadUrl = matchedAsset.downloadUrl,
          htmlUrl = entry.htmlUrl ?: "$cleanWebBase/$repo/releases/tag/${entry.tagName}",
          sizeBytes = matchedAsset.sizeBytes,
          publishedAt = entry.publishedAt,
          releaseNotes = entry.releaseNotes,
        ),
      )
    }

    return if (sawAssetFetchFailure) {
      FetchResult.HttpError(502)
    } else {
      FetchResult.Success(null)
    }
  }

  private fun fetchAtomEntries(
    repo: String,
    userAgent: String,
    force: Boolean,
  ): List<AtomReleaseEntry> {
    val cleanWebBase = webBaseUrl.trimEnd('/')
    val request = Request.Builder()
      .url("$cleanWebBase/$repo/releases.atom")
      .header("Accept", "application/atom+xml, application/xml")
      .header("User-Agent", userAgent)
      .apply {
        if (force) {
          cacheControl(CacheControl.FORCE_NETWORK)
        }
      }
      .build()
    return okHttpClient.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return emptyList()
      parseAtomEntries(response.body.string())
    }
  }

  private fun fetchExpandedAssets(
    repo: String,
    tagName: String,
    userAgent: String,
    force: Boolean,
  ): List<ReleaseAsset>? {
    val cleanWebBase = webBaseUrl.trimEnd('/')
    val request = Request.Builder()
      .url("$cleanWebBase/$repo/releases/expanded_assets/$tagName")
      .header("User-Agent", userAgent)
      .apply {
        if (force) {
          cacheControl(CacheControl.FORCE_NETWORK)
        }
      }
      .build()
    return okHttpClient.newCall(request).execute().use { response ->
      if (!response.isSuccessful) return null
      parseExpandedAssets(response.body.string(), cleanWebBase)
    }
  }

  companion object {
    const val GITHUB_API_BASE_URL = "https://api.github.com"
    const val GITHUB_WEB_BASE_URL = "https://github.com"

    private val VERSION_CODE_REGEX = Regex(
      """(?:^|[^\w.-])v?(\d+)\.(\d+)\.(\d+)(?:[.-]rc(\d+))?(?=$|[^\w.-])""",
      RegexOption.IGNORE_CASE,
    )
    private val VERSION_NAME_REGEX = Regex(
      """(?:^|[^\w.-])v?(\d+\.\d+\.\d+(?:[.-]rc\d+)?)(?=$|[^\w.-])""",
      RegexOption.IGNORE_CASE,
    )
    private val PRERELEASE_TAG_REGEX = Regex("""-(?:rc|test|alpha|beta)(?:\d+|$|\b)""", RegexOption.IGNORE_CASE)
    private val EXPANDED_ASSET_HREF_REGEX = Regex(
      """href="((?:https://[^"]+)?/[^"]+/releases/download/[^"]+\.apk)"""",
      RegexOption.IGNORE_CASE,
    )

    fun parseVersionCode(raw: String): Long? {
      val match = VERSION_CODE_REGEX.find(raw) ?: return null
      val (major, minor, patch, rc) = match.destructured
      val majorInt = major.toIntOrNull() ?: return null
      val minorInt = minor.toIntOrNull() ?: return null
      val patchInt = patch.toIntOrNull() ?: return null
      if (minorInt !in 0..99 || patchInt !in 0..99) return null
      val rcCode = if (rc.isEmpty()) 99 else rc.toIntOrNull() ?: return null
      if (rcCode !in 1..99) return null
      return majorInt.toLong() * 1_000_000L +
        minorInt.toLong() * 10_000L +
        patchInt.toLong() * 100L +
        rcCode.toLong()
    }

    fun parseVersionName(raw: String): String {
      val match = VERSION_NAME_REGEX.find(raw)
      return match?.groupValues?.get(1) ?: ""
    }

    fun isPrereleaseTag(tagName: String): Boolean = PRERELEASE_TAG_REGEX.containsMatchIn(tagName)

    fun selectMatchingAsset(assets: List<ReleaseAsset>, isFoss: Boolean): ReleaseAsset? {
      for (asset in assets) {
        val assetName = asset.name.lowercase()
        if (!assetName.endsWith(".apk")) continue
        if (isFoss && assetName.contains("foss")) {
          return asset
        } else if (!isFoss && (assetName.contains("standard") || !assetName.contains("foss"))) {
          return asset
        }
      }
      return null
    }

    fun parseApiReleases(
      jsonString: String,
      currentVersionCode: Long,
      isPrereleaseBuild: Boolean,
      isFoss: Boolean,
    ): ReleaseCandidate? {
      if (jsonString.isBlank()) return null
      val releasesArray: JsonArray = runCatching { Json.parseToJsonElement(jsonString).jsonArray }
        .getOrNull() ?: return null
      if (releasesArray.isEmpty()) return null

      var best: ReleaseCandidate? = null
      for (element in releasesArray) {
        val releaseJson = element as? JsonObject ?: continue
        if (releaseJson["draft"]?.jsonPrimitive?.booleanOrNull == true) continue
        val tagName = releaseJson["tag_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val releaseName = releaseJson["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (
          !isPrereleaseBuild &&
          (releaseJson["prerelease"]?.jsonPrimitive?.booleanOrNull == true || isPrereleaseTag(tagName))
        ) {
          continue
        }
        val vCode = parseVersionCode(tagName) ?: parseVersionCode(releaseName) ?: continue

        if (vCode <= currentVersionCode) continue
        if (best != null && vCode <= best.versionCode) continue

        val assetsArray = releaseJson["assets"] as? JsonArray ?: continue
        val assets = assetsArray.mapNotNull { assetElem ->
          val obj = assetElem as? JsonObject ?: return@mapNotNull null
          val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
          val downloadUrl = obj["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
          if (name.isBlank() || downloadUrl.isBlank()) return@mapNotNull null
          val size = obj["size"]?.jsonPrimitive?.longOrNull?.takeIf { it > 0L }
          val sha256 = obj["digest"]?.jsonPrimitive?.contentOrNull
            ?.removePrefix("sha256:")
            ?.lowercase()
            ?.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
          ReleaseAsset(name = name, downloadUrl = downloadUrl, sizeBytes = size, sha256Digest = sha256)
        }

        val matched = selectMatchingAsset(assets, isFoss) ?: continue
        val vName = parseVersionName(tagName)
          .ifEmpty { parseVersionName(releaseName) }
          .ifEmpty { tagName.removePrefix("v") }

        best = ReleaseCandidate(
          versionCode = vCode,
          versionName = vName,
          downloadUrl = matched.downloadUrl,
          htmlUrl = releaseJson["html_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
          sizeBytes = matched.sizeBytes,
          publishedAt = releaseJson["published_at"]?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Instant.parse(it) }.getOrNull() },
          releaseNotes = releaseJson["body"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
          sha256Digest = matched.sha256Digest,
        )
      }
      return best
    }

    fun parseExpandedAssets(html: String, webBaseUrl: String): List<ReleaseAsset> {
      val cleanBase = webBaseUrl.trimEnd('/')
      val seen = linkedSetOf<String>()
      return buildList {
        for (match in EXPANDED_ASSET_HREF_REGEX.findAll(html)) {
          val rawHref = match.groupValues[1].trim()
          val fullUrl = if (rawHref.startsWith("https://")) {
            rawHref
          } else {
            "$cleanBase$rawHref"
          }
          if (!seen.add(fullUrl)) continue
          val name = fullUrl.substringAfterLast('/').substringBefore('?')
          if (name.isNotBlank()) {
            add(ReleaseAsset(name = name, downloadUrl = fullUrl))
          }
        }
      }
    }

    fun parseAtomEntries(xml: String): List<AtomReleaseEntry> {
      if (xml.isBlank()) return emptyList()
      val doc = runCatching {
        val factory = DocumentBuilderFactory.newInstance().apply {
          isNamespaceAware = false
          runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
          runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
          runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
      }.getOrNull() ?: return emptyList()

      val entryNodes = doc.getElementsByTagName("entry")
      return buildList {
        for (i in 0 until entryNodes.length) {
          val entry = entryNodes.item(i) as? Element ?: continue
          val id = entry.firstChildText("id").orEmpty()
          val title = entry.firstChildText("title").orEmpty()
          val updated = entry.firstChildText("updated")
          val content = entry.firstChildText("content")
          val linkHref = entry.findAlternateLinkHref()

          val tagName = when {
            !linkHref.isNullOrBlank() && linkHref.contains("/releases/tag/") -> {
              linkHref.substringAfterLast("/releases/tag/").substringBefore('?').substringBefore('#').trim()
            }
            id.contains('/') -> id.substringAfterLast('/').trim()
            else -> ""
          }
          if (tagName.isBlank()) continue

          add(
            AtomReleaseEntry(
              tagName = tagName,
              title = title,
              htmlUrl = linkHref,
              publishedAt = updated?.let { runCatching { Instant.parse(it) }.getOrNull() },
              releaseNotes = content?.let(::atomHtmlToPlainText)?.takeIf { it.isNotBlank() },
            ),
          )
        }
      }
    }

    fun atomHtmlToPlainText(html: String): String {
      if (html.isBlank()) return ""
      val withStructure = html
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</?(?:p|div|ul|ol|h[1-6])[^>]*>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "\n• ")
        .replace(Regex("</li>", RegexOption.IGNORE_CASE), "")
        .replace(Regex("<[^>]+>"), "")
      val decoded = decodeHtmlEntities(withStructure)
      return decoded
        .lines()
        .map { it.trimEnd() }
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
    }

    private fun decodeHtmlEntities(text: String): String {
      return text
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("&#x([0-9a-fA-F]+);")) { match ->
          match.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: match.value
        }
        .replace(Regex("&#(\\d+);")) { match ->
          match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
        }
    }

    private fun Element.firstChildText(tagName: String): String? {
      for (i in 0 until childNodes.length) {
        val node = childNodes.item(i)
        if (node.nodeType == Node.ELEMENT_NODE && node.nodeName == tagName) {
          return node.textContent?.trim()
        }
      }
      return null
    }

    private fun Element.findAlternateLinkHref(): String? {
      var fallbackHref: String? = null
      for (i in 0 until childNodes.length) {
        val node = childNodes.item(i)
        if (node.nodeType == Node.ELEMENT_NODE && node.nodeName == "link") {
          val elem = node as? Element ?: continue
          val href = elem.getAttribute("href").takeIf { it.isNotBlank() } ?: continue
          val rel = elem.getAttribute("rel")
          if (rel.equals("alternate", ignoreCase = true) || rel.isBlank()) {
            return href
          }
          if (fallbackHref == null) {
            fallbackHref = href
          }
        }
      }
      return fallbackHref
    }
  }
}
