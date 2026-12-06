// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.android.updates

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.core.content.FileProvider
import app.campfire.core.app.ApplicationInfo
import app.campfire.core.app.Flavor
import app.campfire.core.di.AppScope
import app.campfire.core.logging.LogPriority
import app.campfire.core.logging.bark
import app.campfire.settings.api.AppStateSettings
import app.campfire.updates.source.AppUpdate
import app.campfire.updates.source.AppUpdateCheckException
import app.campfire.updates.source.AppUpdateProgress
import app.campfire.updates.source.AppUpdateProgress.Status
import app.campfire.updates.source.AppUpdateSource
import app.campfire.updates.source.CheckUpdateResult
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import java.io.File
import java.lang.ref.WeakReference
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

/**
 * [AppUpdateSource] backed by GitHub Releases API for custom releases.
 * Checks Cobolt78/Campfire for newer releases, matches the flavor (FOSS vs Standard),
 * downloads the APK into app cache, and launches Android's package installer.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, replaces = [NoOpUpdateSource::class])
@Inject
class GitHubAppUpdateSource(
  private val application: Application,
  private val applicationInfo: ApplicationInfo,
  private val appStateSettings: AppStateSettings,
) : AppUpdateSource {

  private val okHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(30, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  private val _changes = MutableSharedFlow<Unit>(
    replay = 1,
    extraBufferCapacity = 1,
    onBufferOverflow = BufferOverflow.DROP_OLDEST,
  )
  override fun changes(): Flow<Unit> = _changes.asSharedFlow()

  private val isInstalling = AtomicBoolean(false)

  @Volatile
  private var currentActivityRef: WeakReference<Activity>? = null

  @Volatile
  private var cachedUpdate: AppUpdate? = null

  @Volatile
  private var cachedDownloadUrl: String? = null

  @Volatile
  private var cachedReleaseHtmlUrl: String? = null

  init {
    application.registerActivityLifecycleCallbacks(
      object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
          currentActivityRef = WeakReference(activity)
        }

        override fun onActivityPaused(activity: Activity) {
          if (currentActivityRef?.get() === activity) {
            currentActivityRef = null
          }
        }

        override fun onActivityDestroyed(activity: Activity) {
          if (currentActivityRef?.get() === activity) {
            currentActivityRef = null
          }
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
      },
    )
  }

  private fun getPersistedUpdate(): AppUpdate? {
    val code = appStateSettings.cachedUpdateVersionCode
    val name = appStateSettings.cachedUpdateVersionName
    val url = appStateSettings.cachedUpdateDownloadUrl
    if (code > applicationInfo.versionCode && !name.isNullOrBlank() && !url.isNullOrBlank()) {
      cachedDownloadUrl = url
      return AppUpdate(
        versionName = name,
        versionCode = code,
        releaseNotes = appStateSettings.cachedUpdateReleaseNotes,
      )
    }
    return null
  }

  override val isSupported: Boolean = true

  override val checkInterval: Duration = 1.hours

  override val channel: String
    get() = if (applicationInfo.flavor == Flavor.Foss) "foss" else "standard"

  override suspend fun getAvailableUpdate(): AppUpdate? {
    // AppUpdateChecker already enforces its own 1-hour throttle for automatic foreground
    // checks; explicit refresh() calls ("Check now") must bypass the source cooldown cleanly.
    return when (val result = checkForUpdates(force = true)) {
      is CheckUpdateResult.Available -> result.update
      is CheckUpdateResult.UpToDate -> null
      is CheckUpdateResult.Error -> throw AppUpdateCheckException(result.message ?: "Failed to check for updates")
    }
  }

  override suspend fun checkForUpdates(force: Boolean): CheckUpdateResult = withContext(Dispatchers.IO) {
    val now = System.currentTimeMillis()
    val lastCheck = appStateSettings.lastAppUpdateCheckTimestamp
    val cached = cachedUpdate ?: getPersistedUpdate().also { cachedUpdate = it }

    if (!force && cached != null && (now - lastCheck) in 0 until COOLDOWN_DURATION_MS) {
      _changes.tryEmit(Unit)
      return@withContext CheckUpdateResult.Available(cached)
    }
    if (!force && cached == null && (now - lastCheck) in 0 until COOLDOWN_DURATION_MS) {
      return@withContext CheckUpdateResult.UpToDate
    }

    try {
      val request = Request.Builder()
        .url(RELEASES_API_URL)
        .header("Accept", "application/vnd.github+json")
        .header("User-Agent", applicationInfo.userAgent)
        .apply {
          if (force) {
            cacheControl(CacheControl.FORCE_NETWORK)
          }
        }
        .build()

      okHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          bark(LogPriority.WARN) { "GitHub Releases API returned HTTP ${response.code}" }
          return@withContext if (cached != null) {
            if (force) {
              appStateSettings.appUpdateDismissedVersionCode = 0L
              _changes.tryEmit(Unit)
            }
            CheckUpdateResult.Available(cached)
          } else {
            CheckUpdateResult.Error("HTTP ${response.code}")
          }
        }

        val jsonString = response.body.string().trim()
        val releasesArray = JSONArray(jsonString)
        if (releasesArray.length() == 0) {
          return@withContext CheckUpdateResult.UpToDate
        }

        var newestVersionCode: Long = 0L
        var newestVersionName: String = ""
        var newestDownloadUrl: String? = null
        var newestReleaseHtmlUrl: String? = null
        var newestSizeBytes: Long? = null
        var newestPublishedAt: Instant? = null
        var newestBody: String = ""
        val isFoss = applicationInfo.flavor == Flavor.Foss
        val isPrereleaseBuild = applicationInfo.versionName.contains("-rc", ignoreCase = true) ||
          applicationInfo.versionName.contains("-test", ignoreCase = true)

        for (i in 0 until releasesArray.length()) {
          val releaseJson = releasesArray.getJSONObject(i)
          if (releaseJson.optBoolean("draft", false)) continue
          if (!isPrereleaseBuild && releaseJson.optBoolean("prerelease", false)) continue

          val tagName = releaseJson.optString("tag_name", "")
          val releaseName = releaseJson.optString("name", "")
          val vCode = parseVersionCode(tagName) ?: parseVersionCode(releaseName) ?: continue

          if (vCode <= applicationInfo.versionCode) continue
          if (vCode <= newestVersionCode) continue

          val assetsArray = releaseJson.optJSONArray("assets") ?: continue
          var matchedUrl: String? = null
          var matchedSize: Long? = null
          for (j in 0 until assetsArray.length()) {
            val asset = assetsArray.getJSONObject(j)
            val assetName = asset.optString("name", "").lowercase()
            val downloadUrl = asset.optString("browser_download_url", "")
            val assetSize = asset.optLong("size", -1L).takeIf { it > 0L }

            if (!assetName.endsWith(".apk")) continue

            if (isFoss && assetName.contains("foss")) {
              matchedUrl = downloadUrl
              matchedSize = assetSize
              break
            } else if (!isFoss && (assetName.contains("standard") || !assetName.contains("foss"))) {
              matchedUrl = downloadUrl
              matchedSize = assetSize
              break
            }
          }

          if (matchedUrl != null) {
            val vName = parseVersionName(tagName).ifEmpty {
              parseVersionName(releaseName)
            }.ifEmpty {
              tagName.removePrefix("v")
            }
            newestVersionCode = vCode
            newestVersionName = vName
            newestDownloadUrl = matchedUrl
            newestReleaseHtmlUrl = releaseJson.optString("html_url", "").takeIf { it.isNotBlank() }
            newestSizeBytes = matchedSize
            newestPublishedAt = releaseJson.optString("published_at", "")
              .takeIf { it.isNotBlank() }
              ?.let { runCatching { Instant.parse(it) }.getOrNull() }
            newestBody = releaseJson.optString("body", "")
          }
        }

        appStateSettings.lastAppUpdateCheckTimestamp = now

        if (newestVersionCode <= applicationInfo.versionCode || newestDownloadUrl == null) {
          cachedUpdate = null
          cachedDownloadUrl = null
          cachedReleaseHtmlUrl = null
          appStateSettings.cachedUpdateVersionCode = 0L
          appStateSettings.cachedUpdateVersionName = null
          appStateSettings.cachedUpdateDownloadUrl = null
          appStateSettings.cachedUpdateReleaseNotes = null
          _changes.tryEmit(Unit)
          return@withContext CheckUpdateResult.UpToDate
        }

        cachedDownloadUrl = newestDownloadUrl
        cachedReleaseHtmlUrl = newestReleaseHtmlUrl
        val update = AppUpdate(
          versionName = newestVersionName,
          versionCode = newestVersionCode,
          releaseNotes = newestBody.ifBlank { null },
          sizeBytes = newestSizeBytes,
          publishedAt = newestPublishedAt,
          channel = channel,
        )
        cachedUpdate = update
        appStateSettings.cachedUpdateVersionCode = newestVersionCode
        appStateSettings.cachedUpdateVersionName = newestVersionName
        appStateSettings.cachedUpdateDownloadUrl = newestDownloadUrl
        appStateSettings.cachedUpdateReleaseNotes = update.releaseNotes

        if (force) {
          appStateSettings.appUpdateDismissedVersionCode = 0L
        }
        _changes.tryEmit(Unit)
        CheckUpdateResult.Available(update)
      }
    } catch (e: Exception) {
      bark(LogPriority.WARN, throwable = e) { "Failed to check for GitHub updates" }
      if (cached != null) {
        if (force) {
          appStateSettings.appUpdateDismissedVersionCode = 0L
          _changes.tryEmit(Unit)
        }
        CheckUpdateResult.Available(cached)
      } else {
        CheckUpdateResult.Error(e.message ?: "Failed to connect to GitHub")
      }
    }
  }

  override fun getReleasePageUrl(): String? =
    cachedReleaseHtmlUrl ?: "https://github.com/$GITHUB_REPO/releases/latest"

  override suspend fun launchFallbackInstaller(): Boolean = withContext(Dispatchers.Main) {
    val versionCode = cachedUpdate?.versionCode ?: appStateSettings.cachedUpdateVersionCode
    val apkFile = File(File(application.cacheDir, "updates"), "campfire-update-$versionCode.apk")
    if (!isValidUpdateApk(apkFile, versionCode)) {
      bark(LogPriority.WARN) { "Fallback installer aborted: invalid or missing APK at ${apkFile.absolutePath}" }
      return@withContext false
    }
    runCatching {
      val uri = FileProvider.getUriForFile(
        application,
        "${application.packageName}.update_provider",
        apkFile,
      )
      val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      launchIntent(intent)
      true
    }.onFailure {
      bark(LogPriority.ERROR, throwable = it) { "Failed to launch fallback ACTION_VIEW installer" }
    }.getOrDefault(false)
  }

  override suspend fun installUpdate(): Flow<AppUpdateProgress> = flow {
    if (!isInstalling.compareAndSet(false, true)) {
      emit(AppUpdateProgress(-1L, -1L, Status.Installing))
      return@flow
    }

    try {
      emit(AppUpdateProgress(-1L, -1L, Status.Pending))

      if (!ensureInstallPermission()) {
        emit(AppUpdateProgress(-1L, -1L, Status.Canceled))
        return@flow
      }

      val downloadUrl = cachedDownloadUrl ?: run {
        getAvailableUpdate()
        cachedDownloadUrl
      }

      if (downloadUrl.isNullOrBlank()) {
        bark(LogPriority.ERROR) { "No download URL available for update" }
        emit(AppUpdateProgress(-1L, -1L, Status.Failed, errorMessage = "No download URL available for update"))
        return@flow
      }

      val versionCode = cachedUpdate?.versionCode ?: appStateSettings.cachedUpdateVersionCode
      val updateDir = File(application.cacheDir, "updates")
      if (!updateDir.exists()) {
        updateDir.mkdirs()
      }
      val apkFile = File(updateDir, "campfire-update-$versionCode.apk")
      val partFile = File(updateDir, "campfire-update-$versionCode.apk.part")

      if (apkFile.exists() && !isValidUpdateApk(apkFile, versionCode)) {
        bark(LogPriority.WARN) { "Deleting invalid cached update APK before retry: ${apkFile.name}" }
        apkFile.delete()
      }

      if (!apkFile.exists() || apkFile.length() <= 0L) {
        if (partFile.exists()) {
          partFile.delete()
        }

        val request = Request.Builder()
          .url(downloadUrl)
          .header("User-Agent", applicationInfo.userAgent)
          .build()

        okHttpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            bark(LogPriority.ERROR) { "Failed to download update APK: HTTP ${response.code}" }
            emit(
              AppUpdateProgress(
                bytes = -1L,
                totalBytes = -1L,
                status = Status.Failed,
                errorMessage = "Download failed (HTTP ${response.code})",
              ),
            )
            return@flow
          }

          val body = response.body
          val totalBytes = body.contentLength()
          var bytesDownloaded = 0L
          var lastEmitTime = 0L

          val buffer = ByteArray(32 * 1024)
          body.byteStream().use { input ->
            partFile.outputStream().use { output ->
              var read: Int
              while (input.read(buffer).also { read = it } != -1) {
                output.write(buffer, 0, read)
                bytesDownloaded += read
                val now = System.currentTimeMillis()
                if (now - lastEmitTime > 100L || bytesDownloaded == totalBytes) {
                  lastEmitTime = now
                  emit(
                    AppUpdateProgress(
                      bytes = bytesDownloaded,
                      totalBytes = totalBytes,
                      status = Status.Downloading,
                    ),
                  )
                }
              }
              output.flush()
            }
          }

          if (totalBytes > 0L && bytesDownloaded != totalBytes) {
            partFile.delete()
            bark(LogPriority.ERROR) { "Incomplete APK download: $bytesDownloaded / $totalBytes" }
            emit(
              AppUpdateProgress(
                bytes = -1L,
                totalBytes = -1L,
                status = Status.Failed,
                errorMessage = "Incomplete APK download ($bytesDownloaded of $totalBytes bytes)",
              ),
            )
            return@flow
          }

          updateDir.listFiles()?.forEach { file ->
            if (file != partFile) {
              file.delete()
            }
          }
          if (!partFile.renameTo(apkFile)) {
            partFile.delete()
            bark(LogPriority.ERROR) { "Failed to finalize downloaded APK" }
            emit(
              AppUpdateProgress(
                bytes = -1L,
                totalBytes = -1L,
                status = Status.Failed,
                errorMessage = "Failed to save downloaded APK",
              ),
            )
            return@flow
          }
        }
      }

      if (!isValidUpdateApk(apkFile, versionCode)) {
        apkFile.delete()
        bark(LogPriority.ERROR) { "Downloaded APK failed package verification" }
        emit(
          AppUpdateProgress(
            bytes = -1L,
            totalBytes = -1L,
            status = Status.Failed,
            errorMessage = "Downloaded APK failed verification",
          ),
        )
        return@flow
      }

      if (!ensureInstallPermission()) {
        emit(AppUpdateProgress(-1L, -1L, Status.Canceled))
        return@flow
      }

      val apkSize = apkFile.length()
      emit(AppUpdateProgress(apkSize, apkSize, Status.Installing))
      appStateSettings.pendingInstalledUpdateVersionCode = versionCode
      appStateSettings.pendingInstalledUpdateVersionName =
        cachedUpdate?.versionName ?: appStateSettings.cachedUpdateVersionName

      when (val outcome = commitInstallSession(apkFile)) {
        is GitHubInstallReceiver.InstallSessionOutcome.PendingUserAction -> {
          emit(AppUpdateProgress(apkSize, apkSize, Status.Downloaded))
          withContext(Dispatchers.Main) {
            launchIntent(outcome.confirmIntent)
          }
        }

        GitHubInstallReceiver.InstallSessionOutcome.Success -> {
          emit(AppUpdateProgress(apkSize, apkSize, Status.Downloaded))
        }

        GitHubInstallReceiver.InstallSessionOutcome.Canceled -> {
          emit(AppUpdateProgress(-1L, -1L, Status.Canceled))
        }

        is GitHubInstallReceiver.InstallSessionOutcome.Failed -> {
          bark(LogPriority.ERROR) { "Install session failed (status=${outcome.status}): ${outcome.message}" }
          if (
            outcome.status == PackageInstaller.STATUS_FAILURE_INVALID ||
            outcome.status == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE
          ) {
            apkFile.delete()
          }
          emit(
            AppUpdateProgress(
              bytes = -1L,
              totalBytes = -1L,
              status = Status.Failed,
              errorMessage = formatInstallErrorMessage(outcome.status, outcome.message),
            ),
          )
        }

        GitHubInstallReceiver.InstallSessionOutcome.TimedOut -> {
          bark(LogPriority.ERROR) { "Timed out waiting for PackageInstaller session response" }
          emit(
            AppUpdateProgress(
              bytes = -1L,
              totalBytes = -1L,
              status = Status.Failed,
              errorMessage = "Android installer took too long to respond. Try the system installer below.",
            ),
          )
        }
      }
    } catch (e: SecurityException) {
      bark(LogPriority.ERROR, throwable = e) { "Install permission denied" }
      openUnknownAppSourcesSettings()
      emit(AppUpdateProgress(-1L, -1L, Status.Canceled))
    } catch (e: Exception) {
      bark(LogPriority.ERROR, throwable = e) { "Error downloading/installing update" }
      emit(
        AppUpdateProgress(
          bytes = -1L,
          totalBytes = -1L,
          status = Status.Failed,
          errorMessage = e.message ?: "Error downloading/installing update",
        ),
      )
    } finally {
      isInstalling.set(false)
    }
  }.flowOn(Dispatchers.IO)

  private fun isValidUpdateApk(apkFile: File, expectedVersionCode: Long): Boolean {
    if (!apkFile.exists() || apkFile.length() <= 0L) return false
    val pkgInfo = runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        application.packageManager.getPackageArchiveInfo(
          apkFile.absolutePath,
          PackageManager.PackageInfoFlags.of(0),
        )
      } else {
        @Suppress("DEPRECATION")
        application.packageManager.getPackageArchiveInfo(apkFile.absolutePath, 0)
      }
    }.getOrNull() ?: return false
    if (pkgInfo.packageName != application.packageName) return false
    val archiveVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      pkgInfo.longVersionCode
    } else {
      @Suppress("DEPRECATION")
      pkgInfo.versionCode.toLong()
    }
    return expectedVersionCode <= 0L || archiveVersionCode >= expectedVersionCode
  }

  private fun formatInstallErrorMessage(status: Int, message: String?): String {
    val detail = message?.takeIf { it.isNotBlank() }
    val summary = when (status) {
      PackageInstaller.STATUS_FAILURE_CONFLICT -> "Update conflicts with the installed app"
      PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "Update APK is incompatible with this device or signature"
      PackageInstaller.STATUS_FAILURE_INVALID -> "Update APK is invalid or corrupted"
      PackageInstaller.STATUS_FAILURE_STORAGE -> "Not enough storage space to install update"
      PackageInstaller.STATUS_FAILURE_BLOCKED -> "Installation was blocked by system or security settings"
      else -> detail ?: "Installation failed (status $status)"
    }
    return if (detail != null && summary != detail) "$summary: $detail" else summary
  }

  private fun launchIntent(intent: Intent) {
    val activity = currentActivityRef?.get()?.takeUnless { it.isFinishing || it.isDestroyed }
    if (activity != null) {
      val activityIntent = Intent(intent).apply {
        flags = flags and Intent.FLAG_ACTIVITY_NEW_TASK.inv()
      }
      activity.startActivity(activityIntent)
    } else {
      val appIntent = Intent(intent).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      application.startActivity(appIntent)
    }
  }

  private fun ensureInstallPermission(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !application.packageManager.canRequestPackageInstalls()) {
      openUnknownAppSourcesSettings()
      return false
    }
    return true
  }

  private fun openUnknownAppSourcesSettings() {
    try {
      val settingsIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
        data = Uri.parse("package:${application.packageName}")
      }
      launchIntent(settingsIntent)
    } catch (settingsError: Exception) {
      bark(LogPriority.ERROR, throwable = settingsError) { "Failed to open unknown app sources settings" }
    }
  }

  private suspend fun commitInstallSession(apkFile: File): GitHubInstallReceiver.InstallSessionOutcome {
    val packageInstaller = application.packageManager.packageInstaller
    for (existing in packageInstaller.mySessions) {
      runCatching { packageInstaller.abandonSession(existing.sessionId) }
    }

    val apkSize = apkFile.length()
    val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
      setAppPackageName(application.packageName)
      setSize(apkSize)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
      }
    }

    val sessionId = packageInstaller.createSession(params)
    val resultDeferred = GitHubInstallReceiver.registerPendingSession(sessionId)
    var committed = false
    try {
      packageInstaller.openSession(sessionId).use { session ->
        session.openWrite("campfire-update.apk", 0, apkSize).use { output ->
          apkFile.inputStream().use { input ->
            input.copyTo(output, bufferSize = 32 * 1024)
          }
          session.fsync(output)
        }

        val statusIntent = Intent(application, GitHubInstallReceiver::class.java).apply {
          action = GitHubInstallReceiver.ACTION_INSTALL_STATUS
          addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        }
        val pendingIntent = PendingIntent.getBroadcast(
          application,
          sessionId,
          statusIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        session.commit(pendingIntent.intentSender)
        committed = true
      }

      return withTimeoutOrNull(45_000L) {
        resultDeferred.await()
      } ?: run {
        GitHubInstallReceiver.unregisterPendingSession(sessionId)
        runCatching { packageInstaller.abandonSession(sessionId) }
        GitHubInstallReceiver.InstallSessionOutcome.TimedOut
      }
    } catch (t: Throwable) {
      GitHubInstallReceiver.unregisterPendingSession(sessionId)
      if (!committed) {
        runCatching { packageInstaller.abandonSession(sessionId) }
      }
      throw t
    }
  }

  companion object {
    private const val GITHUB_REPO = "Cobolt78/Campfire"
    private const val RELEASES_API_URL = "https://api.github.com/repos/$GITHUB_REPO/releases?per_page=10"
    private val COOLDOWN_DURATION_MS = TimeUnit.HOURS.toMillis(1)

    private fun parseVersionCode(raw: String): Long? {
      val match = Regex("""(?:v)?(\d+)\.(\d+)\.(\d+)(?:[.-]rc(\d+))?""", RegexOption.IGNORE_CASE).find(raw)
        ?: return null
      val (major, minor, patch, rc) = match.destructured
      val rcCode = rc.toIntOrNull() ?: 99
      return major.toLong() * 1_000_000L +
        minor.toLong() * 10_000L +
        patch.toLong() * 100L +
        rcCode.toLong()
    }

    private fun parseVersionName(raw: String): String {
      val match = Regex("""(?:v)?(\d+\.\d+\.\d+(?:[.-]rc\d+)?)""", RegexOption.IGNORE_CASE).find(raw)
      return match?.groupValues?.get(1) ?: ""
    }
  }
}
