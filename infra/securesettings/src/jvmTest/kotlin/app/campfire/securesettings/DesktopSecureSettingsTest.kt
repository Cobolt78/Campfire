// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.securesettings

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEqualTo
import assertk.assertions.isNull
import assertk.assertions.isTrue
import java.io.File
import java.nio.file.Files
import java.util.prefs.AbstractPreferences
import java.util.prefs.Preferences
import kotlin.test.AfterTest
import kotlin.test.Test

class DesktopSecureSettingsTest {

  private val tempDir: File = Files.createTempDirectory("campfire-secure-settings-test").toFile()

  @AfterTest
  fun tearDown() {
    tempDir.deleteRecursively()
  }

  @Test
  fun cipherRoundTripAndAadTamperDetection() {
    val cipher = DesktopSettingsCipher(keyDirectory = tempDir)
    val plaintext = "super-secret-password".encodeToByteArray()
    val aad = "cred_password_user1".encodeToByteArray()

    val ciphertext = cipher.encrypt(plaintext, aad)
    assertThat(ciphertext).isNotEqualTo(plaintext)
    assertThat(cipher.decrypt(ciphertext, aad)?.decodeToString()).isEqualTo("super-secret-password")

    // Different AAD (key swap attack) must fail decryption
    assertThat(cipher.decrypt(ciphertext, "other_key".encodeToByteArray())).isNull()

    // Reloading cipher from disk must decrypt existing ciphertext
    val reloaded = DesktopSettingsCipher(keyDirectory = tempDir)
    assertThat(reloaded.decrypt(ciphertext, aad)?.decodeToString()).isEqualTo("super-secret-password")
  }

  @Test
  fun migratesLegacyPlaintextKeysAndDeletesOriginals() {
    val root = InMemoryPreferences()
    root.put("accessToken_u1", "plain-access")
    root.put("refreshToken_u1", "plain-refresh")
    root.put("cred_username_u1", "alice")
    root.put("cred_password_u1", "hunter2")
    root.put("unrelated_setting", "keep-me")

    val secure = desktopSecureSettings(
      rootPreferences = root,
      nodeName = "secure_tokens",
      legacyKeyPredicate = { key ->
        key.startsWith("accessToken_") ||
          key.startsWith("refreshToken_") ||
          key.startsWith("cred_username_") ||
          key.startsWith("cred_password_")
      },
      keyDirectory = tempDir,
    )

    assertThat(secure.getStringOrNull("accessToken_u1")).isEqualTo("plain-access")
    assertThat(secure.getStringOrNull("refreshToken_u1")).isEqualTo("plain-refresh")
    assertThat(secure.getStringOrNull("cred_username_u1")).isEqualTo("alice")
    assertThat(secure.getStringOrNull("cred_password_u1")).isEqualTo("hunter2")

    // Plaintext originals removed from root, unrelated setting preserved
    assertThat(root.get("accessToken_u1", null)).isNull()
    assertThat(root.get("refreshToken_u1", null)).isNull()
    assertThat(root.get("cred_username_u1", null)).isNull()
    assertThat(root.get("cred_password_u1", null)).isNull()
    assertThat(root.get("unrelated_setting", null)).isEqualTo("keep-me")

    // Underlying child node stores ciphertext, not plaintext
    val storedRaw = root.node("secure_tokens").get("cred_password_u1", null)
    assertThat(storedRaw).isNotEqualTo("hunter2")
    assertThat(storedRaw?.contains("hunter2") == false).isTrue()
  }

  private class InMemoryPreferences(
    parent: AbstractPreferences? = null,
    name: String = "",
  ) : AbstractPreferences(parent, name) {
    private val map = LinkedHashMap<String, String>()
    private val children = LinkedHashMap<String, InMemoryPreferences>()

    override fun putSpi(key: String, value: String) {
      map[key] = value
    }

    override fun getSpi(key: String): String? = map[key]

    override fun removeSpi(key: String) {
      map.remove(key)
    }

    override fun removeNodeSpi() = Unit

    override fun keysSpi(): Array<String> = map.keys.toTypedArray()

    override fun childrenNamesSpi(): Array<String> = children.keys.toTypedArray()

    override fun childSpi(name: String): AbstractPreferences =
      children.getOrPut(name) { InMemoryPreferences(this, name) }

    override fun syncSpi() = Unit

    override fun flushSpi() = Unit
  }
}
