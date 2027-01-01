/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.webkit.MimeTypeMap
import androidx.activity.result.contract.ActivityResultContract
import androidx.annotation.StringRes
import androidx.core.content.IntentCompat
import mozilla.components.support.ktx.android.content.ForkFilePicker
import org.mozilla.fenix.R

/**
 * 白い熊 火狐: the way to the app's own file dialog. Nothing in the app opens Android's picker by
 * itself: an intent that asks for one is handed to [own], which turns it into the intent of
 * [KakoFileDialogActivity], or answers null where the access to all files is missing — then
 * Android's picker is opened as before, so that the action never fails.
 *
 * The dialog answers in the form Android's picker does, with addresses `file://…` in the place of
 * `content://…`. Such an address needs no permission to be kept; [path] gives the plain path.
 */
object KakoFilePick {
    internal const val EXTRA_MODE = "shiroikuma.kako.extra.FILE_MODE"
    internal const val EXTRA_WHAT = "shiroikuma.kako.extra.FILE_WHAT"
    internal const val EXTRA_ENDINGS = "shiroikuma.kako.extra.FILE_ENDINGS"
    internal const val EXTRA_START = "shiroikuma.kako.extra.FILE_START"

    /** Called once at start: the pickers of android-components go through [own] too. */
    fun install() {
        ForkFilePicker.own = { context, intent, purpose ->
            when (purpose) {
                ForkFilePicker.Purpose.PAGE_FILE -> own(context, intent, R.string.kako_files_for_page)
                ForkFilePicker.Purpose.PAGE_DIRECTORY -> own(context, intent, R.string.kako_files_for_page_directory)
                ForkFilePicker.Purpose.EXTENSION -> own(context, intent, R.string.kako_files_for_extension, XPI)
                ForkFilePicker.Purpose.BOOKMARKS -> own(context, intent, R.string.kako_files_for_bookmarks)
            }
        }
    }

    /**
     * The dialog for what [intent] asks Android's picker for; null without the access to all files.
     *
     * @param what What the file or directory is for: the line under the title.
     * @param endings The endings of the names that are taken, where the kinds of the intent do not say it.
     */
    fun own(context: Context, intent: Intent, @StringRes what: Int, endings: Set<String> = emptySet()): Intent? {
        if (!KakoFiles.allowed) return null
        val mode = when (intent.action) {
            Intent.ACTION_OPEN_DOCUMENT_TREE -> KakoFileMode.DIRECTORY
            Intent.ACTION_CREATE_DOCUMENT -> KakoFileMode.SAVE
            else -> KakoFileMode.OPEN
        }
        val start = IntentCompat.getParcelableExtra(intent, DocumentsContract.EXTRA_INITIAL_URI, Uri::class.java)
        return Intent(context, KakoFileDialogActivity::class.java)
            .setType(intent.type)
            .putExtra(EXTRA_MODE, mode.name)
            .putExtra(EXTRA_WHAT, what)
            .putExtra(EXTRA_ENDINGS, endings.toTypedArray())
            .putExtra(EXTRA_START, KakoFiles.directory(start)?.path)
            .putExtra(Intent.EXTRA_TITLE, intent.getStringExtra(Intent.EXTRA_TITLE))
            .putExtra(Intent.EXTRA_MIME_TYPES, intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
            .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false))
            .putExtra(
                Intent.EXTRA_INITIAL_INTENTS,
                IntentCompat.getParcelableArrayExtra(intent, Intent.EXTRA_INITIAL_INTENTS, Intent::class.java),
            )
    }

    /** The plain path of an address the dialog gave; null for one of Android's picker. */
    fun path(uri: Uri): String? = uri.path.takeIf { uri.scheme == "file" }

    /** The kinds an intent asks for; empty where every file is taken. */
    internal fun kinds(intent: Intent): List<String> {
        val asked = intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.filter { !it.isNullOrBlank() }?.ifEmpty { null }
            ?: listOfNotNull(intent.type)
        // A kind the system has no ending for cannot be told from a name: then every file is offered.
        val open = asked.any { it == "*/*" || it == "application/octet-stream" || !it.endsWith("/*") && !MimeTypeMap.getSingleton().hasMimeType(it) }
        return if (open) emptyList() else asked.distinct()
    }

    /** Whether a file called [name] is of one of the [kinds]. */
    internal fun fits(name: String, kinds: List<String>): Boolean {
        if (kinds.isEmpty()) return true
        val kind = MimeTypeMap.getSingleton().getMimeTypeFromExtension(KakoFiles.ending(name)) ?: return false
        return kinds.any { if (it.endsWith("/*")) kind.startsWith(it.dropLast(1)) else kind.equals(it, ignoreCase = true) }
    }

    /** The kinds as a person reads them: "Pictures, PDF". */
    internal fun words(context: Context, kinds: List<String>, endings: Set<String>): String =
        if (endings.isNotEmpty()) {
            endings.joinToString(", ") { it.uppercase() }
        } else {
            kinds.map {
                when {
                    it.startsWith("image/") && it.endsWith("*") -> context.getString(R.string.kako_search_kind_pictures)
                    it.startsWith("video/") && it.endsWith("*") -> context.getString(R.string.kako_search_kind_videos)
                    it.startsWith("audio/") && it.endsWith("*") -> context.getString(R.string.kako_search_kind_audio)
                    else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(it)?.uppercase() ?: it
                }
            }.distinct().joinToString(", ")
        }

    internal val XPI = setOf("xpi", "zip")
}

/** One of AndroidX's contracts for a picker, answered by the app's own dialog where that can be shown. */
class KakoFileContract<I, O>(
    private val of: ActivityResultContract<I, O>,
    @param:StringRes private val what: Int,
    private val endings: Set<String> = emptySet(),
) : ActivityResultContract<I, O>() {
    override fun createIntent(context: Context, input: I): Intent =
        of.createIntent(context, input).let { KakoFilePick.own(context, it, what, endings) ?: it }

    override fun getSynchronousResult(context: Context, input: I): SynchronousResult<O>? = of.getSynchronousResult(context, input)

    override fun parseResult(resultCode: Int, intent: Intent?): O = of.parseResult(resultCode, intent)
}
