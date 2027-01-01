/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mozilla.components.support.ktx.android.content.ForkShare
import mozilla.components.support.locale.LocaleAwareAppCompatActivity
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.theme.FirefoxTheme

/**
 * Shows [KakoShareDialog] over the app for a text, a picture or a file that android-components share
 * (`ForkShare`). A page and tabs are shared from `ShareFragment`, which shows the same dialog.
 */
class KakoShareActivity : LocaleAwareAppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        if (KakoTheme.isEnabled(this)) theme.applyStyle(R.style.KakoThemeOverlay, true)
        super.onCreate(savedInstanceState)
        // The overlay gives every window the app's ground; the app must be seen around this one.
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        val send = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
        if (send == null) {
            finish()
            return
        }
        val text = send.getStringExtra(Intent.EXTRA_TEXT).takeIf { !send.hasExtra(Intent.EXTRA_STREAM) }
        val own = listOfNotNull(
            text?.let {
                KakoShareOwn(COPY, getString(R.string.share_copy_link_to_clipboard), iconsR.drawable.mozac_ic_copy_24) {
                    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, it))
                    finish()
                }
            },
        )
        setContent {
            FirefoxTheme {
                KakoShareDialog(
                    send = send,
                    own = own,
                    onApp = { app ->
                        // A task of its own for the other app, as the system's sheet gives it.
                        val to = Intent(send).setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                        if (send.hasExtra(Intent.EXTRA_STREAM)) to.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        runCatching { startActivity(to) }.onFailure { KakoHints.toast(this, getString(R.string.share_error_snackbar)) }
                        finish()
                    },
                    onLink = { link ->
                        lifecycleScope.launch {
                            val sent = withContext(Dispatchers.IO) { KakoShareLinks.deliver(this@KakoShareActivity, link, send) }
                            if (!sent) KakoHints.toast(this@KakoShareActivity, getString(R.string.kako_share_app_gone))
                            finish()
                        }
                    },
                    onPicking = {},
                    onDismiss = ::finish,
                )
            }
        }
    }

    companion object {
        /** The pill that copies; the same on both ways to the dialog, so that its place is kept once. */
        const val COPY = "own:copy"

        /** Called once at start: android-components share through this dialog. */
        fun install() {
            ForkShare.own = ::show
        }

        // Shown over the screen in front, whatever context the caller has: over a custom tab too,
        // which is in a task of its own.
        private fun show(context: Context, send: Intent) {
            val front = KakoScreenView.front()
            val intent = Intent(front ?: context, KakoShareActivity::class.java).putExtra(Intent.EXTRA_INTENT, send)
            if (front == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            (front ?: context).startActivity(intent)
        }
    }
}
