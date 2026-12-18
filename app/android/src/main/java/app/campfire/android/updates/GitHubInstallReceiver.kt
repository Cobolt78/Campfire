// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.android.updates

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import app.campfire.core.logging.LogPriority
import app.campfire.core.logging.bark
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.channels.Channel

class GitHubInstallReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent?) {
    if (intent == null || intent.action != ACTION_INSTALL_STATUS) return

    val sessionId = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
    val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
    val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

    when (status) {
      PackageInstaller.STATUS_PENDING_USER_ACTION -> {
        val confirmIntent: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
          @Suppress("DEPRECATION")
          intent.getParcelableExtra(Intent.EXTRA_INTENT)
        }
        if (confirmIntent != null) {
          confirmIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          val delivered = emitIntermediate(sessionId, InstallSessionOutcome.PendingUserAction(confirmIntent))
          if (!delivered) {
            runCatching { context.startActivity(confirmIntent) }
          }
        } else {
          bark(LogPriority.ERROR) { "PackageInstaller requested user action without confirm intent: $message" }
          completeSession(sessionId, InstallSessionOutcome.Failed(status, "Missing confirmation intent"))
        }
      }

      PackageInstaller.STATUS_SUCCESS -> {
        bark { "PackageInstaller session $sessionId succeeded" }
        completeSession(sessionId, InstallSessionOutcome.Success)
      }

      PackageInstaller.STATUS_FAILURE_ABORTED -> {
        bark { "PackageInstaller session $sessionId aborted: $message" }
        completeSession(sessionId, InstallSessionOutcome.Canceled)
      }

      else -> {
        bark(LogPriority.ERROR) { "PackageInstaller session $sessionId failed (status=$status): $message" }
        completeSession(sessionId, InstallSessionOutcome.Failed(status, message))
      }
    }
  }

  sealed interface InstallSessionOutcome {
    data class PendingUserAction(val confirmIntent: Intent) : InstallSessionOutcome
    data object Success : InstallSessionOutcome
    data object Canceled : InstallSessionOutcome
    data class Failed(val status: Int, val message: String?) : InstallSessionOutcome
    data object TimedOut : InstallSessionOutcome
  }

  companion object {
    const val ACTION_INSTALL_STATUS = "app.campfire.android.updates.INSTALL_STATUS"
    private val pendingSessions = ConcurrentHashMap<Int, Channel<InstallSessionOutcome>>()

    fun registerPendingSession(sessionId: Int): Channel<InstallSessionOutcome> {
      return Channel<InstallSessionOutcome>(Channel.BUFFERED).also { channel ->
        pendingSessions[sessionId] = channel
      }
    }

    fun unregisterPendingSession(sessionId: Int) {
      pendingSessions.remove(sessionId)?.close()
    }

    private fun emitIntermediate(sessionId: Int, outcome: InstallSessionOutcome): Boolean {
      val channel = pendingSessions[sessionId] ?: return false
      return channel.trySend(outcome).isSuccess
    }

    private fun completeSession(sessionId: Int, outcome: InstallSessionOutcome): Boolean {
      val channel = pendingSessions.remove(sessionId) ?: return false
      val sent = channel.trySend(outcome).isSuccess
      channel.close()
      return sent
    }
  }
}
