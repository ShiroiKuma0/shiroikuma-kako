/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.SdCard
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// How a pill of the share dialog looks: what it is by itself (KakoShareTarget) and what was changed on
// it in its editor (KakoShareEdit), put together. The dialog, its menus and the editor's preview draw
// from here. After 白い熊 空中線 (sk/SkSharePill.kt).

/** The glyphs a pill can wear. The keys are the same in every 白い熊 app: those of the quick targets of 書類管理. */
internal val KAKO_SHARE_GLYPHS: Map<String, ImageVector> = linkedMapOf(
    "folder" to Icons.Outlined.Folder,
    "move" to Icons.AutoMirrored.Rounded.DriveFileMove,
    "send" to Icons.AutoMirrored.Rounded.Send,
    "terminal" to Icons.Outlined.Terminal,
    "movie" to Icons.Rounded.Movie,
    "video" to Icons.Outlined.Movie,
    "image" to Icons.Outlined.Image,
    "camera" to Icons.Outlined.PhotoCamera,
    "audio" to Icons.Rounded.MusicNote,
    "book" to Icons.Rounded.Book,
    "document" to Icons.AutoMirrored.Outlined.Article,
    "archive" to Icons.Rounded.Archive,
    "android" to Icons.Rounded.Android,
    "download" to Icons.Outlined.FileDownload,
    "cloud" to Icons.Rounded.Cloud,
    "computer" to Icons.Outlined.Computer,
    "sd" to Icons.Outlined.SdCard,
    "lock" to Icons.Outlined.Lock,
    "home" to Icons.Rounded.Home,
    "work" to Icons.Rounded.Work,
    "star" to Icons.Rounded.Star,
    "heart" to Icons.Rounded.Favorite,
    "bookmark" to Icons.Rounded.Bookmark,
    "person" to Icons.Outlined.Person,
    "bolt" to Icons.Rounded.Bolt,
)

/** The colours the editor offers after "Own colours", as data; the last swatch opens the picker. */
internal val KAKO_SHARE_COLORS =
    listOf(0xFF3399FF, 0xFFFFFF00, 0xFF8C8C00, 0xFFFF2222, 0xFFFF8800, 0xFF33DD33, 0xFF00DDEE, 0xFFAA66FF, 0xFFFFFFFF).map { it.toInt() }

// The badge: the part of the icon's place it takes, and what the icon leaves for it.
private const val BADGE = 0.54f
private const val BADGE_EDGE = 0.08f
private const val WITH_BADGE = 0.86f

internal fun KakoShareTarget.shownName(edit: KakoShareEdit?): String = edit?.name ?: label

/** A colour changes the glyph alone, unless the frame and the text were switched on too. */
@Composable
internal fun shareFrameColor(edit: KakoShareEdit?): Color = edit?.color?.takeIf { edit.frame }?.let { Color(it) } ?: fileRole(KakoSlot.MENU_ROW_FRAME)

@Composable
internal fun shareTextColor(edit: KakoShareEdit?): Color = edit?.color?.takeIf { edit.text }?.let { Color(it) } ?: fileRole(KakoSlot.MENU_LABEL)

/** The colour of a glyph on this pill as long as none was chosen. */
@Composable
internal fun KakoShareTarget.glyphColor(): Color = fileRole(if (own != null) KakoSlot.MENU_ICON_SHARE else KakoSlot.MENU_LABEL)

/**
 * What the pill wears by itself: the picture its destination came with, else the icon of the app; both
 * are never tinted. What the browser itself does has a glyph there, which takes the [color].
 */
@Composable
internal fun KakoShareOwnIcon(target: KakoShareTarget, modifier: Modifier, color: Int? = null) {
    val icon = target.picture ?: target.icon
    when {
        icon == null -> Icon(Icons.Rounded.Share, null, tint = target.glyphColor(), modifier = modifier)
        target.own != null -> Icon(icon, null, tint = color?.let { Color(it) } ?: target.glyphColor(), modifier = modifier)
        else -> Image(icon, null, modifier)
    }
}

/** The pill as it looks with [edit], for the editor and its colour picker. */
@Composable
internal fun KakoSharePreview(target: KakoShareTarget, edit: KakoShareEdit?) {
    Row(
        Modifier.clip(filePillShape())
            .background(fileRole(KakoSlot.DIALOG_BACKGROUND))
            .filePillFrame(true, shareFrameColor(edit))
            .padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KakoShareIcon(target, edit, 28.dp)
        Spacer(Modifier.width(10.dp))
        Text(target.shownName(edit), color = shareTextColor(edit), fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The icon of a pill. Where it is a chosen glyph or a picture, its original small icon stands at the
 * lower right, on a disc of the ground, so that it stays plain where the item goes.
 */
@Composable
internal fun KakoShareIcon(target: KakoShareTarget, edit: KakoShareEdit?, size: Dp, modifier: Modifier = Modifier) {
    val chosen = edit?.picture?.image
    val glyph = if (chosen != null) null else edit?.icon?.let { KAKO_SHARE_GLYPHS[it] }
    val badge = target.icon?.takeIf { chosen != null || glyph != null || target.picture != null }
    Box(modifier.size(size)) {
        // A little smaller than the place, so that the badge can stand out of it.
        val base = Modifier.size(if (badge != null) size * WITH_BADGE else size)
        if (chosen != null) {
            Image(chosen, null, base)
        } else if (glyph != null) {
            Icon(glyph, null, tint = edit?.color?.let { Color(it) } ?: target.glyphColor(), modifier = base)
        } else {
            KakoShareOwnIcon(target, base, edit?.color)
        }
        if (badge != null) {
            Box(Modifier.align(Alignment.BottomEnd).size(size * BADGE).clip(CircleShape).background(fileRole(KakoSlot.DIALOG_BACKGROUND))) {
                val small = Modifier.fillMaxSize().padding(size * BADGE * BADGE_EDGE)
                if (target.own != null) Icon(badge, null, tint = target.glyphColor(), modifier = small) else Image(badge, null, small)
            }
        }
    }
}
