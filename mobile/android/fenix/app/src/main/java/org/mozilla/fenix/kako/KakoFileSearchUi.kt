/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import org.mozilla.fenix.R
import java.io.File
import mozilla.components.ui.icons.R as iconsR

// The search of the file dialog as it is seen (白い熊, 2026-12-31; the theme's "The list, its tools and the places"): the field,
// the pills under it, the help with the tags, "How to search", and the filters above what was found. What it finds, and how
// the text changes, is KakoFileSearch.kt's.

/** The three ways to search; the sign of each stands in the place of an icon. */
internal enum class KakoSearchWay(val sign: String, @StringRes val label: Int, val role: KakoSlot) {
    NAME("Aa", R.string.kako_search_name, KakoSlot.SEARCH_NAME),
    TAGS("--", R.string.kako_search_tags, KakoSlot.SEARCH_TAGS),
    REGEX("^…$", R.string.kako_search_regex, KakoSlot.SEARCH_REGEX),
}

/** What stands in the place of the path and the list while it is open. */
internal enum class KakoSearchPanel { HOW, TAGS }

/** One search, from the tap on its tool until it ends; it begins with the name. */
internal class KakoSearchState {
    var typed by mutableStateOf(TextFieldValue(""))
        private set
    var regex by mutableStateOf(false)
        private set
    var panel by mutableStateOf<KakoSearchPanel?>(null)
    var kind by mutableStateOf<KakoFoundKind?>(null)
    var tags by mutableStateOf(emptySet<String>())
    var untagged by mutableStateOf(false)

    val text: String get() = typed.text

    /** The tags are searched as soon as " -- " stands in the text, and no longer when it is taken out. */
    val way: KakoSearchWay get() = when { regex -> KakoSearchWay.REGEX; KakoSearchText.tagsFrom(text) >= 0 -> KakoSearchWay.TAGS; else -> KakoSearchWay.NAME }

    /** What is looked for; null with an empty field, where the open directory stays in sight. */
    val spec: KakoSearchSpec? get() = if (text.isBlank()) null else KakoSearchSpec(if (regex) text else text.trim(), regex, kind, tags, untagged)

    fun type(value: TextFieldValue) {
        typed = if ('\n' in value.text) value.copy(value.text.replace('\n', ' ')) else value
        if (panel == KakoSearchPanel.TAGS && way != KakoSearchWay.TAGS) panel = null
    }

    fun write(text: String) { typed = TextFieldValue(text, TextRange(text.length)) }

    fun go(to: KakoSearchWay) {
        if (to != KakoSearchWay.TAGS && panel == KakoSearchPanel.TAGS) panel = null
        if (to == way) return
        when (to) {
            KakoSearchWay.NAME -> { regex = false; write(KakoSearchText.toName(text)) }
            KakoSearchWay.TAGS -> { regex = false; write(KakoSearchText.toTags(text)) }
            // a sign with nothing behind it was only the way of the tags
            KakoSearchWay.REGEX -> { if (KakoSearchText.word(text)?.isEmpty() == true && text.trimEnd().endsWith("--")) write(KakoSearchText.toName(text)); regex = true }
        }
    }

    fun clearFilters() { kind = null; tags = emptySet(); untagged = false }
    fun clear() { write(""); regex = false; panel = null; clearFilters() }
}

/** What [search] finds under [at], growing while the directories are walked; null while nothing is looked for. */
@Composable
internal fun rememberFound(search: KakoSearchState?, at: File, hidden: Boolean, again: Int, order: KakoFiles.Order, list: List<KakoTag>): State<KakoFound?> {
    val tree = remember(search, at, hidden, again) { if (search == null) null else KakoFileTree(at, hidden) }
    val spec = search?.spec
    // walked from the opening of the search on, so that the names are there when something is typed
    LaunchedEffect(tree) { if (tree != null) withContext(Dispatchers.IO) { tree.walk { isActive } } }
    return produceState<KakoFound?>(null, tree, spec, order, list) {
        if (tree == null || spec == null) { value = null; return@produceState }
        withContext(Dispatchers.Default) {
            val finder = tree.Finder(spec, list, order)
            var wait = 100L
            while (isActive) {
                val found = finder.more { isActive } ?: break
                value = found
                if (found.done) break
                delay(wait); wait = (wait * 2).coerceAtMost(1000)
            }
        }
    }
}

@Composable
internal fun rememberTagList(): List<KakoTag> {
    val path = KakoTagStore.path
    return produceState(emptyList<KakoTag>(), path) { value = withContext(Dispatchers.IO) { KakoTagStore.tags() } }.value
}

/** The part of the text that asks for tags, bold and in their colour. */
private class TagInk(val color: Color, val on: Boolean) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val from = if (on) KakoSearchText.tagsFrom(text.text) else -1
        val inked = if (from < 0) text else AnnotatedString(text.text, listOf(AnnotatedString.Range(SpanStyle(color = color, fontWeight = FontWeight.Bold), from, text.length)))
        return TransformedText(inked, OffsetMapping.Identity)
    }
}

@Composable
internal fun SearchField(s: KakoSearchState, frame: Color, onEnd: () -> Unit) {
    val focus = remember { FocusRequester() }; val label = stringResource(R.string.kako_search_field)
    val tagInk = fileRole(KakoSlot.SEARCH_TAGS); val way = s.way
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BasicTextField(
        s.typed, { s.type(it) }, Modifier.fillMaxWidth().padding(horizontal = 14.dp).focusRequester(focus).semantics { contentDescription = label }, singleLine = true,
        textStyle = TextStyle(fontFamily = LocalTextStyle.current.fontFamily, color = fileRole(KakoSlot.FIELD_TEXT), fontSize = 16.sp), cursorBrush = SolidColor(fileRole(KakoSlot.TEXT_CURSOR)),
        visualTransformation = remember(tagInk, way) { TagInk(tagInk, way == KakoSearchWay.TAGS) },
        decorationBox = { field ->
            Row(Modifier.border(1.25.dp, frame, CircleShape).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, null, tint = fileRole(KakoSlot.FILE_TOOL), modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f).padding(start = 8.dp, top = 10.dp, bottom = 10.dp)) { if (s.text.isEmpty()) Text(label, color = fileRole(KakoSlot.NOTE), fontSize = 16.sp, maxLines = 1); field() }
                RoundTap(Icons.Rounded.Close, stringResource(if (s.text.isEmpty()) R.string.kako_files_search_end else R.string.kako_search_empty)) { if (s.text.isEmpty()) onEnd() else s.clear() }
            }
        },
    )
}

@Composable
private fun RoundTap(icon: ImageVector, label: String, onClick: () -> Unit) =
    Box(Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = fileRole(KakoSlot.FILE_TOOL), modifier = Modifier.size(20.dp))
    }

/** A small pill of the search: outlined, thick while it is [on]. */
@Composable
private fun Small(on: Boolean, frame: Color, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = filePillShape()
    Row(
        modifier.heightIn(min = 34.dp).clip(shape).border(if (on) 3.dp else 1.25.dp, frame, shape).clickable(role = Role.Button, onClick = onClick).semantics { selected = on }.padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, content = content,
    )
}

@Composable
private fun Word(text: String, color: Color, bold: Boolean = false, size: Int = 15) =
    Text(text, color = color, fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** The ways to search and the way to the help, under the field; where the line is too short they wrap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SearchPills(s: KakoSearchState) {
    val focus = LocalFocusManager.current
    val frame = fileRole(KakoSlot.BUTTON_BORDER); val ink = fileRole(KakoSlot.BUTTON_TEXT)
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KakoSearchWay.entries.forEach { w ->
            val on = w == s.way
            Small(on, frame, { s.go(w) }) { Word(w.sign, fileRole(w.role), bold = true); Box(Modifier.width(6.dp)); Word(stringResource(w.label), ink, on) }
        }
        val open = s.panel == KakoSearchPanel.HOW
        Small(open, frame, { s.panel = if (open) null else { focus.clearFocus(); KakoSearchPanel.HOW } }) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = fileRole(KakoSlot.SEARCH_HOW), modifier = Modifier.size(18.dp)); Box(Modifier.width(6.dp))
            Word(stringResource(R.string.kako_search_how), ink, open)
        }
    }
}

@Composable
private fun TagChip(o: KakoSearchText.Offer, on: Boolean, onClick: () -> Unit) {
    val blue = fileRole(KakoSlot.SEARCH_TAGS)
    Small(on, blue, onClick) {
        Word(o.tag, fileRole(KakoSlot.DIALOG_TEXT), on, 14)
        if (o.also.isNotEmpty()) { Box(Modifier.width(6.dp)); Word(o.also, fileRole(KakoSlot.NOTE), size = 13) }
        Box(Modifier.width(6.dp)); Word(o.count.toString(), blue, size = 13)
    }
}

/** The tags that begin with the word being typed, and at the end of the line the way to all of them. */
@Composable
internal fun TagOffers(s: KakoSearchState, all: KakoCounted, list: List<KakoTag>) {
    val focus = LocalFocusManager.current
    val offers = remember(s.text, all, list) { KakoSearchText.offers(s.text, all, list) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            offers.forEach { o -> TagChip(o, false) { s.write(KakoSearchText.completed(s.text, o.tag)) } }
        }
        val open = s.panel == KakoSearchPanel.TAGS
        Small(open, fileRole(KakoSlot.BUTTON_BORDER), { s.panel = if (open) null else { focus.clearFocus(); KakoSearchPanel.TAGS } }, Modifier.padding(start = 8.dp)) {
            Word(stringResource(R.string.kako_search_all_tags), fileRole(KakoSlot.BUTTON_TEXT), open, 14)
            Icon(Icons.Rounded.ArrowDropDown, null, tint = fileRole(KakoSlot.BUTTON_TEXT), modifier = Modifier.size(18.dp))
        }
    }
}

/** The frame of what stands in the place of the path and the list, with its title and the way out. */
@Composable
internal fun SearchPanel(s: KakoSearchState, all: KakoCounted, list: List<KakoTag>, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(modifier.border(1.25.dp, fileRole(KakoSlot.BUTTON_BORDER), shape).clip(shape)) {
        val narrow = maxWidth < 480.dp
        Column(Modifier.fillMaxSize()) {
            val title = when { s.panel == KakoSearchPanel.TAGS -> R.string.kako_search_choose; s.way == KakoSearchWay.TAGS -> R.string.kako_search_how_tags; s.way == KakoSearchWay.REGEX -> R.string.kako_search_how_regex; else -> R.string.kako_search_how_name }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(title), color = fileRole(KakoSlot.DIALOG_TITLE), fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() })
                RoundTap(Icons.Rounded.Close, stringResource(R.string.kako_search_panel_close)) { s.panel = null }
            }
            if (s.panel == KakoSearchPanel.TAGS) AllTags(s, all, list) else How(s, narrow)
        }
    }
}

@Composable
private fun PanelWord(text: String) = Text(text, color = fileRole(KakoSlot.NOTE), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun AllTags(s: KakoSearchState, all: KakoCounted, list: List<KakoTag>) {
    val panel = remember(s.text, all, list) { KakoSearchText.panel(s.text, all, list) }
    val words = listOf(R.string.kako_search_chosen, R.string.kako_search_group_tags, R.string.kako_search_group_codes, R.string.kako_search_group_years, R.string.kako_search_unlisted).map { stringResource(it) }
    LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { Text(stringResource(R.string.kako_search_choose_note), color = fileRole(KakoSlot.NOTE), fontSize = 14.sp) }
        chips(words[0], panel.chosen, s, list)
        panel.groups.forEach { (name, of) -> chips(name.ifEmpty { words[1] }, of, s, list) }
        chips(words[2], panel.codes, s, list)
        chips(words[3], panel.years, s, list)
        // without a list every tag is only what was found
        chips(if (list.isEmpty()) words[1] else words[4], panel.unlisted, s, list)
    }
}

/** One heading and its chips; laid in blocks, so that thousands of tags do not have to be drawn at once. */
@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.chips(name: String, of: List<KakoSearchText.Offer>, s: KakoSearchState, list: List<KakoTag>) {
    if (of.isEmpty()) return
    item { PanelWord(name) }
    of.chunked(60).forEach { some ->
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                some.forEach { o -> TagChip(o, KakoSearchText.has(s.text, o.tag, list)) { s.write(KakoSearchText.toggled(s.text, o.tag, list)) } }
            }
        }
    }
}

private val TAG_SAMPLES = listOf(
    "sumo -- 相撲" to R.string.kako_search_eg_both, "-- [227]" to R.string.kako_search_eg_code, "-- 2019" to R.string.kako_search_eg_year, "-- 相撲 歴史" to R.string.kako_search_eg_and,
    "-- 相撲|歴史" to R.string.kako_search_eg_or, "-- 相撲 -歴史" to R.string.kako_search_eg_not, "--" to R.string.kako_search_eg_all,
)
private val REGEX_SIGNS = listOf(
    "." to R.string.kako_search_sign_any, ".*" to R.string.kako_search_sign_many, "^   $" to R.string.kako_search_sign_ends, "[abc]   [0-9]" to R.string.kako_search_sign_set, "\\d" to R.string.kako_search_sign_digit,
    "*   +   ?   {4}" to R.string.kako_search_sign_times, "a|b   ( )" to R.string.kako_search_sign_or, "\\.   \\[   \\(" to R.string.kako_search_sign_self,
)
private val REGEX_SAMPLES = listOf(
    "\\.pdf$" to R.string.kako_search_eg_pdf, "^IMG_2026" to R.string.kako_search_eg_img, "\\.(jpg|png)$" to R.string.kako_search_eg_pictures, "\\[227\\]" to R.string.kako_search_eg_contains,
)

/** How the way in use is searched; a tap on an example puts it into the field. */
@Composable
private fun How(s: KakoSearchState, narrow: Boolean) {
    val way = s.way; val ink = fileRole(KakoSlot.DIALOG_TEXT); val note = fileRole(KakoSlot.NOTE)
    @Composable fun line(@StringRes text: Int, color: Color) = Text(stringResource(text), color = color, fontSize = 15.sp, lineHeight = 20.sp)
    @Composable fun samples(of: List<Pair<String, Int>>, role: KakoSlot) = of.forEach { (sample, says) ->
        Explained(narrow, says, ink) { Small(false, fileRole(role), { s.write(sample); s.panel = null }) { Word(sample, fileRole(role), bold = true, size = 14) } }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (way) {
            KakoSearchWay.NAME -> { line(R.string.kako_search_name_1, ink); line(R.string.kako_search_name_2, ink); line(R.string.kako_search_name_3, note) }
            KakoSearchWay.TAGS -> {
                line(R.string.kako_search_tags_1, ink); line(R.string.kako_search_tags_2, ink)
                PanelWord(stringResource(R.string.kako_search_examples)); samples(TAG_SAMPLES, KakoSlot.SEARCH_TAGS)
                Box(Modifier.size(2.dp)); line(R.string.kako_search_tags_3, note); line(R.string.kako_search_tags_4, note)
            }
            KakoSearchWay.REGEX -> {
                line(R.string.kako_search_regex_1, ink)
                PanelWord(stringResource(R.string.kako_search_signs))
                REGEX_SIGNS.forEach { (sign, says) -> Explained(narrow, says, ink) { Word(sign, fileRole(KakoSlot.SEARCH_REGEX), bold = true) } }
                PanelWord(stringResource(R.string.kako_search_examples)); samples(REGEX_SAMPLES, KakoSlot.SEARCH_REGEX)
            }
        }
    }
}

/** What is explained and its explanation: side by side, or on a narrow screen under each other. */
@Composable
private fun Explained(narrow: Boolean, @StringRes says: Int, ink: Color, what: @Composable () -> Unit) {
    if (narrow) Column { what(); Text(stringResource(says), color = ink, fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.padding(start = 12.dp, top = 2.dp)) }
    else Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.weight(0.35f)) { what() }; Text(stringResource(says), color = ink, fontSize = 15.sp, lineHeight = 19.sp, modifier = Modifier.weight(0.65f)) }
}

private class KindLook(@param:StringRes val label: Int, val role: KakoSlot, @param:DrawableRes val icon: Int)

private fun look(kind: KakoFoundKind) = when (kind) {
    KakoFoundKind.DIRECTORIES -> KindLook(R.string.kako_search_kind_directories, KakoSlot.FOUND_DIRECTORIES, iconsR.drawable.mozac_ic_folder_24)
    KakoFoundKind.PICTURES -> KindLook(R.string.kako_search_kind_pictures, KakoSlot.FOUND_PICTURES, iconsR.drawable.mozac_ic_image_24)
    KakoFoundKind.VIDEOS -> KindLook(R.string.kako_search_kind_videos, KakoSlot.FOUND_VIDEOS, iconsR.drawable.mozac_ic_play_fill_24)
    KakoFoundKind.AUDIO -> KindLook(R.string.kako_search_kind_audio, KakoSlot.FOUND_AUDIO, iconsR.drawable.mozac_ic_audio_24)
    KakoFoundKind.DOCUMENTS -> KindLook(R.string.kako_search_kind_documents, KakoSlot.FOUND_DOCUMENTS, iconsR.drawable.mozac_ic_page_portrait_24)
    KakoFoundKind.ARCHIVES -> KindLook(R.string.kako_search_kind_archives, KakoSlot.FOUND_ARCHIVES, iconsR.drawable.mozac_ic_save_file_24)
    KakoFoundKind.APPS -> KindLook(R.string.kako_search_kind_apps, KakoSlot.FOUND_APPS, iconsR.drawable.mozac_ic_device_mobile_24)
    KakoFoundKind.OTHER -> KindLook(R.string.kako_search_kind_other, KakoSlot.FOUND_OTHER, iconsR.drawable.mozac_ic_ellipsis_horizontal_24)
}

private const val ALL = "all"
private const val UNTAGGED = "\nuntagged"

/** The house's filters over what was found; the bar of the shares steps aside in [little] room, while the filters are folded. */
@Composable
internal fun SearchFilters(s: KakoSearchState, found: KakoFound, head: KakoFilterState, little: Boolean, most: Dp) {
    val only = stringResource(R.string.kako_search_only); val carrying = stringResource(R.string.kako_search_only_tag)
    val kinds = listOf(KakoFilterChip(ALL, stringResource(R.string.kako_search_all), iconsR.drawable.mozac_ic_more_grid_24, KakoSlot.FOUND_KINDS, found.kinds.values.sum())) +
        KakoFoundKind.entries.filter { (found.kinds[it] ?: 0) > 0 || it == s.kind }.map { k ->
            val l = look(k); val label = stringResource(l.label)
            KakoFilterChip(k.name, label, l.icon, l.role, found.kinds[k] ?: 0, only.format(label))
        }
    fun chips(of: List<Pair<String, Int>>, role: KakoSlot, mine: (String) -> Boolean): List<KakoFilterChip> {
        val counts = of.toMap()
        // what is on stays in sight, although nothing that was found may carry it any more
        return (s.tags.filter { mine(it) && it !in counts }.map { it to 0 } + of.filter { it.first in s.tags } + of.filter { it.first !in s.tags }.take(80))
            .map { (tag, n) -> KakoFilterChip(tag, tag, 0, role, n, carrying.format(tag)) }
    }
    fun choose(id: String) { if (id == UNTAGGED) s.untagged = !s.untagged else s.tags = if (id in s.tags) s.tags - id else s.tags + id }
    @Composable fun tagGroup(id: String, @StringRes label: Int, @DrawableRes icon: Int, role: KakoSlot, of: List<KakoFilterChip>) = stringResource(label).let { word ->
        KakoFilterGroup(id, word, icon, role, of, chosen = "", default = "", help = "", several = if (s.untagged) s.tags + UNTAGGED else s.tags, onChoose = ::choose)
    }
    val untagged = KakoFilterChip(UNTAGGED, stringResource(R.string.kako_search_untagged), 0, KakoSlot.SEARCH_TAGS, found.tags.untagged, stringResource(R.string.kako_search_only_untagged))
    val groups = listOf(
        KakoFilterGroup(
            "kind", stringResource(R.string.kako_filter_group_type), iconsR.drawable.mozac_ic_more_grid_24, KakoSlot.FOUND_KINDS, kinds, chosen = s.kind?.name ?: ALL, default = ALL, isState = true,
            help = stringResource(R.string.kako_search_help_all), onChoose = { id -> s.kind = KakoFoundKind.entries.firstOrNull { it.name == id && it != s.kind } },
        ),
        tagGroup("codes", R.string.kako_search_group_codes, iconsR.drawable.mozac_ic_reading_list_24, KakoSlot.FOUND_CODES, chips(found.tags.codes, KakoSlot.FOUND_CODES) { KakoTags.isCode(it) }),
        tagGroup("years", R.string.kako_search_group_years, iconsR.drawable.mozac_ic_history_24, KakoSlot.FOUND_YEARS, chips(found.tags.years, KakoSlot.FOUND_YEARS) { KakoTags.isYear(it) }),
        tagGroup("tags", R.string.kako_search_group_tags, iconsR.drawable.mozac_ic_bookmark_24, KakoSlot.SEARCH_TAGS, listOf(untagged) + chips(found.tags.words, KakoSlot.SEARCH_TAGS) { !KakoTags.isCode(it) && !KakoTags.isYear(it) }),
    ).filter { it.chips.isNotEmpty() }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
        KakoFilterLine(head, groups, found.count, found.total, shares = !little || head.open)
        if (head.open) Box(Modifier.heightIn(max = most).verticalScroll(rememberScrollState())) { KakoFilterFoldUnder(head, groups, side = 0.dp) }
    }
}
