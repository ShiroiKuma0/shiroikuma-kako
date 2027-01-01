/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mozilla.fenix.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.Collator
import kotlin.math.roundToInt

// The icon of any app and any picture as the icon of a pill of the share dialog (白い熊, 2026-12-31; the
// theme's "The editor of a share pill"). Either is kept with the pill as a small PNG, so that it stays
// when the app or the picture is gone. After 白い熊 空中線 (sk/SkShareIcons.kt).

/** A picture chosen for a pill: a PNG in Base64, and whether it is the icon of an app or came from a file. */
internal data class KakoSharePicture(val png: String, val ofApp: Boolean) {
    val image: Painter? by lazy { KakoShareIcons.unpacked(png) }
}

internal object KakoShareIcons {
    /** Every kept picture is a square of this many pixels. */
    private const val EDGE = 96
    private const val QUALITY = 100

    fun packed(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, QUALITY, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun unpacked(png: String): Painter? = runCatching {
        Base64.decode(png, Base64.DEFAULT).let { BitmapPainter(BitmapFactory.decodeByteArray(it, 0, it.size).asImageBitmap()) }
    }.getOrNull()

    /** The icon of the app [id]. Not for the main thread. */
    fun ofApp(context: Context, id: String): KakoSharePicture? = runCatching {
        KakoSharePicture(packed(context.packageManager.getApplicationIcon(id).toBitmap(EDGE, EDGE)), ofApp = true)
    }.getOrNull()

    /** The middle square of the picture at [uri]; null where it cannot be read. Not for the main thread. */
    fun ofFile(context: Context, uri: Uri): KakoSharePicture? = runCatching { KakoSharePicture(packed(square(context, uri)), ofApp = false) }.getOrNull()

    private fun square(context: Context, uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = uri.path?.takeIf { uri.scheme == "file" }?.let { ImageDecoder.createSource(File(it)) } ?: ImageDecoder.createSource(context.contentResolver, uri)
            // Read at the size it is kept in, and turned as the camera says: a large photo is never whole in memory.
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val by = EDGE / minOf(info.size.width, info.size.height).toFloat()
                val wide = (info.size.width * by).roundToInt().coerceAtLeast(EDGE)
                val tall = (info.size.height * by).roundToInt().coerceAtLeast(EDGE)
                decoder.setTargetSize(wide, tall)
                val left = (wide - EDGE) / 2
                val top = (tall - EDGE) / 2
                decoder.crop = Rect(left, top, left + EDGE, top + EDGE)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        fun read(options: BitmapFactory.Options): Bitmap? = context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, options) }
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        read(size)
        var by = 1
        while (minOf(size.outWidth, size.outHeight) / (by * 2) >= EDGE) by *= 2
        return ThumbnailUtils.extractThumbnail(read(BitmapFactory.Options().apply { inSampleSize = by }), EDGE, EDGE)
    }

    /** An installed app; its icon is read when its row comes into sight. */
    class App(val id: String, val name: String, val info: ApplicationInfo) {
        var icon by mutableStateOf<Painter?>(null)
        val isSister: Boolean get() = id.startsWith("shiroikuma.")
    }

    /** Every installed app that has an icon, by name. Not for the main thread. */
    fun apps(context: Context): List<App> {
        val pm = context.packageManager
        val collator = Collator.getInstance()
        return pm.getInstalledApplications(0)
            .filter { it.icon != 0 }
            .map { App(it.packageName, it.loadLabel(pm).toString(), it) }
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
    }
}

/** The list of the installed apps, searched by name or app ID; a tap hands over the ID of the app. */
@Composable
internal fun KakoAppIconDialog(onDismiss: () -> Unit, onPicked: (String) -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var sisters by remember { mutableStateOf(false) }
    val apps by produceState<List<KakoShareIcons.App>?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { KakoShareIcons.apps(context) }.getOrDefault(emptyList()) }
    }
    val found = remember(apps, query, sisters) {
        val word = query.trim()
        apps.orEmpty().filter { (!sisters || it.isSister) && (it.name.contains(word, ignoreCase = true) || it.id.contains(word, ignoreCase = true)) }
    }
    FileSubDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.kako_share_app_icon_title),
        icon = Icons.Rounded.Apps,
        iconTint = fileRole(KakoSlot.FOUND_APPS),
        wide = true,
        scrolls = false,
        pinned = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KakoFilterFamily(sisters) { sisters = !sisters }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) { KakoFilterSearch(query, { query = it }, stringResource(R.string.kako_share_app_icon_hint), found.size, apps.orEmpty().size) }
            }
            Spacer(Modifier.height(8.dp))
        },
        buttons = { FilePill(stringResource(android.R.string.cancel), onClick = onDismiss) },
    ) {
        if (found.isEmpty()) {
            val says = if (apps == null) R.string.kako_files_reading else R.string.kako_share_app_icon_none
            Text(stringResource(says), color = fileRole(KakoSlot.NOTE), fontSize = 15.sp, modifier = Modifier.padding(8.dp))
        } else {
            LazyVerticalGrid(GridCells.Adaptive(280.dp), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(found, key = { it.id }) { AppRow(it) { onPicked(it.id) } }
            }
        }
    }
}

@Composable
private fun AppRow(app: KakoShareIcons.App, onClick: () -> Unit) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { 32.dp.roundToPx() }
    LaunchedEffect(app) {
        if (app.icon == null) {
            app.icon = withContext(Dispatchers.IO) { runCatching { BitmapPainter(app.info.loadIcon(context.packageManager).toBitmap(px, px).asImageBitmap()) }.getOrNull() }
        }
    }
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp)) { app.icon?.let { Image(it, null, Modifier.fillMaxSize()) } }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(app.name, color = fileRole(KakoSlot.LIST_TEXT), fontSize = 16.sp, lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app.id, color = fileRole(KakoSlot.LIST_SECONDARY), fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
        }
    }
}
