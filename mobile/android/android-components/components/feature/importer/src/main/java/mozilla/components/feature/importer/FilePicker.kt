/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.feature.importer

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import mozilla.components.support.ktx.android.content.ForkFilePicker

@Composable
internal fun FilePicker(
    mimeType: String,
    onFileSelected: (Uri?) -> Unit,
) {
    val launcher =
        rememberLauncherForActivityResult(contract = GetBookmarks()) { uri ->
            onFileSelected(uri)
        }

    LaunchedEffect(Unit) {
        launcher.launch(mimeType)
    }
}

/** Fork: the app's own file dialog where it can be shown. */
private class GetBookmarks : ActivityResultContracts.GetContent() {
    override fun createIntent(context: Context, input: String): Intent =
        ForkFilePicker.redirect(context, super.createIntent(context, input), ForkFilePicker.Purpose.BOOKMARKS)
}
