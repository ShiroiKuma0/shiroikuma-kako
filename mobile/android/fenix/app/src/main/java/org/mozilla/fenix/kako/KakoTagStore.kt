/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * The tag list: an Org file that all of 白い熊's apps share ([KakoTagList] reads it); its path is a setting of the UI page. This
 * app only reads it. Without it the search works, but other words do not find a tag.
 */
object KakoTagStore {
    private const val PATH = "kako_files_tag_list"
    var path by mutableStateOf("")
        private set

    private var kept: List<KakoTag> = emptyList()
    private var keptOf = ""

    private fun prefs(context: Context) = KakoTheme.prefs(context)

    fun load(context: Context) { path = prefs(context).getString(PATH, "").orEmpty() }

    fun store(context: Context, to: String) { path = to; prefs(context).edit().putString(PATH, to).apply() }

    /** The tags of the list, read again when the file has changed; empty without one. Not for the main thread. */
    @Synchronized
    fun tags(): List<KakoTag> {
        val file = File(path.ifEmpty { return emptyList() })
        val state = "$path|${file.length()}|${file.lastModified()}"
        if (state != keptOf) { kept = runCatching { KakoTagList.parse(file.readText()) }.getOrDefault(emptyList()); keptOf = state }
        return kept
    }
}
