/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import mozilla.components.compose.base.button.TextButton
import mozilla.components.concept.storage.VisitInfo
import mozilla.components.concept.storage.VisitType
import org.mozilla.fenix.R
import org.mozilla.fenix.compose.Favicon
import org.mozilla.fenix.compose.home.HomeSectionHeader
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.home.ui.horizontalMargin
import org.mozilla.fenix.theme.FirefoxTheme
import org.mozilla.fenix.wallpapers.WallpaperTheme

private const val ROW_HEIGHT_DP = 44
private const val MIN_ROWS = 6
private const val MAX_ROWS = 40

/** A page visited several times in a row fills the list with itself; more is read than shown, to drop the repeats. */
private const val READ_FACTOR = 5

private val EXCLUDED_VISITS =
    listOf(
        VisitType.DOWNLOAD,
        VisitType.REDIRECT_PERMANENT,
        VisitType.REDIRECT_TEMPORARY,
        VisitType.RELOAD,
        VisitType.EMBED,
        VisitType.FRAMED_LINK,
    )

/**
 * The home page's history section (白い熊, 2026-12-07): the pages visited last, newest first, one line each — about
 * as many as fill one screen height — and a button that opens all of them.
 *
 * It is plain history: no groups, no "recently closed", each address once, at its latest visit. The list is read
 * again whenever the screen comes back to the front.
 *
 * @param onOpen Invoked with the title and the address of the row that was tapped.
 * @param onShowAll Invoked by the header's button, which leads to the history screen.
 */
@Composable
internal fun KakoHomeHistory(
    onOpen: (title: String?, url: String) -> Unit,
    onShowAll: () -> Unit,
) {
    val context = LocalContext.current
    val rows = (LocalConfiguration.current.screenHeightDp / ROW_HEIGHT_DP).coerceIn(MIN_ROWS, MAX_ROWS)

    var resumes by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumes++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val visits by produceState(emptyList<VisitInfo>(), rows, resumes) { value = latestVisits(context, rows) }
    if (visits.isEmpty()) return

    Spacer(modifier = Modifier.height(40.dp))

    HomeSectionHeader(
        headerText = stringResource(R.string.library_history),
        modifier = Modifier.padding(horizontal = horizontalMargin),
        description = stringResource(R.string.past_explorations_show_all_content_description_2),
        onButtonClick = onShowAll,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Column(modifier = Modifier.fillMaxWidth()) {
        visits.forEach { visit ->
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(ROW_HEIGHT_DP.dp)
                        .clickable { onOpen(visit.title, visit.url) }
                        .padding(horizontal = horizontalMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Favicon(url = visit.url, size = 20.dp)

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = visit.title?.takeIf { it.isNotBlank() } ?: visit.url,
                    color = WallpaperTheme.onWallpaper,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = FirefoxTheme.typography.body1,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    TextButton(
        onClick = { openAll(context, visits) },
        colors = ButtonDefaults.textButtonColors(contentColor = WallpaperTheme.onWallpaper),
    ) {
        Text(
            text = stringResource(R.string.kako_home_history_open_all, visits.size),
            style = FirefoxTheme.typography.button,
            maxLines = 1,
        )
    }
}

private suspend fun latestVisits(context: Context, rows: Int): List<VisitInfo> =
    context.components.core.historyStorage
        .getVisitsPaginated(offset = 0, count = rows.toLong() * READ_FACTOR, excludeTypes = EXCLUDED_VISITS)
        .sortedByDescending { it.visitTime }
        .distinctBy { it.url }
        .take(rows)

/**
 * Opens every listed page in an ordinary tab of its own, in the order of the list, behind the current one. The tabs
 * are not loaded until they are looked at, as restored tabs are — a screenful of pages loading at once is what this
 * avoids.
 */
private fun openAll(context: Context, visits: List<VisitInfo>) {
    val addTab = context.components.useCases.tabsUseCases.addTab
    visits.forEach { visit ->
        addTab(url = visit.url, selectTab = false, startLoading = false, title = visit.title.orEmpty())
    }
    KakoHints.toast(context, context.getString(R.string.kako_home_history_opened, visits.size))
}
