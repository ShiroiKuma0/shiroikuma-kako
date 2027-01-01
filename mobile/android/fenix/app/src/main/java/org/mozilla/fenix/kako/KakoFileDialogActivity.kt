/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import mozilla.components.support.locale.LocaleAwareAppCompatActivity
import org.mozilla.fenix.R
import org.mozilla.fenix.theme.FirefoxTheme
import java.io.File

/**
 * Shows [KakoFileDialog] over the app, and answers in the form Android's picker does. Opened by
 * [KakoFilePick] alone; not exported.
 *
 * Where the page may also take a picture, a video or a sound from the camera or the recorder
 * (upstream offers those in Android's chooser), a small dialog asks for that first.
 */
class KakoFileDialogActivity : LocaleAwareAppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        if (KakoTheme.isEnabled(this)) theme.applyStyle(R.style.KakoThemeOverlay, true)
        super.onCreate(savedInstanceState)
        // The overlay gives every window the app's ground; the app must be seen around this one.
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        setResult(Activity.RESULT_CANCELED)

        val mode = KakoFileMode.entries.firstOrNull { it.name == intent.getStringExtra(KakoFilePick.EXTRA_MODE) }
        if (mode == null || !KakoFiles.allowed) {
            finish()
            return
        }
        val endings = intent.getStringArrayExtra(KakoFilePick.EXTRA_ENDINGS).orEmpty().toSet()
        val kinds = if (endings.isEmpty()) KakoFilePick.kinds(intent) else emptyList()
        val captures = IntentCompat.getParcelableArrayExtra(intent, Intent.EXTRA_INITIAL_INTENTS, Intent::class.java)
            .orEmpty().filterIsInstance<Intent>()
        val several = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
        val what = getString(intent.getIntExtra(KakoFilePick.EXTRA_WHAT, R.string.kako_files_for_page))
        val words = if (mode == KakoFileMode.OPEN) KakoFilePick.words(this, kinds, endings) else ""

        setContent {
            FirefoxTheme {
                var asking by rememberSaveable { mutableStateOf(captures.isNotEmpty()) }
                if (asking) {
                    CaptureChoice(what, captures, onFile = { asking = false })
                } else {
                    KakoFileDialog(
                        mode = mode,
                        start = intent.getStringExtra(KakoFilePick.EXTRA_START)?.let(::File),
                        what = if (words.isEmpty()) what else getString(R.string.kako_files_what_kinds, what, words),
                        asked = KakoFileAsked(
                            pictures = kinds.isNotEmpty() && kinds.all { it.startsWith("image/") || it.startsWith("video/") },
                            fits = { if (endings.isEmpty()) KakoFilePick.fits(it, kinds) else KakoFiles.ending(it) in endings },
                        ),
                        name = intent.getStringExtra(Intent.EXTRA_TITLE).orEmpty(),
                        several = several,
                        onDismiss = ::finish,
                        onPick = { directory, names -> answer(if (names.isEmpty()) listOf(directory) else names.map { File(directory, it) }, several) },
                    )
                }
            }
        }
    }

    /**
     * Hands the chosen [files] over. The answer names this app's own component: an intent without
     * one counts as leaving the app, and Android forbids `file:` addresses in that.
     */
    private fun answer(files: List<File>, several: Boolean) {
        val uris = files.map { Uri.fromFile(it) }
        val data = Intent(this, KakoFileDialogActivity::class.java).setData(uris.first())
        if (several) {
            data.clipData = ClipData.newRawUri(null, uris.first()).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
        }
        setResult(Activity.RESULT_OK, data)
        finish()
    }

    /** The camera or the recorder answers the page in this activity's place. */
    private fun capture(with: Intent) {
        val opened = runCatching { startActivity(Intent(with).addFlags(Intent.FLAG_ACTIVITY_FORWARD_RESULT)) }.isSuccess
        if (!opened) KakoHints.toast(this, getString(R.string.kako_files_capture_failed))
        finish()
    }

    @Composable
    private fun CaptureChoice(what: String, captures: List<Intent>, onFile: () -> Unit) {
        FileSubDialog(
            onDismiss = ::finish,
            title = what,
            icon = Icons.AutoMirrored.Rounded.InsertDriveFile,
            iconTint = fileRole(KakoSlot.FILE_OPEN),
            buttons = { FilePill(stringResource(android.R.string.cancel), onClick = ::finish) },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuRow(Icons.AutoMirrored.Rounded.InsertDriveFile, fileRole(KakoSlot.FILE_OPEN), stringResource(R.string.kako_files_capture_file), onClick = onFile)
                captures.forEach { with ->
                    when (with.action) {
                        MediaStore.ACTION_IMAGE_CAPTURE ->
                            MenuRow(Icons.Rounded.PhotoCamera, fileRole(KakoSlot.FOUND_PICTURES), stringResource(R.string.kako_files_capture_picture)) { capture(with) }
                        MediaStore.ACTION_VIDEO_CAPTURE ->
                            MenuRow(Icons.Rounded.Videocam, fileRole(KakoSlot.FOUND_VIDEOS), stringResource(R.string.kako_files_capture_video)) { capture(with) }
                        MediaStore.Audio.Media.RECORD_SOUND_ACTION ->
                            MenuRow(Icons.Rounded.Mic, fileRole(KakoSlot.FOUND_AUDIO), stringResource(R.string.kako_files_capture_sound)) { capture(with) }
                    }
                }
            }
        }
    }
}
