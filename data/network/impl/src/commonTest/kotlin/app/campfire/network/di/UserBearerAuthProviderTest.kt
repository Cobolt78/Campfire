// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.network.di

import app.campfire.account.api.AbsToken
import app.campfire.account.api.UserCredentials
import app.campfire.core.model.User
import app.campfire.core.session.UserSession
import app.campfire.network.FakeAccountManager
import app.campfire.network.FakeUserSessionManager
import app.campfire.network.testUser
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlin.test.Test
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

class UserBearerAuthProviderTest {

  private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

  private fun clientFor(
    engine: MockEngine,
    accountManager: FakeAccountManager,
    user: User,
  ): HttpClient {
    val sessionManager = FakeUserSessionManager(UserSession.LoggedIn(user))
    return HttpClient(engine) {
      install(ContentNegotiation) {
        json(
          Json {
            ignoreUnknownKeys = true
            isLenient = true
          },
        )
      }
      installUserAuth(userBearerAuthProvider(sessionManager, accountManager), sessionManager)
    }
  }

  @Test
  fun transient5xxOnRefreshPreservesOidcTokensWithoutInvalidation() = runTest {
    for (status in listOf(
      HttpStatusCode.BadGateway,
      HttpStatusCode.ServiceUnavailable,
      HttpStatusCode.GatewayTimeout,
      HttpStatusCode.TooManyRequests,
      HttpStatusCode.InternalServerError,
    )) {
      val accountManager = FakeAccountManager().apply {
        tokens[testUser.id] = AbsToken("access-old", "refresh-old")
      }
      var loginCalled = false
      val engine = MockEngine { request ->
        when (request.url.encodedPath) {
          "/api/authorize" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
          "/auth/refresh" -> respond("""{"error":"upstream"}""", status, jsonHeaders)
          "/login" -> {
            loginCalled = true
            error("Should not call /login on transient refresh error $status")
          }
          else -> error("Unexpected request: ${request.url}")
        }
      }

      clientFor(engine, accountManager, testUser).get("${testUser.serverUrl}/api/authorize")

      assertThat(loginCalled).isFalse()
      assertThat(accountManager.tokens[testUser.id]).isEqualTo(AbsToken("access-old", "refresh-old"))
      assertThat(accountManager.invalidatedUser).isNull()
    }
  }

  @Test
  fun transient5xxOnRefreshPreservesPasswordCredentialsWithoutCallingLogin() = runTest {
    val accountManager = FakeAccountManager().apply {
      tokens[testUser.id] = AbsToken("access-old", "refresh-old")
      saveCredentials(testUser.id, UserCredentials("alice", "secret"))
    }
    var loginCalled = false
    val engine = MockEngine { request ->
      when (request.url.encodedPath) {
        "/api/authorize" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        "/auth/refresh" -> respond("""{"error":"bad gateway"}""", HttpStatusCode.BadGateway, jsonHeaders)
        "/login" -> {
          loginCalled = true
          respond("{}", HttpStatusCode.OK, jsonHeaders)
        }
        else -> error("Unexpected request: ${request.url}")
      }
    }

    clientFor(engine, accountManager, testUser).get("${testUser.serverUrl}/api/authorize")

    assertThat(loginCalled).isFalse()
    assertThat(accountManager.tokens[testUser.id]).isEqualTo(AbsToken("access-old", "refresh-old"))
    assertThat(accountManager.getCredentials(testUser.id)).isNotNull()
    assertThat(accountManager.invalidatedUser).isNull()
  }

  @Test
  fun rejected401RefreshWith503LoginPreservesCredentialsAndAccount() = runTest {
    val accountManager = FakeAccountManager().apply {
      tokens[testUser.id] = AbsToken("access-old", "refresh-dead")
      saveCredentials(testUser.id, UserCredentials("alice", "secret"))
    }
    val engine = MockEngine { request ->
      when (request.url.encodedPath) {
        "/api/authorize" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        "/auth/refresh" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        "/login" -> respond("""{"error":"Service Unavailable"}""", HttpStatusCode.ServiceUnavailable, jsonHeaders)
        else -> error("Unexpected request: ${request.url}")
      }
    }

    clientFor(engine, accountManager, testUser).get("${testUser.serverUrl}/api/authorize")

    assertThat(accountManager.tokens[testUser.id]).isEqualTo(AbsToken("access-old", "refresh-dead"))
    assertThat(accountManager.getCredentials(testUser.id)).isEqualTo(UserCredentials("alice", "secret"))
    assertThat(accountManager.invalidatedUser).isNull()
  }

  @Test
  fun rejected401RefreshWith401LoginRemovesCredentialsAndInvalidatesAccount() = runTest {
    val accountManager = FakeAccountManager().apply {
      tokens[testUser.id] = AbsToken("access-old", "refresh-dead")
      saveCredentials(testUser.id, UserCredentials("alice", "wrong"))
    }
    val engine = MockEngine { request ->
      when (request.url.encodedPath) {
        "/api/authorize" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        "/auth/refresh" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        "/login" -> respond("""{"error":"Invalid credentials"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        else -> error("Unexpected request: ${request.url}")
      }
    }

    clientFor(engine, accountManager, testUser).get("${testUser.serverUrl}/api/authorize")

    assertThat(accountManager.getCredentials(testUser.id)).isNull()
    assertThat(accountManager.invalidatedUser).isEqualTo(testUser)
  }

  @Test
  fun autoHealTransportPolicyAllowsHttpsLanTailscaleLoopbackAndBlocksPublicHttp() {
    assertThat(isAutoHealTransportAllowed("https://abs.example.com")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://192.168.1.50:13378")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://10.0.0.5:8080")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://100.80.1.2:13378")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://mybox.ts.net")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://audiobooks.local:13378")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://localhost:13378")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://127.0.0.1:13378")).isTrue()
    assertThat(isAutoHealTransportAllowed("http://[::1]:13378")).isTrue()

    assertThat(isAutoHealTransportAllowed("http://public.example.com")).isFalse()
    assertThat(isAutoHealTransportAllowed("http://8.8.8.8:13378")).isFalse()
  }

  @Test
  fun publicCleartextHttpSkipsBackgroundPasswordLogin() = runTest {
    val publicHttpUser = testUser.copy(serverUrl = "http://public.example.com")
    val accountManager = FakeAccountManager().apply {
      tokens[publicHttpUser.id] = AbsToken("access-old", "refresh-dead")
      saveCredentials(publicHttpUser.id, UserCredentials("alice", "secret"))
    }
    var loginCalled = false
    val engine = MockEngine { request ->
      when (request.url.encodedPath) {
        "/api/authorize" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        "/auth/refresh" -> respond("""{"error":"Unauthorized"}""", HttpStatusCode.Unauthorized, jsonHeaders)
        "/login" -> {
          loginCalled = true
          respond("{}", HttpStatusCode.OK, jsonHeaders)
        }
        else -> error("Unexpected request: ${request.url}")
      }
    }

    clientFor(engine, accountManager, publicHttpUser).get("${publicHttpUser.serverUrl}/api/authorize")

    assertThat(loginCalled).isFalse()
    assertThat(accountManager.invalidatedUser).isEqualTo(publicHttpUser)
  }
}
