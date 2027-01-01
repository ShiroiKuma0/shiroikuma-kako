/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.app.AlertDialog
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.annotation.DrawableRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.zIndex
import androidx.core.content.edit
import androidx.navigation.findNavController
import kotlin.math.abs
import kotlinx.coroutines.delay
import org.mozilla.fenix.NavGraphDirections
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.asActivity
import org.mozilla.fenix.theme.FirefoxTheme
import mozilla.components.ui.icons.R as iconsR

/**
 * 白い熊 火狐 UI: the one look of every list that is narrowed — the search field with its count,
 * the share bar where the items fall into exclusive states, the filter row with what is on, and
 * the fold-under that holds every filter. A screen hands over what it has; a part without a
 * meaning on that screen is simply not handed over, and is not drawn.
 *
 * Nothing here filters: a screen keeps its own state and is told what was chosen.
 */

/**
 * One filter chip.
 *
 * @property id Stable name, stored in the order and pin lists.
 * @property colour The role its frame, icon and label are drawn in: what the filter means.
 * @property icon Its icon; 0 where the label alone says it (a tag).
 * @property count How many items it holds, where the screen can count them cheaply.
 * @property help What it does, where the group's own [KakoFilterGroup.help] does not say it.
 */
@Immutable
data class KakoFilterChip(
    val id: String,
    val label: String,
    @param:DrawableRes val icon: Int,
    val colour: KakoSlot,
    val count: Int? = null,
    val help: String? = null,
)

/**
 * One line of the fold-under: a group of chips of which exactly one is chosen, or any number where
 * [several] is handed over; [onChoose] then turns a chip on or off.
 *
 * @property default The chip that means "nothing is on" in this group ("All", the default order).
 * @property isState The group's chips are exclusive states of the items; with counts it also
 *  feeds the share bar. Its default chip stays first.
 * @property help What a chip of this group does, said when one is held and let go.
 */
@Immutable
data class KakoFilterGroup(
    val id: String,
    val label: String,
    @param:DrawableRes val icon: Int,
    val colour: KakoSlot,
    val chips: List<KakoFilterChip>,
    val chosen: String,
    val default: String,
    val isState: Boolean = false,
    val help: String,
    val several: Set<String>? = null,
    val onChoose: (String) -> Unit,
) {
    internal fun isOn(id: String): Boolean = several?.contains(id) ?: (id == chosen)

    /** The chips that narrow the list: never the default one. */
    internal val on: List<KakoFilterChip>
        get() = chips.filter { isOn(it.id) && (several != null || it.id != default) }

    internal fun turnOff(id: String) = onChoose(if (several != null) id else default)

    internal fun clear() {
        if (several != null) on.forEach { onChoose(it.id) } else onChoose(default)
    }
}

/** What the filter look remembers: per screen whether the fold-under is open and how large, the order and the pins. */
object KakoFilterStore {
    private const val PREFIX = "kako_filters_"

    private fun key(screen: String, what: String) = "$PREFIX${screen}_$what"

    internal fun flag(context: Context, screen: String, what: String): Boolean =
        KakoTheme.prefs(context).getBoolean(key(screen, what), false)

    internal fun setFlag(context: Context, screen: String, what: String, value: Boolean) {
        KakoTheme.prefs(context).edit { putBoolean(key(screen, what), value) }
    }

    internal fun list(context: Context, screen: String, what: String): List<String>? =
        KakoTheme.prefs(context).getString(key(screen, what), null)?.split('\n')?.filter { it.isNotEmpty() }

    internal fun setList(context: Context, screen: String, what: String, value: List<String>) {
        KakoTheme.prefs(context).edit { putString(key(screen, what), value.joinToString("\n")) }
    }

    internal fun text(context: Context, screen: String, what: String): String? =
        KakoTheme.prefs(context).getString(key(screen, what), null)

    internal fun setText(context: Context, screen: String, what: String, value: String) {
        KakoTheme.prefs(context).edit { putString(key(screen, what), value) }
    }

    /** The order of the chips and the pins of every screen back to their defaults. */
    fun resetOrder(context: Context) {
        val prefs = KakoTheme.prefs(context)
        prefs.edit {
            prefs.all.keys
                .filter { it.startsWith(PREFIX) && (it.endsWith("_pins") || "_order_" in it) }
                .forEach { remove(it) }
        }
        revision.intValue++
    }

    internal val revision = mutableIntStateOf(0)
}

/** The filter head's own state for one screen; see [rememberKakoFilterState]. */
@Stable
class KakoFilterState internal constructor(
    private val context: Context,
    val screen: String,
    private val defaultPins: List<String>,
) {
    /** Whether the fold-under is open. Stays so until it is folded, also after the app was closed. */
    var open by mutableStateOf(KakoFilterStore.flag(context, screen, "open"))
        private set

    /** Whether every group wraps so that every chip is in view. */
    var wide by mutableStateOf(KakoFilterStore.flag(context, screen, "wide"))
        private set

    /** The pinned filters, as "group/chip", in the order they stand in the row. */
    var pins by mutableStateOf(KakoFilterStore.list(context, screen, "pins") ?: defaultPins)
        private set

    private val orders = mutableStateMapOf<String, List<String>>()

    fun toggleOpen() {
        open = !open
        KakoFilterStore.setFlag(context, screen, "open", open)
    }

    fun toggleWide() {
        wide = !wide
        KakoFilterStore.setFlag(context, screen, "wide", wide)
    }

    internal fun reload() {
        pins = KakoFilterStore.list(context, screen, "pins") ?: defaultPins
        orders.clear()
    }

    /** The chips of [group] in the stored order; the default chip of a state group stays first. */
    fun ordered(group: KakoFilterGroup): List<KakoFilterChip> {
        val stored =
            orders.getOrPut(group.id) { KakoFilterStore.list(context, screen, "order_${group.id}") ?: emptyList() }
        if (stored.isEmpty()) return group.chips
        val sorted =
            group.chips.sortedBy { chip -> stored.indexOf(chip.id).let { if (it < 0) Int.MAX_VALUE else it } }
        if (!group.isState) return sorted
        return sorted.sortedBy { if (it.id == group.default) 0 else 1 }
    }

    internal fun move(group: KakoFilterGroup, from: Int, to: Int) {
        val ids = ordered(group).map { it.id }.toMutableList()
        if (from !in ids.indices || to !in ids.indices) return
        ids.add(to, ids.removeAt(from))
        orders[group.id] = ids
        KakoFilterStore.setList(context, screen, "order_${group.id}", ids)
    }

    internal fun movePin(from: Int, to: Int) {
        val now = pins.toMutableList()
        if (from !in now.indices || to !in now.indices) return
        now.add(to, now.removeAt(from))
        storePins(now)
    }

    internal fun pin(id: String) {
        if (id !in pins) storePins(pins + id)
    }

    internal fun unpin(id: String) {
        if (id in pins) storePins(pins - id)
    }

    private fun storePins(value: List<String>) {
        pins = value
        KakoFilterStore.setList(context, screen, "pins", value)
    }
}

/**
 * @param screen The stable name the screen's fold state, order and pins are stored under.
 * @param defaultPins The filters that stand in the row while nothing is on, as "group/chip".
 */
@Composable
fun rememberKakoFilterState(screen: String, defaultPins: List<String>): KakoFilterState {
    val context = LocalContext.current.applicationContext
    val state = remember(screen) { KakoFilterState(context, screen, defaultPins) }
    val revision = KakoFilterStore.revision.intValue
    LaunchedEffect(revision) { if (revision > 0) state.reload() }
    return state
}

private val THIN = 1.25.dp
private val FIELD_HEIGHT = 48.dp
private val ROW_HEIGHT = 44.dp
private val CHIP_HEIGHT = 32.dp
private val CHIP_GAP = 8.dp
private val GROUP_LABEL_WIDTH = 92.dp
private val PANEL_RADIUS = 14.dp
private const val MIN_SHARE = 0.06f
private const val BUBBLE_MS = 1600L
private val CARRY_OUT = 40.dp

@Composable
private fun role(slot: KakoSlot): Color {
    // Read so that a colour changed on the UI page repaints at once.
    KakoTheme.revision.intValue
    return Color(KakoTheme.color(LocalContext.current, slot))
}

@Composable
private fun dimen(dimen: KakoDimen): Dp {
    KakoTheme.revision.intValue
    return KakoTheme.dimenDp(LocalContext.current, dimen).dp
}

/** The soft glow of a filter that is on: the one place of the look where a glow is allowed. */
private fun Modifier.kakoGlow(colour: Color, radius: Dp, corner: Dp): Modifier =
    if (radius <= 0.dp) {
        this
    } else {
        drawBehind {
            val paint =
                Paint().apply {
                    isAntiAlias = true
                    style = Paint.Style.STROKE
                    strokeWidth = radius.toPx()
                    color = colour.copy(alpha = GLOW_ALPHA).toArgb()
                    maskFilter = BlurMaskFilter(radius.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
            val r = corner.toPx().coerceAtMost(size.height / 2)
            drawIntoCanvas { it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, paint) }
        }
    }

private const val GLOW_ALPHA = 0.75f

/**
 * The head of a narrowed list: search field, share bar, filter row. It stays at the top; the
 * fold-under it opens is [KakoFilterFoldUnder], which the screen puts at the top of its list.
 *
 * @param found How many items the list shows.
 * @param total How many there are in all, or null where that is not known cheaply.
 * @param groups The screen's groups, the state group first and "Sort by" last.
 */
@Composable
fun KakoFilterHead(
    state: KakoFilterState,
    query: String,
    onQuery: (String) -> Unit,
    hint: String,
    found: Int,
    total: Int?,
    groups: List<KakoFilterGroup>,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        SearchField(
            query = query,
            onQuery = onQuery,
            hint = hint,
            found = found,
            total = total,
            anyOn = groups.any { it.on.isNotEmpty() },
            onClearFilters = { groups.forEach { it.clear() } },
        )
        StateShares(groups)
        if (groups.isNotEmpty()) FilterRow(state = state, groups = groups)
    }
}

/**
 * The filter row by itself, with the count in it, for a screen that has its own search field: the
 * search of the file dialog. [shares] draws the share bar above it.
 */
@Composable
internal fun KakoFilterLine(state: KakoFilterState, groups: List<KakoFilterGroup>, found: Int, total: Int, shares: Boolean) {
    if (shares) StateShares(groups)
    FilterRow(state = state, groups = groups) {
        Text(
            text = found.toString(),
            style = FirefoxTheme.typography.body1,
            fontWeight = FontWeight.Bold,
            color = role(KakoSlot.FILTER_COUNT),
        )
        Text(text = " / $total", style = FirefoxTheme.typography.body2, color = role(KakoSlot.FILTER_TOTAL))
    }
}

/** The search field by itself, for a list of apps in a dialog: beside it stands [KakoFilterFamily]. */
@Composable
internal fun KakoFilterSearch(query: String, onQuery: (String) -> Unit, hint: String, found: Int, total: Int) =
    SearchField(query = query, onQuery = onQuery, hint = hint, found = found, total = total, anyOn = false, onClearFilters = {})

/** 族: the sister apps only. The round button at the left of a list of apps; its sign is the same in every language. */
@Composable
internal fun KakoFilterFamily(on: Boolean, onClick: () -> Unit) {
    val colour = role(KakoSlot.FILTER_BASE)
    val says = stringResource(R.string.kako_filter_family)
    Box(
        modifier =
            Modifier.size(40.dp)
                .then(if (on) Modifier.kakoGlow(colour, dimen(KakoDimen.FILTER_GLOW), 20.dp) else Modifier)
                .clip(CircleShape)
                .border(if (on) dimen(KakoDimen.FILTER_ON_FRAME_WIDTH) else THIN, colour, CircleShape)
                .toggleable(value = on, role = Role.Switch, onValueChange = { onClick() })
                .semantics { contentDescription = says },
        contentAlignment = Alignment.Center,
    ) {
        Text("族", color = colour, fontSize = 18.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun StateShares(groups: List<KakoFilterGroup>) {
    groups.firstOrNull { g -> g.isState && g.chips.any { it.id != g.default && (it.count ?: 0) > 0 } }?.let {
        ShareBar(group = it)
    }
}

@Composable
@Suppress("LongParameterList")
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    hint: String,
    found: Int,
    total: Int?,
    anyOn: Boolean,
    onClearFilters: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val ink = role(KakoSlot.FILTER_FIELD_TEXT)
    val typography = FirefoxTheme.typography
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .height(FIELD_HEIGHT)
                .border(THIN, role(KakoSlot.FILTER_FIELD_FRAME), CircleShape)
                .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconsR.drawable.mozac_ic_search_24),
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f),
            singleLine = true,
            textStyle = typography.body1.copy(color = ink),
            cursorBrush = SolidColor(role(KakoSlot.TEXT_CURSOR)),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = hint,
                            style = typography.body1,
                            color = role(KakoSlot.FILTER_FIELD_HINT),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            Icon(
                painter = painterResource(iconsR.drawable.mozac_ic_cross_20),
                contentDescription = stringResource(R.string.kako_filter_clear_text_desc),
                tint = ink,
                modifier = Modifier.clip(CircleShape).clickable { onQuery("") }.padding(6.dp).size(18.dp),
            )
        }
        if (anyOn) {
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(iconsR.drawable.mozac_ic_cross_20),
                contentDescription = stringResource(R.string.kako_filter_clear_all_desc),
                tint = role(KakoSlot.FILTER_COUNT),
                modifier =
                    Modifier.clip(CircleShape)
                        .clickable(onClick = onClearFilters)
                        .border(THIN, role(KakoSlot.FILTER_COUNT), CircleShape)
                        .padding(4.dp)
                        .size(14.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = found.toString(),
            style = typography.body1,
            fontWeight = FontWeight.Bold,
            color = role(KakoSlot.FILTER_COUNT),
        )
        if (total != null) {
            Text(text = " / $total", style = typography.body2, color = role(KakoSlot.FILTER_TOTAL))
        }
    }
}

/** A thin bar of rounded segments, one per state and as wide as its share; a tap chooses the state. */
@Composable
private fun ShareBar(group: KakoFilterGroup) {
    val states = group.chips.filter { it.id != group.default && (it.count ?: 0) > 0 }
    val sum = states.sumOf { it.count ?: 0 }.coerceAtLeast(1)
    val height = dimen(KakoDimen.FILTER_BAR_HEIGHT)
    val glow = dimen(KakoDimen.FILTER_GLOW)
    var held by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(held) {
        if (held != null) {
            delay(BUBBLE_MS)
            held = null
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        states.forEach { chip ->
            val colour = role(chip.colour)
            val chosen = group.chosen == chip.id
            val dimmed = group.chosen != group.default && !chosen
            val share = ((chip.count ?: 0).toFloat() / sum).coerceAtLeast(MIN_SHARE)
            Box(
                modifier =
                    Modifier.weight(share).height(22.dp).pointerInput(chip.id, chosen) {
                        detectTapGestures(
                            onTap = { group.onChoose(if (chosen) group.default else chip.id) },
                            onLongPress = { held = chip.id },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val thick = if (chosen) height * 2 else height
                Box(
                    Modifier.fillMaxWidth()
                        .height(thick)
                        .then(if (chosen) Modifier.kakoGlow(colour, glow, thick) else Modifier)
                        .background(
                            if (dimmed) colour.copy(alpha = KakoTheme.DISABLED_ALPHA) else colour,
                            CircleShape,
                        ),
                )
                if (held == chip.id) {
                    Popup(alignment = Alignment.TopCenter, offset = IntOffset(0, BUBBLE_OFFSET_PX)) {
                        ChipBody(chip = chip, on = true, showCount = true, close = false)
                    }
                }
            }
        }
    }
}

private const val BUBBLE_OFFSET_PX = 64

/** One line: what is on as tokens, else the pinned filters as thin chips; the fold button at the right. */
@Composable
private fun FilterRow(state: KakoFilterState, groups: List<KakoFilterGroup>, count: (@Composable () -> Unit)? = null) {
    val on = groups.flatMap { group -> group.on.map { group to it } }
    Row(
        modifier = Modifier.fillMaxWidth().height(ROW_HEIGHT),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).height(ROW_HEIGHT).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                on.isNotEmpty() ->
                    on.forEach { (group, chip) ->
                        ChipBody(
                            chip = chip,
                            on = true,
                            showCount = false,
                            close = true,
                            touch = Modifier.clip(CircleShape).clickable { group.turnOff(chip.id) },
                        )
                    }
                else -> PinnedChips(state = state, groups = groups)
            }
        }
        Spacer(Modifier.width(CHIP_GAP))
        count?.let {
            it()
            Spacer(Modifier.width(CHIP_GAP))
        }
        FoldButton(open = state.open, count = on.size, onClick = state::toggleOpen)
    }
}

@Composable
private fun PinnedChips(state: KakoFilterState, groups: List<KakoFilterGroup>) {
    val pinned =
        state.pins.mapNotNull { pin ->
            val group = groups.firstOrNull { pin.startsWith("${it.id}/") } ?: return@mapNotNull null
            val chip = group.chips.firstOrNull { "${group.id}/${it.id}" == pin } ?: return@mapNotNull null
            if (chip.id == group.default) null else Triple(pin, group, chip)
        }
    if (pinned.isEmpty()) {
        Text(
            text = stringResource(R.string.kako_filter_none),
            style = FirefoxTheme.typography.caption,
            color = role(KakoSlot.FILTER_HELP),
        )
        return
    }
    val context = LocalContext.current
    DraggableChips(
        ids = pinned.map { it.first },
        fixed = emptySet(),
        reorder = true,
        onMove = { from, to ->
            // Positions among the pins that are shown; the stored list may hold more.
            val a = state.pins.indexOf(pinned[from].first)
            val b = state.pins.indexOf(pinned[to].first)
            state.movePin(a, b)
        },
        onCarried = { id, up -> if (!up) state.unpin(id) },
        onHeld = { id -> pinned.firstOrNull { it.first == id }?.let { explain(context, it.second, it.third) } },
    ) { id, place, drag ->
        val (_, group, chip) = pinned.first { it.first == id }
        ChipBody(
            chip = chip,
            on = false,
            showCount = false,
            close = false,
            place = place,
            touch = Modifier.clip(CircleShape).clickable { group.onChoose(chip.id) }.then(drag),
        )
    }
}

@Composable
private fun FoldButton(open: Boolean, count: Int, onClick: () -> Unit) {
    val accent = role(KakoSlot.FILTER_BASE)
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier.size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClick)
                    .border(if (open) dimen(KakoDimen.FILTER_ON_FRAME_WIDTH) else THIN, accent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter =
                    painterResource(
                        if (open) iconsR.drawable.mozac_ic_chevron_up_20 else iconsR.drawable.mozac_ic_chevron_down_20,
                    ),
                contentDescription = stringResource(R.string.kako_filter_fold_desc),
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
        if (count > 0) {
            Box(
                modifier =
                    Modifier.align(Alignment.TopEnd).size(16.dp).background(role(KakoSlot.FILTER_BADGE), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    fontSize = 10.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = role(KakoSlot.FILTER_BADGE_TEXT),
                )
            }
        }
    }
}

/** The drawing of a chip: a pill that is never filled; on = thick frame, bold text and a glow. */
@Composable
@Suppress("LongParameterList")
private fun ChipBody(
    chip: KakoFilterChip,
    on: Boolean,
    showCount: Boolean,
    close: Boolean,
    place: Modifier = Modifier,
    touch: Modifier = Modifier,
) {
    val colour = role(chip.colour)
    val frame = if (on) dimen(KakoDimen.FILTER_ON_FRAME_WIDTH) else THIN
    Row(
        modifier =
            // The glow lies outside the clip of the touch area, and moves with the chip.
            place.then(if (on) Modifier.kakoGlow(colour, dimen(KakoDimen.FILTER_GLOW), CHIP_HEIGHT) else Modifier)
                .then(touch)
                .height(CHIP_HEIGHT)
                .background(role(KakoSlot.FILTER_PANEL_GROUND), CircleShape)
                .border(frame, colour, CircleShape)
                .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (chip.icon != 0) {
            Icon(painter = painterResource(chip.icon), contentDescription = null, tint = colour, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = chip.label,
            style = FirefoxTheme.typography.body2,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
            color = colour,
            maxLines = 1,
        )
        if (showCount && chip.count != null) {
            Spacer(Modifier.width(8.dp))
            Box(Modifier.width(1.dp).height(14.dp).background(colour.copy(alpha = COUNT_RULE_ALPHA)))
            Spacer(Modifier.width(8.dp))
            Text(
                text = chip.count.toString(),
                style = FirefoxTheme.typography.body2,
                fontWeight = FontWeight.Bold,
                color = colour,
                maxLines = 1,
            )
        }
        if (close) {
            Spacer(Modifier.width(6.dp))
            Icon(
                painter = painterResource(iconsR.drawable.mozac_ic_cross_20),
                contentDescription = null,
                tint = colour,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

private const val COUNT_RULE_ALPHA = 0.6f

/**
 * Chips that are held and carried. A chip moves among its neighbours when [reorder] is set; let
 * go a good way above or below its line it is reported as carried out; held and let go without
 * moving it is reported as held. [content] gets the modifier that places the chip and the one
 * that listens, which must come after the chip's own click so that a held press is not a tap.
 */
@Composable
@Suppress("LongParameterList")
private fun DraggableChips(
    ids: List<String>,
    fixed: Set<String>,
    reorder: Boolean,
    onMove: (from: Int, to: Int) -> Unit,
    onCarried: (id: String, up: Boolean) -> Unit,
    onHeld: (id: String) -> Unit,
    content: @Composable (id: String, place: Modifier, drag: Modifier) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val slop = LocalViewConfiguration.current.touchSlop
    val widths = remember { mutableStateMapOf<String, Int>() }
    var dragging by remember { mutableStateOf<String?>(null) }
    var dx by remember { mutableFloatStateOf(0f) }
    var dy by remember { mutableFloatStateOf(0f) }
    var travelled by remember { mutableFloatStateOf(0f) }
    val now by rememberUpdatedState(ids)
    val move by rememberUpdatedState(onMove)
    val carried by rememberUpdatedState(onCarried)
    val heldNow by rememberUpdatedState(onHeld)
    ids.forEach { id ->
        key(id) {
            val place =
                Modifier.onSizeChanged { widths[id] = it.width }
                    .zIndex(if (dragging == id) 1f else 0f)
                    .graphicsLayer {
                        if (dragging == id) {
                            translationX = dx
                            translationY = dy
                        }
                    }
            val drag =
                if (id in fixed) {
                    Modifier
                } else {
                    Modifier.pointerInput(id, reorder) {
                        val gap = CHIP_GAP.toPx()
                        val out = CARRY_OUT.toPx()
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragging = id
                                dx = 0f
                                dy = 0f
                                travelled = 0f
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dx += amount.x
                                dy += amount.y
                                travelled += abs(amount.x) + abs(amount.y)
                                if (reorder) {
                                    val index = now.indexOf(id)
                                    val next = now.getOrNull(index + 1)
                                    val previous = now.getOrNull(index - 1)
                                    val stepNext = (widths[next] ?: 0) + gap
                                    val stepPrevious = (widths[previous] ?: 0) + gap
                                    if (next != null && next !in fixed && dx > stepNext / 2) {
                                        move(index, index + 1)
                                        dx -= stepNext
                                    } else if (previous != null && previous !in fixed && dx < -stepPrevious / 2) {
                                        move(index, index - 1)
                                        dx += stepPrevious
                                    }
                                }
                            },
                            onDragEnd = {
                                when {
                                    travelled <= slop -> heldNow(id)
                                    dy < -out -> carried(id, true)
                                    dy > out -> carried(id, false)
                                }
                                dragging = null
                            },
                            onDragCancel = { dragging = null },
                        )
                    }
                }
            content(id, place, drag)
        }
    }
}

/**
 * What the fold button opens, in place: a framed panel with one line per group. The screen puts
 * it at the top of its list, so that the list stays in use beneath it and the panel scrolls away
 * with it. Draws nothing while folded.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KakoFilterFoldUnder(
    state: KakoFilterState,
    groups: List<KakoFilterGroup>,
    modifier: Modifier = Modifier,
    side: Dp = 16.dp,
) {
    if (!state.open || groups.isEmpty()) return
    val shape = RoundedCornerShape(PANEL_RADIUS)
    val scrolls = groups.associate { it.id to rememberScrollState() }
    val overflows = scrolls.values.any { it.maxValue > 0 }
    Column(
        modifier =
            modifier.fillMaxWidth()
                .padding(horizontal = side, vertical = 4.dp)
                .background(role(KakoSlot.FILTER_PANEL_GROUND), shape)
                .border(THIN, role(KakoSlot.FILTER_PANEL_FRAME), shape)
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
    ) {
        groups.forEach { group -> GroupLine(state = state, group = group, scroll = scrolls.getValue(group.id)) }
        Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(1.dp).background(role(KakoSlot.FILTER_PANEL_FRAME).copy(alpha = RULE_ALPHA)))
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (overflows || state.wide) {
                FootPill(
                    icon = if (state.wide) iconsR.drawable.mozac_ic_chevron_up_20 else iconsR.drawable.mozac_ic_chevron_down_20,
                    label = stringResource(if (state.wide) R.string.kako_filter_less else R.string.kako_filter_all_size),
                    onClick = state::toggleWide,
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = stringResource(R.string.kako_filter_help),
                style = FirefoxTheme.typography.caption,
                color = role(KakoSlot.FILTER_HELP),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            FootPill(
                icon = iconsR.drawable.mozac_ic_cross_20,
                label = stringResource(R.string.kako_filter_clear),
                onClick = { groups.forEach { it.clear() } },
            )
        }
    }
}

private const val RULE_ALPHA = 0.45f

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupLine(state: KakoFilterState, group: KakoFilterGroup, scroll: ScrollState) {
    val context = LocalContext.current
    val colour = role(group.colour)
    val chips = state.ordered(group)
    val positions = remember { mutableStateMapOf<String, Float>() }
    // On opening, the line shows its chosen chip.
    LaunchedEffect(positions[group.chosen] != null) {
        positions[group.chosen]?.let { scroll.scrollTo((it - CHIP_GAP.value).toInt().coerceAtLeast(0)) }
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(modifier = Modifier.width(GROUP_LABEL_WIDTH), verticalAlignment = Alignment.CenterVertically) {
            Icon(painter = painterResource(group.icon), contentDescription = null, tint = colour, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = group.label,
                style = FirefoxTheme.typography.body2,
                fontWeight = FontWeight.Bold,
                color = colour,
                maxLines = 2,
            )
        }
        val line: @Composable () -> Unit = {
            DraggableChips(
                ids = chips.map { it.id },
                fixed = if (group.isState) setOf(group.default) else emptySet(),
                reorder = !state.wide,
                onMove = { from, to -> state.move(group, from, to) },
                onCarried = { id, up -> if (up && id != group.default) state.pin("${group.id}/$id") },
                onHeld = { id -> chips.firstOrNull { it.id == id }?.let { explain(context, group, it) } },
            ) { id, place, drag ->
                val chip = chips.first { it.id == id }
                ChipBody(
                    chip = chip,
                    on = group.isOn(id),
                    showCount = true,
                    close = false,
                    place = place.onPlaced { positions[id] = it.positionInParent().x },
                    touch = Modifier.clip(CircleShape).clickable { group.onChoose(id) }.then(drag),
                )
            }
        }
        if (state.wide) {
            FlowRow(
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
                verticalArrangement = Arrangement.spacedBy(CHIP_GAP),
            ) {
                line()
            }
        } else {
            Row(
                modifier = Modifier.weight(1f).height(ROW_HEIGHT).horizontalScroll(scroll),
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                line()
            }
        }
    }
}

@Composable
private fun FootPill(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    val accent = role(KakoSlot.FILTER_BASE)
    Row(
        modifier =
            Modifier.clip(CircleShape)
                .clickable(onClick = onClick)
                .border(THIN, accent, CircleShape)
                .height(28.dp)
                .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = label, style = FirefoxTheme.typography.caption, color = accent, maxLines = 1)
    }
}

/** A chip held and let go says what it does, with a way to the UI page. */
private fun explain(context: Context, group: KakoFilterGroup, chip: KakoFilterChip) {
    val activity = context.asActivity() ?: return
    AlertDialog.Builder(activity)
        .setTitle("${group.label}: ${chip.label}")
        .setMessage((chip.help ?: group.help) + "\n\n" + activity.getString(R.string.kako_filter_held_drag))
        .setPositiveButton(android.R.string.ok, null)
        .apply {
            // The file dialog stands over the app: there is no page to go to from it.
            if (activity is KakoFileDialogActivity) return@apply
            setNeutralButton(R.string.kako_ui_title) { _, _ ->
                runCatching {
                    activity.findNavController(R.id.container).navigate(NavGraphDirections.actionGlobalKakoUiSettingsFragment())
                }
            }
        }
        .create()
        .applyKakoBorder()
        .show()
}
