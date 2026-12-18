// Copyright 2026, Drew Heavner and the Campfire project contributors
// SPDX-License-Identifier: GPL-3.0-only

package app.campfire.network.oidc

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Exported trampoline that receives `campfireaudiobooks://oauth` redirects from the browser and
 * forwards only the validated redirect URI to the internal [WebAuthActivity].
 */
class WebAuthRedirectActivity : Activity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val data = intent?.data
    if (
      intent?.action == Intent.ACTION_VIEW &&
      data != null &&
      data.scheme.equals("campfireaudiobooks", ignoreCase = true) &&
      data.host.equals("oauth", ignoreCase = true)
    ) {
      val forwardIntent = Intent(this, WebAuthActivity::class.java).apply {
        this.data = data
        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      }
      startActivity(forwardIntent)
    }
    finish()
  }
}
