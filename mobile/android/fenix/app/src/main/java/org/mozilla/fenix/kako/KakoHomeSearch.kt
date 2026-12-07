/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What is typed into the home page's address bar (白い熊, 2026-12-07). The home page stays in view while its
 * address bar is edited — no list of suggestions is laid over it — and its own sections show what matches the text.
 */
object KakoHomeSearch {
    /** The text being typed; empty when the address bar is not edited. */
    var query by mutableStateOf("")

    /** Whether [title] or [url] holds every word of [query], in any order and any case. */
    fun matches(query: String, title: String?, url: String?): Boolean {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.all { word ->
            title?.contains(word, ignoreCase = true) == true || url?.contains(word, ignoreCase = true) == true
        }
    }
}
