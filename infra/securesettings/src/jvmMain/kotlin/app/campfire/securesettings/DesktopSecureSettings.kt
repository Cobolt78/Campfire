// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.securesettings

import app.campfire.core.logging.LogPriority
import app.campfire.core.logging.bark
import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.Structure
import com.sun.jna.win32.StdCallLibrary
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.prefs.Preferences
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val TAG = "DesktopSecureSettings"
private const val MASTER_KEY_FILE = ".master.key"
private const val KEY_SIZE_BYTES = 32
private const val IV_SIZE_BYTES = 12
private const val TAG_SIZE_BITS = 128
private const val TRANSFORMATION = "AES/GCM/NoPadding"

private const val DPAPI_MAGIC_PREFIX = "DPAPI1:"
private const val CRYPTPROTECT_UI_FORBIDDEN = 0x1

/**
 * Returns an [EncryptedSettings] backed by a dedicated child node [nodeName] under [rootPreferences],
 * migrating any existing plaintext keys in [rootPreferences] matching [legacyKeyPredicate] on first
 * use and deleting the plaintext copies.
 */
fun desktopSecureSettings(
  rootPreferences: Preferences,
  nodeName: String,
  legacyKeyPredicate: (String) -> Boolean,
  keyDirectory: File = defaultKeyDirectory(),
): Settings {
  val cipher = DesktopSettingsCipher(keyDirectory)
  return EncryptedSettings(cipher) {
    val childPrefs = rootPreferences.node(nodeName)
    val childSettings = PreferencesSettings(childPrefs)
    val encryptedChild = EncryptedSettings(cipher) { childSettings }
    migrateLegacyPlaintextKeys(rootPreferences, childPrefs, encryptedChild, legacyKeyPredicate)
    childSettings
  }
}

private fun defaultKeyDirectory(): File {
  val home = System.getProperty("user.home")
  return File(home, ".config/Campfire")
}

private fun migrateLegacyPlaintextKeys(
  rootPreferences: Preferences,
  childPrefs: Preferences,
  target: Settings,
  legacyKeyPredicate: (String) -> Boolean,
) {
  val keys = runCatching { rootPreferences.keys() }.getOrElse { emptyArray() }
  val legacyKeys = keys.filter(legacyKeyPredicate)
  if (legacyKeys.isEmpty()) return

  var migrated = 0
  for (key in legacyKeys) {
    val value = rootPreferences.get(key, null) ?: continue
    target.putString(key, value)
    rootPreferences.remove(key)
    migrated++
  }
  if (migrated > 0) {
    runCatching { childPrefs.flush() }
    runCatching { rootPreferences.flush() }
    bark(TAG) { "Migrated $migrated legacy plaintext entries into encrypted node '${childPrefs.name()}'" }
  }
}

internal class DesktopSettingsCipher(
  private val keyDirectory: File,
  private val useDpapi: Boolean = isWindows(),
) : SettingsCipher {

  private val random = SecureRandom()
  private val key: SecretKey by lazy { loadOrCreateMasterKey() }

  override fun encrypt(plaintext: ByteArray, associatedData: ByteArray): ByteArray {
    val iv = ByteArray(IV_SIZE_BYTES).also(random::nextBytes)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, iv))
    cipher.updateAAD(associatedData)
    return iv + cipher.doFinal(plaintext)
  }

  override fun decrypt(ciphertext: ByteArray, associatedData: ByteArray): ByteArray? {
    if (ciphertext.size < IV_SIZE_BYTES) return null
    return try {
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, ciphertext, 0, IV_SIZE_BYTES))
      cipher.updateAAD(associatedData)
      cipher.doFinal(ciphertext, IV_SIZE_BYTES, ciphertext.size - IV_SIZE_BYTES)
    } catch (_: GeneralSecurityException) {
      null
    }
  }

  private fun loadOrCreateMasterKey(): SecretKey {
    val keyFile = File(keyDirectory, MASTER_KEY_FILE)
    if (keyFile.isFile) {
      readMasterKey(keyFile)?.let { return SecretKeySpec(it, "AES") }
      bark(TAG, LogPriority.WARN) { "Master key file could not be read; regenerating key" }
    }

    val rawKey = ByteArray(KEY_SIZE_BYTES).also(random::nextBytes)
    writeMasterKey(keyFile, rawKey)
    return SecretKeySpec(rawKey, "AES")
  }

  private fun readMasterKey(keyFile: File): ByteArray? = runCatching {
    val bytes = keyFile.readBytes()
    val prefix = DPAPI_MAGIC_PREFIX.encodeToByteArray()
    if (bytes.size > prefix.size && bytes.copyOfRange(0, prefix.size).contentEquals(prefix)) {
      if (!useDpapi) return null
      val protectedBytes = bytes.copyOfRange(prefix.size, bytes.size)
      unprotectWithDpapi(protectedBytes)?.takeIf { it.size == KEY_SIZE_BYTES }
    } else {
      bytes.takeIf { it.size == KEY_SIZE_BYTES }
    }
  }.getOrNull()

  private fun writeMasterKey(keyFile: File, rawKey: ByteArray) {
    if (!keyDirectory.exists() && !keyDirectory.mkdirs()) {
      throw IllegalStateException("Unable to create key directory: $keyDirectory")
    }
    setOwnerOnlyPermissions(keyDirectory, isDirectory = true)

    val dataToWrite = if (useDpapi) {
      val wrapped = protectWithDpapi(rawKey)
      if (wrapped != null) {
        DPAPI_MAGIC_PREFIX.encodeToByteArray() + wrapped
      } else {
        bark(TAG, LogPriority.WARN) { "Windows DPAPI unavailable; storing master key with file permissions" }
        rawKey
      }
    } else {
      rawKey
    }

    val tempFile = File(keyDirectory, "$MASTER_KEY_FILE.tmp")
    tempFile.writeBytes(dataToWrite)
    setOwnerOnlyPermissions(tempFile, isDirectory = false)
    runCatching {
      Files.move(
        tempFile.toPath(),
        keyFile.toPath(),
        StandardCopyOption.REPLACE_EXISTING,
        StandardCopyOption.ATOMIC_MOVE,
      )
    }.onFailure {
      Files.move(
        tempFile.toPath(),
        keyFile.toPath(),
        StandardCopyOption.REPLACE_EXISTING,
      )
    }
    setOwnerOnlyPermissions(keyFile, isDirectory = false)
  }

  private fun setOwnerOnlyPermissions(file: File, isDirectory: Boolean) {
    runCatching {
      val perms = if (isDirectory) "rwx------" else "rw-------"
      Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString(perms))
    }
  }

  private companion object {
    fun isWindows(): Boolean =
      System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)

    fun protectWithDpapi(plaintext: ByteArray): ByteArray? = runCatching {
      val inMem = Memory(plaintext.size.toLong()).apply { write(0, plaintext, 0, plaintext.size) }
      val dataIn = DataBlob().apply {
        cbData = plaintext.size
        pbData = inMem
      }
      val dataOut = DataBlob()
      val ok = Crypt32Lib.INSTANCE.CryptProtectData(
        pDataIn = dataIn,
        szDataDescr = null,
        pOptionalEntropy = null,
        pvReserved = null,
        pPromptStruct = null,
        dwFlags = CRYPTPROTECT_UI_FORBIDDEN,
        pDataOut = dataOut,
      )
      if (!ok) return@runCatching null
      val outPtr = dataOut.pbData ?: return@runCatching null
      try {
        outPtr.getByteArray(0, dataOut.cbData)
      } finally {
        Kernel32Lib.INSTANCE.LocalFree(outPtr)
      }
    }.onFailure {
      bark(TAG, LogPriority.WARN, throwable = it) { "DPAPI CryptProtectData failed" }
    }.getOrNull()

    fun unprotectWithDpapi(ciphertext: ByteArray): ByteArray? = runCatching {
      val inMem = Memory(ciphertext.size.toLong()).apply { write(0, ciphertext, 0, ciphertext.size) }
      val dataIn = DataBlob().apply {
        cbData = ciphertext.size
        pbData = inMem
      }
      val dataOut = DataBlob()
      val ok = Crypt32Lib.INSTANCE.CryptUnprotectData(
        pDataIn = dataIn,
        ppszDataDescr = null,
        pOptionalEntropy = null,
        pvReserved = null,
        pPromptStruct = null,
        dwFlags = CRYPTPROTECT_UI_FORBIDDEN,
        pDataOut = dataOut,
      )
      if (!ok) return@runCatching null
      val outPtr = dataOut.pbData ?: return@runCatching null
      try {
        outPtr.getByteArray(0, dataOut.cbData)
      } finally {
        Kernel32Lib.INSTANCE.LocalFree(outPtr)
      }
    }.onFailure {
      bark(TAG, LogPriority.WARN, throwable = it) { "DPAPI CryptUnprotectData failed" }
    }.getOrNull()
  }
}

@Structure.FieldOrder("cbData", "pbData")
open class DataBlob : Structure() {
  @JvmField var cbData: Int = 0
  @JvmField var pbData: Pointer? = null
}

private interface Crypt32Lib : StdCallLibrary {
  fun CryptProtectData(
    pDataIn: DataBlob,
    szDataDescr: String?,
    pOptionalEntropy: DataBlob?,
    pvReserved: Pointer?,
    pPromptStruct: Pointer?,
    dwFlags: Int,
    pDataOut: DataBlob,
  ): Boolean

  fun CryptUnprotectData(
    pDataIn: DataBlob,
    ppszDataDescr: Pointer?,
    pOptionalEntropy: DataBlob?,
    pvReserved: Pointer?,
    pPromptStruct: Pointer?,
    dwFlags: Int,
    pDataOut: DataBlob,
  ): Boolean

  companion object {
    val INSTANCE: Crypt32Lib by lazy { Native.load("Crypt32", Crypt32Lib::class.java) }
  }
}

private interface Kernel32Lib : StdCallLibrary {
  fun LocalFree(hMem: Pointer?): Pointer?

  companion object {
    val INSTANCE: Kernel32Lib by lazy { Native.load("Kernel32", Kernel32Lib::class.java) }
  }
}
