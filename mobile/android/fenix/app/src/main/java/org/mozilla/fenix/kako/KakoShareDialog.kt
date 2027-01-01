/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mozilla.fenix.R
import java.text.Collator
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Something the browser itself does with what is shared: copies it, prints it, sends it to a device of the account. */
class KakoShareOwn(val key: String, val label: String, @param:DrawableRes val icon: Int, val run: () -> Unit)

/** An app that takes what is shared. */
class KakoShareApp(val component: ComponentName, val label: String, val icon: Drawable)

/**
 * One pill of the dialog as it is by itself: an app, something the browser does ([own]), or a place
 * inside an app ([link]). [icon] is that of the app behind it, null when it is gone; [label] is the
 * original name, by which the first order goes.
 */
internal class KakoShareTarget(
    val key: String,
    val label: String,
    val icon: Painter?,
    val app: KakoShareApp? = null,
    val own: KakoShareOwn? = null,
    val link: KakoShareLinks.Link? = null,
) {
    /** The picture the destination came with. */
    val picture: Painter? = link?.picture?.let { KakoShareIcons.unpacked(it) }
}

/** What stands over the dialog. */
private sealed class Over {
    class Held(val target: KakoShareTarget) : Over()

    /** The editor; [isNew]: of a protected destination that is not kept yet. */
    class Edit(val target: KakoShareTarget, val isNew: Boolean = false) : Over()
    data object Add : Over()
    data object Hidden : Over()
}

private const val ICON_PX = 128
private const val WIDE_DP = 600
private const val HALO_STEPS = 12
private const val HALO_COVER = 0.97f

/**
 * The share dialog of the house (白い熊, 2026-12-31; the theme's "Share dialog"), in the place of the
 * system's sheet: every app that takes what is shared as an outlined pill with its own icon, in two
 * columns where the screen is wide. A pill held and moved keeps its new place for every later share;
 * held and let go, it shows its menu. "Add…" is always the last. After 白い熊 記事 (sk/SkShare.java).
 *
 * @param send What is shared: an `ACTION_SEND`, not wrapped into a chooser.
 * @param own What the browser itself can do with it; those pills are moved and hidden as the others are.
 * @param onApp An app was tapped. @param onLink A direct target was tapped.
 * @param onPicking The dialog opens another app to have a direct target chosen, and stays.
 */
@Composable
internal fun KakoShareDialog(
    send: Intent,
    own: List<KakoShareOwn>,
    onApp: (KakoShareApp) -> Unit,
    onLink: (KakoShareLinks.Link) -> Unit,
    onPicking: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var again by remember { mutableIntStateOf(0) }
    var over by remember { mutableStateOf<Over?>(null) }
    // Names and icons of some thirty apps are read from their packages: not on the main thread.
    val apps by produceState<List<KakoShareTarget>?>(null) { value = withContext(Dispatchers.IO) { apps(context, send) } }
    val links by produceState<List<KakoShareTarget>?>(null, again) { value = withContext(Dispatchers.IO) { links(context, send) } }
    val edits = remember(again) { KakoShareLinks.edits(context) }
    val ownPills = own.map { KakoShareTarget(it.key, it.label, painterResource(it.icon), own = it) }
    val present by rememberUpdatedState(own.associateBy { it.key })

    val shown = remember { mutableStateListOf<KakoShareTarget>() }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(apps, links, own.map { it.key + it.label }) {
        val all = (links ?: return@LaunchedEffect) + ownPills + (apps ?: return@LaunchedEffect)
        val hidden = KakoShareLinks.hidden(context).toSet()
        val places = KakoShareLinks.order(context).withIndex().associate { it.value to it.index }
        shown.clear()
        // A pill without a place, a new one, stays behind those that have one.
        shown.addAll(all.filter { it.key !in hidden }.sortedBy { places[it.key] ?: Int.MAX_VALUE })
        ready = true
    }

    var pickedFrom by rememberSaveable { mutableStateOf("") }
    val unnamed = stringResource(R.string.kako_share_unnamed)
    val exists = stringResource(R.string.kako_share_exists)
    val picker = rememberLauncherForActivityResult(KakoShareLinks.Pick()) { picked ->
        if (picked != null) {
            val link = KakoShareLinks.Link(pickedFrom, picked.destination, picked.label ?: unnamed, picked.picture)
            when {
                KakoShareLinks.links(context).any { it.key == link.key } -> KakoHints.toast(context, exists)
                // Nothing of a protected contact is kept before it was looked at.
                picked.guarded -> over = Over.Edit(target(context, link), isNew = true)
                else -> {
                    KakoShareLinks.save(context, null, link, null)
                    again++
                }
            }
        }
    }

    Box(
        Modifier.fillMaxSize()
            .background(fileRole(KakoSlot.SCRIM))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!ready) return@Box
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            // The margins of 16 dp belong to the width of the screen.
            val columns = if (maxWidth + 32.dp >= WIDE_DP.dp) 2 else 1
            val shape = RoundedCornerShape(24.dp)
            Column(
                Modifier.widthIn(max = if (columns == 2) 620.dp else 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .clip(shape)
                    .background(fileRole(KakoSlot.DIALOG_BACKGROUND))
                    .border(3.dp, fileRole(KakoSlot.DIALOG_BORDER), shape)
                    // A tap between the pills is not one beside the dialog.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {}
                    .padding(3.dp),
            ) {
                Row(Modifier.padding(start = 17.dp, end = 17.dp, top = 17.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Share, null, tint = fileRole(KakoSlot.DIALOG_TITLE), modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.share_header_2),
                        color = fileRole(KakoSlot.DIALOG_TITLE),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Pills(
                    shown = shown,
                    edits = edits,
                    columns = columns,
                    modifier = Modifier.weight(1f, fill = false),
                    onTap = { t ->
                        t.app?.let(onApp)
                        t.link?.let(onLink)
                        t.own?.let { (present[it.key] ?: it).run() }
                    },
                    onHeld = { over = Over.Held(it) },
                    onAdd = { over = Over.Add },
                    onDismiss = onDismiss,
                )
            }
        }
    }

    fun close() {
        over = null
    }
    when (val o = over) {
        null -> Unit
        is Over.Held -> HeldMenu(
            o.target,
            edits[o.target.key],
            shown,
            onEdit = { over = Over.Edit(o.target) },
            onClose = ::close,
            onAgain = {
                close()
                again++
            },
        )
        is Over.Edit -> KakoShareEditor(o.target, o.isNew, onPicking = onPicking, onDismiss = ::close) {
            close()
            again++
        }
        Over.Add -> AddMenu(
            onHidden = { over = Over.Hidden },
            onClose = ::close,
            onPick = { app ->
                close()
                pickedFrom = app
                onPicking()
                runCatching { picker.launch(app to null) }
                    .onFailure { KakoHints.toast(context, context.getString(R.string.kako_share_app_gone)) }
            },
        )
        Over.Hidden -> HiddenMenu(own, ::close) { key ->
            KakoShareLinks.setHidden(context, key, false)
            close()
            again++
        }
    }
}

// ---------------------------------------------------------------------- the targets

private fun painter(icon: Drawable): Painter = BitmapPainter(icon.toBitmap(ICON_PX, ICON_PX).asImageBitmap())

private fun apps(context: Context, send: Intent): List<KakoShareTarget> {
    val pm = context.packageManager
    val collator = Collator.getInstance()
    return pm.queryIntentActivities(send, PackageManager.MATCH_DEFAULT_ONLY)
        .filter { it.activityInfo.exported && it.activityInfo.packageName != context.packageName }
        .map {
            val app = KakoShareApp(ComponentName(it.activityInfo.packageName, it.activityInfo.name), it.loadLabel(pm).toString(), it.loadIcon(pm))
            KakoShareTarget(app.component.flattenToString(), app.label, painter(app.icon), app = app)
        }
        .distinctBy { it.key }
        .sortedWith { a, b -> collator.compare(a.label, b.label) }
}

// Where the app of a direct target is gone, the pill stays without an icon, so that it can be removed.
private fun target(context: Context, link: KakoShareLinks.Link) =
    KakoShareTarget(link.key, link.name, runCatching { painter(context.packageManager.getApplicationIcon(link.app)) }.getOrNull(), link = link)

// A mail with a fixed receiver goes to a direct target too, by its file or its text and never with the
// address; an empty one has nothing to give.
private fun links(context: Context, send: Intent): List<KakoShareTarget> {
    val empty = !send.hasExtra(Intent.EXTRA_STREAM) && send.getCharSequenceExtra(Intent.EXTRA_TEXT).isNullOrBlank()
    return if (empty && send.hasExtra(Intent.EXTRA_EMAIL)) emptyList() else KakoShareLinks.links(context).map { target(context, it) }
}

// ---------------------------------------------------------------------- the list

/** How far the list is scrolled, in pixels: what lies above of what is shown, and what lies below. */
private fun LazyGridState.beyond(columns: Int, gap: Float): Pair<Float, Float> {
    val info = layoutInfo
    val first = info.visibleItemsInfo.firstOrNull() ?: return 0f to 0f
    val line = first.size.height + gap
    val above = first.index / columns * line - first.offset.y
    val all = (info.totalItemsCount + columns - 1) / columns * line - gap
    val room = (info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding).toFloat()
    return (if (canScrollBackward) max(0f, above) else 0f) to (if (canScrollForward) max(0f, all - room - above) else 0f)
}

@Composable
@Suppress("LongParameterList", "LongMethod")
private fun Pills(
    shown: MutableList<KakoShareTarget>,
    edits: Map<String, KakoShareEdit>,
    columns: Int,
    modifier: Modifier,
    onTap: (KakoShareTarget) -> Unit,
    onHeld: (KakoShareTarget) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val grid = rememberLazyGridState()
    val gap = with(density) { 6.dp.toPx() }
    var held by remember { mutableStateOf<String?>(null) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }

    // Puts the held pill where the finger is.
    fun place() {
        val key = held ?: return
        val from = shown.indexOfFirst { it.key == key }
        val seen = grid.layoutInfo.visibleItemsInfo
        val laid = seen.firstOrNull { it.key == key }
        // The last move has not been laid out yet.
        if (from < 0 || laid != null && laid.index != from) return
        val to = seen.firstOrNull {
            it.key != key && it.index < shown.size &&
                Rect(Offset(it.offset.x.toFloat(), it.offset.y.toFloat()), Size(it.size.width.toFloat(), it.size.height.toFloat())).contains(finger)
        }?.index ?: return
        // The list would follow its first pill to the new place.
        grid.requestScrollToItem(grid.firstVisibleItemIndex, grid.firstVisibleItemScrollOffset)
        shown.add(to, shown.removeAt(from))
    }

    // Held near an end of the list, the pill takes the list along.
    LaunchedEffect(held) {
        val edge = with(density) { 48.dp.toPx() }
        val step = with(density) { 7.dp.toPx() }
        val from = finger
        while (held != null) {
            withFrameNanos {}
            if ((finger - from).getDistance() < edge / 4) continue
            val by = when {
                finger.y < edge -> -step
                finger.y > grid.layoutInfo.viewportEndOffset - edge -> step
                else -> continue
            }
            grid.scrollBy(by)
            place()
        }
    }

    Box(modifier) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = grid,
            userScrollEnabled = held == null,
            // Below the last line there is room for the button that floats over the list.
            contentPadding = PaddingValues(top = 7.dp, bottom = 49.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp).pointerInput(Unit) {
                var moved = false
                var way = Offset.Zero
                fun end(done: Boolean) {
                    val target = shown.firstOrNull { it.key == held }
                    held = null
                    if (moved) KakoShareLinks.keepOrder(context, shown.map { it.key }) else if (done && target != null) onHeld(target)
                }
                detectDragGesturesAfterLongPress(
                    onDragStart = { at ->
                        val here = at + Offset(0f, grid.layoutInfo.viewportStartOffset.toFloat())
                        moved = false
                        way = Offset.Zero
                        finger = here
                        grid.layoutInfo.visibleItemsInfo.firstOrNull {
                            it.index < shown.size && here.x >= it.offset.x && here.x <= it.offset.x + it.size.width &&
                                here.y >= it.offset.y && here.y <= it.offset.y + it.size.height
                        }?.let {
                            grab = here - Offset(it.offset.x.toFloat(), it.offset.y.toFloat())
                            held = shown[it.index].key
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, by ->
                        change.consume()
                        way += by
                        finger += by
                        if (held != null && (moved || way.getDistance() > viewConfiguration.touchSlop)) {
                            moved = true
                            place()
                        }
                    },
                    onDragEnd = { end(true) },
                    onDragCancel = { end(false) },
                )
            },
        ) {
            itemsIndexed(shown, key = { _, t -> t.key }) { _, t ->
                val mine = held == t.key
                val place = if (mine) {
                    Modifier.zIndex(1f).graphicsLayer {
                        grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == t.key }?.let {
                            translationX = finger.x - grab.x - it.offset.x
                            translationY = finger.y - grab.y - it.offset.y
                        }
                    }
                } else {
                    Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                }
                // Let go after it was held, a pill is not tapped. Of a finger that kept completely still the
                // tap takes the lifting, and the grid is told that the press was broken off: the menu opens from here.
                val edit = edits[t.key]
                Pill(
                    t.shownName(edit),
                    thick = mine,
                    modifier = place,
                    frame = shareFrameColor(edit),
                    ink = shareTextColor(edit),
                    onClick = { if (held == null) onTap(t) else if (held == t.key) onHeld(t) },
                ) {
                    KakoShareIcon(t, edit, 28.dp)
                }
            }
            item(key = "add") {
                Pill(stringResource(R.string.kako_share_add), opens = true, onClick = { if (held == null) onAdd() }) {
                    Icon(Icons.Rounded.AddCircleOutline, null, tint = fileRole(KakoSlot.MENU_ICON_SHARE), modifier = Modifier.size(28.dp))
                }
            }
        }
        Floating(grid, columns, gap, shown.size, onDismiss)
    }
}

/** What floats over the list: the ground it fades into, the scroll bar, the count, Cancel. */
@Composable
private fun BoxScope.Floating(grid: LazyGridState, columns: Int, gap: Float, count: Int, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    val ground = fileRole(KakoSlot.DIALOG_BACKGROUND)
    Box(
        Modifier.matchParentSize().drawBehind {
            val (above, below) = grid.beyond(columns, gap)
            val top = 48.dp.toPx()
            val bottom = 80.dp.toPx()
            if (above > 0) {
                drawRect(Brush.verticalGradient(listOf(ground.copy(alpha = min(1f, above / top)), ground.copy(alpha = 0f)), 0f, top), size = Size(size.width, top))
            }
            if (below > 0) {
                val from = size.height - bottom
                drawRect(
                    Brush.verticalGradient(listOf(ground.copy(alpha = 0f), ground.copy(alpha = min(1f, below / bottom))), from, size.height),
                    topLeft = Offset(0f, from),
                    size = Size(size.width, bottom),
                )
            }
        },
    )
    BoxWithConstraints(Modifier.matchParentSize().padding(bottom = 4.dp)) {
        ScrollGrip(grid, columns, gap, with(density) { maxHeight.toPx() })
    }

    var cancel by remember { mutableStateOf(IntSize.Zero) }
    val scrolls by remember(columns, gap) { derivedStateOf { grid.beyond(columns, gap).let { it.first + it.second > 0 } } }
    val last by remember { derivedStateOf { (grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) + 1 } }
    if (scrolls && cancel != IntSize.Zero) {
        val halo = fileRole(KakoSlot.COUNT_GROUND)
        Text(
            // "Add…" is not counted.
            "${min(last, count)}/$count",
            color = fileRole(KakoSlot.COUNT_TEXT),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomEnd)
                .offset { IntOffset(-(25.dp.roundToPx() + cancel.width), -(5.dp.roundToPx() + cancel.height)) }
                // Its middle level with the top edge of Cancel.
                .graphicsLayer { translationY = size.height / 2 }
                .drawBehind {
                    // Whole beneath the digits and gone 14 dp further out, laid down in layers from the outside in.
                    val core = 3.dp.toPx()
                    val spread = 11.dp.toPx()
                    val half = 10.dp.toPx()
                    var covered = 0f
                    for (i in 1..HALO_STEPS) {
                        val t = i / HALO_STEPS.toFloat()
                        val cover = t * t * (3 - 2 * t) * HALO_COVER
                        val out = core + spread * (1 - t)
                        drawRoundRect(
                            halo.copy(alpha = halo.alpha * (cover - covered) / (1 - covered)),
                            topLeft = Offset(-out, size.height / 2 - half - out),
                            size = Size(size.width + 2 * out, 2 * (half + out)),
                            cornerRadius = CornerRadius(half + out),
                        )
                        covered = cover
                    }
                },
        )
    }
    Box(Modifier.align(Alignment.BottomEnd).padding(end = 13.dp, bottom = 5.dp).onSizeChanged { cancel = it }) {
        FilePill(stringResource(android.R.string.cancel), onClick = onDismiss)
    }
}

/** The scroll bar in the gap between the pills and the frame: a grip on a thin line. Only the grip takes touches. */
@Composable
private fun BoxScope.ScrollGrip(grid: LazyGridState, columns: Int, gap: Float, tall: Float) {
    val scrolls by remember(columns, gap) { derivedStateOf { grid.beyond(columns, gap).let { it.first + it.second > 0 } } }
    if (!scrolls) return
    val density = LocalDensity.current
    val grip = min(with(density) { 72.dp.toPx() }, tall / 3)
    val more = with(density) { 10.dp.toPx() }
    val room = max(1f, tall - grip)
    val line = fileRole(KakoSlot.SCROLL_LINE)
    val ink = fileRole(KakoSlot.SCROLL_GRIP)
    val rim = fileRole(KakoSlot.COUNT_GROUND)
    fun part(): Float = grid.beyond(columns, gap).let { (above, below) -> if (above + below > 0) above / (above + below) else 0f }
    Box(
        Modifier.matchParentSize().drawBehind {
            val right = size.width - 3.dp.toPx()
            val wide = 6.dp.toPx()
            val edge = 1.dp.toPx()
            val thin = 1.25.dp.toPx()
            val top = part() * room
            drawRect(line, Offset(right - wide / 2 - thin / 2, 0f), Size(thin, size.height))
            // A rim in the ground's colour keeps it apart from what lies beneath.
            drawRoundRect(rim, Offset(right - wide - edge, top - edge), Size(wide + 2 * edge, grip + 2 * edge), CornerRadius(wide / 2 + edge))
            drawRoundRect(ink, Offset(right - wide, top), Size(wide, grip), CornerRadius(wide / 2))
        },
    )
    Box(
        Modifier.align(Alignment.TopEnd)
            .offset { IntOffset(0, (part() * room - more).roundToInt()) }
            .width(20.dp)
            .height(with(density) { (grip + 2 * more).toDp() })
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { by ->
                    val (above, below) = grid.beyond(columns, gap)
                    grid.dispatchRawDelta(by * (above + below) / room)
                },
            ),
    )
}

@Composable
@Suppress("LongParameterList")
private fun Pill(
    label: String,
    modifier: Modifier = Modifier,
    thick: Boolean = false,
    opens: Boolean = false,
    frame: Color = fileRole(KakoSlot.MENU_ROW_FRAME),
    ink: Color = fileRole(KakoSlot.MENU_LABEL),
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val shape = filePillShape()
    Row(
        modifier.fillMaxWidth()
            .clip(shape)
            .background(fileRole(KakoSlot.DIALOG_BACKGROUND))
            .filePillFrame(thick, frame, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(10.dp))
        Text(label, color = ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (opens) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink, modifier = Modifier.size(22.dp))
    }
}

// ---------------------------------------------------------------------- the menus

@Composable
private fun Menu(title: String, onClose: () -> Unit, head: (@Composable () -> Unit)? = null, rows: @Composable () -> Unit) {
    FileSubDialog(
        onDismiss = onClose,
        title = title,
        icon = Icons.Rounded.Share,
        iconTint = fileRole(KakoSlot.MENU_ICON_SHARE),
        head = head,
        buttons = { FilePill(stringResource(android.R.string.cancel), onClick = onClose) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { rows() }
    }
}

@Composable
@Suppress("LongParameterList")
private fun HeldMenu(target: KakoShareTarget, edit: KakoShareEdit?, shown: MutableList<KakoShareTarget>, onEdit: () -> Unit, onClose: () -> Unit, onAgain: () -> Unit) {
    val context = LocalContext.current
    val at = shown.indexOfFirst { it.key == target.key }
    fun move(to: Int) {
        if (at >= 0) shown.add(to, shown.removeAt(at))
        KakoShareLinks.keepOrder(context, shown.map { it.key })
        onClose()
    }
    Menu(target.shownName(edit), onClose, head = { KakoShareIcon(target, edit, 28.dp) }) {
        val view = fileRole(KakoSlot.MENU_ICON_VIEW)
        MenuRow(Icons.Rounded.Edit, fileRole(KakoSlot.MENU_ICON_MESSAGE), stringResource(R.string.kako_share_edit), opens = true, onClick = onEdit)
        if (at > 0) MenuRow(Icons.Rounded.VerticalAlignTop, view, stringResource(R.string.kako_share_to_top)) { move(0) }
        if (at in 0 until shown.lastIndex) MenuRow(Icons.Rounded.VerticalAlignBottom, view, stringResource(R.string.kako_share_to_bottom)) { move(shown.lastIndex) }
        if (KakoShareLinks.order(context).isNotEmpty()) {
            MenuRow(Icons.Rounded.SwapVert, fileRole(KakoSlot.MENU_ICON_CONNECT), stringResource(R.string.kako_share_reset_order)) {
                KakoShareLinks.setOrder(context, emptyList())
                onAgain()
            }
        }
        if (target.link != null) {
            MenuRow(Icons.Rounded.Delete, fileRole(KakoSlot.MENU_DELETE), stringResource(R.string.kako_share_remove)) {
                KakoShareLinks.remove(context, target.link)
                onAgain()
            }
        } else {
            MenuRow(Icons.Rounded.Close, fileRole(KakoSlot.MENU_ICON_BLOCK), stringResource(R.string.kako_share_hide)) {
                KakoShareLinks.setHidden(context, target.key, true)
                onAgain()
            }
        }
    }
}

/** The apps that offer places of their own, and the way back for what was hidden. */
@Composable
private fun AddMenu(onHidden: () -> Unit, onClose: () -> Unit, onPick: (String) -> Unit) {
    val context = LocalContext.current
    val offering = remember { KakoShareLinks.offering(context) }
    val hidden = remember { KakoShareLinks.hidden(context).size }
    Menu(stringResource(R.string.kako_share_add_title), onClose) {
        offering.forEach { (app, name) ->
            MenuRow(Icons.Rounded.AddCircleOutline, fileRole(KakoSlot.MENU_ICON_SHARE), stringResource(R.string.kako_share_target_in, name), opens = true) { onPick(app) }
        }
        if (hidden > 0) MenuRow(Icons.Rounded.Visibility, fileRole(KakoSlot.MENU_ICON_VIEW), stringResource(R.string.kako_share_hidden, hidden), opens = true, onClick = onHidden)
        if (offering.isEmpty() && hidden == 0) Text(stringResource(R.string.kako_share_nothing_to_add), color = fileRole(KakoSlot.DIALOG_TEXT), fontSize = 16.sp)
    }
}

@Composable
private fun HiddenMenu(own: List<KakoShareOwn>, onClose: () -> Unit, onShow: (String) -> Unit) {
    val context = LocalContext.current
    val rows = remember {
        val edits = KakoShareLinks.edits(context)
        KakoShareLinks.hidden(context).map { key ->
            key to (
                edits[key]?.name ?: own.firstOrNull { it.key == key }?.label
                    // No longer installed: its address stands for the name.
                    ?: runCatching { context.packageManager.getActivityInfo(ComponentName.unflattenFromString(key)!!, 0).loadLabel(context.packageManager).toString() }.getOrDefault(key)
                )
        }
    }
    Menu(stringResource(R.string.kako_share_hidden_title), onClose) {
        rows.forEach { (key, label) -> MenuRow(Icons.Rounded.Visibility, fileRole(KakoSlot.MENU_ICON_VIEW), label) { onShow(key) } }
    }
}
