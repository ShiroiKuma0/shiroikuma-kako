/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.fenix.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What the file dialog is open for. */
enum class KakoFileMode { SAVE, OPEN, DIRECTORY }

private const val ORDER = "kako_files_order"
private const val HIDDEN = "kako_files_hidden"
private const val LOOK = "kako_files_look_"
private const val USED = "kako_files_used"

private val NOTHING = KakoCounted()

/** The menus of the panel. */
private enum class Menu { ORDER, LOOK, PLACES }

private val BOX = RoundedCornerShape(14.dp)
private val MARK = RoundedCornerShape(12.dp)

/** The icon of a file, by what its name ends in. */
private fun fileIcon(name: String): ImageVector = when (KakoFiles.ending(name)) {
    "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif", "svg" -> Icons.Rounded.Image
    "mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v" -> Icons.Rounded.Movie
    "mp3", "flac", "ogg", "opus", "m4a", "wav", "aac", "wma" -> Icons.Rounded.AudioFile
    "apk", "apks", "xapk" -> Icons.Rounded.Android
    "zip", "7z", "rar", "tar", "gz", "xz", "bz2", "zst" -> Icons.Rounded.FolderZip
    "pdf" -> Icons.Rounded.PictureAsPdf
    "ttf", "otf", "ttc" -> Icons.Rounded.FontDownload
    "txt", "md", "org", "json", "xml", "html", "htm", "csv", "tsv", "yaml", "yml", "ini", "conf", "srt" -> Icons.Rounded.Description
    else -> Icons.AutoMirrored.Rounded.InsertDriveFile
}

/** An entry as the open form takes it: what a tap does (null: nothing), whether it is marked, whether it stands in full colour. */
private class Stand(val tap: (() -> Unit)?, val marked: Boolean, val bright: Boolean)

/** What a file must be to be taken: [fits] is asked its name; [pictures] where only images or videos are asked for. */
class KakoFileAsked(val pictures: Boolean, val fits: (String) -> Boolean)

/**
 * The one file dialog of the house (白い熊, 2026-12-31; the theme's "File dialog"), in its three forms: a file saved, a file
 * opened, a directory chosen. Almost the whole screen, the app dimmed around it. From the top: what is done; the list's
 * tools, the path, the storage; the list in a box of its own, in one of five looks; the name, where a file is saved; Cancel
 * and the main pill, which repeats the head's icon. In little room the head and the storage step aside, then the tools and
 * the name's label.
 *
 * The first step of the path opens the places: the storages, the directories used last, a path to be typed. The order and the
 * hidden files are remembered once, the look for each use. [start] is where it begins; null: where it was used last.
 *
 * [onPick] gets the open directory, and the names: the one written when saving, the marked files' when opening — one, or
 * more with [several] —, none otherwise. It needs the access to all files: only [KakoFileDialogActivity] shows it, and
 * [KakoFilePick] decides whether that is opened at all. Ported from 白い熊 走査 (sk/SkFileDialog.kt).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KakoFileDialog(
    mode: KakoFileMode, start: File?, what: String = "", asked: KakoFileAsked? = null, name: String = "", several: Boolean = false,
    onDismiss: () -> Unit, onPick: (File, List<String>) -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { KakoTheme.prefs(context) }
    val volumes = remember { KakoFiles.volumes(context) }
    val used = remember { prefs.getString(USED, null).orEmpty().split('\n').filter { it.isNotEmpty() } }
    var at by remember { mutableStateOf(KakoFiles.nearest(start ?: used.firstOrNull()?.let { File(it) }, volumes)) }
    var again by remember { mutableIntStateOf(0) }
    var order by remember { mutableStateOf(KakoFiles.Order.entries.getOrElse(prefs.getInt(ORDER, 0)) { KakoFiles.Order.NAME }) }
    var hidden by remember { mutableStateOf(prefs.getBoolean(HIDDEN, false)) }
    val pictures = mode == KakoFileMode.OPEN && asked?.pictures == true
    val lookKey = LOOK + if (pictures) "pictures" else mode.name.lowercase()
    var look by remember { mutableStateOf(prefs.getString(lookKey, null)?.let { kept -> KakoFiles.Look.entries.firstOrNull { it.name == kept } } ?: if (pictures) KakoFiles.Look.TILES else KakoFiles.Look.COLUMNS) }
    var search by remember { mutableStateOf<KakoSearchState?>(null) }
    // by the path from the open directory, since a search finds what lies further down
    var marked by remember { mutableStateOf(emptySet<String>()) }
    var written by remember { mutableStateOf(name) }
    var menu by remember { mutableStateOf<Menu?>(null) }
    var making by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf(emptyList<String>()) }

    // the marks are dropped, and a search ends, where another directory is entered
    fun enter(dir: File) { menu = null; if (dir != at) { marked = emptySet(); search = null; at = dir } }
    fun finish(names: List<String>) {
        // one file that was found further down is handed over with its own directory
        val below = names.singleOrNull()?.takeIf { mode == KakoFileMode.OPEN && '/' in it }?.let { File(at, it) }
        val dir = below?.parentFile ?: at
        prefs.edit().putString(USED, KakoFiles.used(used, dir.path).joinToString("\n")).apply()
        onPick(dir, below?.let { listOf(it.name) } ?: names)
    }

    // the storage that holds the open directory; null above all of them, where a typed path may lead
    val volume = volumes.filter { at == it.root || at.path.startsWith(it.root.path + "/") }.maxByOrNull { it.root.path.length }
    // what lies in the open directory: null while it is read; a directory that cannot be read says so
    val latest by produceState<Pair<File, List<KakoFiles.Entry>?>?>(null, at, again) {
        value = null
        val dir = at
        value = dir to withContext(Dispatchers.IO) { runCatching { KakoFiles.list(dir) }.getOrNull() }
    }
    // never the list of the directory left a moment ago under the path of the one just entered
    val read = latest?.takeIf { it.first == at }
    val lying = remember(read, order, hidden) { KakoFiles.sorted(read?.second.orEmpty().filter { hidden || !it.name.startsWith(".") }, order) }
    // what the search finds here and further down, by directory; null while nothing is looked for
    val tagList = rememberTagList()
    val found by rememberFound(search, at, hidden, again, order, tagList)
    val filters = rememberKakoFilterState("files", emptyList())
    val looking = search?.spec != null
    val groups = remember(lying, found, looking) { if (looking) found?.groups.orEmpty() else if (lying.isEmpty()) emptyList() else listOf(null to lying) }
    val shown = remember(groups) { groups.flatMap { it.second } }
    // what is out of sight is not taken along
    val taken = remember(shown, marked) { if (marked.isEmpty()) emptyList() else shown.map { it.path }.filter { it in marked } }
    val lately by produceState(emptyList<File>(), at) {
        val here = at
        value = withContext(Dispatchers.IO) { used.map { File(it) }.filter { it != here && it.isDirectory }.take(6) }
    }
    fun takes(e: KakoFiles.Entry) = mode == KakoFileMode.OPEN && !e.directory && (asked == null || asked.fits(e.name))
    fun stand(e: KakoFiles.Entry): Stand = when {
        e.directory -> Stand({ enter(File(at, e.path)) }, marked = false, bright = true)
        takes(e) -> Stand({ marked = if (!several) setOf(e.path) else if (e.path in marked) marked - e.path else marked + e.path }, e.path in marked, bright = true)
        // when saving, a file that is there lends its name
        mode == KakoFileMode.SAVE -> Stand({ written = e.name }, marked = false, bright = false)
        else -> Stand(null, marked = false, bright = false)
    }

    val modeIcon = when (mode) { KakoFileMode.SAVE -> Icons.Rounded.Save; KakoFileMode.OPEN -> Icons.AutoMirrored.Rounded.InsertDriveFile; KakoFileMode.DIRECTORY -> Icons.Rounded.Folder }
    val modeColor = fileRole(when (mode) { KakoFileMode.SAVE -> KakoSlot.FILE_SAVE; KakoFileMode.OPEN -> KakoSlot.FILE_OPEN; KakoFileMode.DIRECTORY -> KakoSlot.FILE_DIRECTORY })
    val note = fileRole(KakoSlot.NOTE); val divider = fileRole(KakoSlot.LIST_DIVIDER)
    val boxFrame = fileRole(KakoSlot.FILE_BOX_FRAME); val directoryColor = fileRole(KakoSlot.FILE_DIRECTORY)

    // Back closes a menu that is open, then the help of the search, else the dialog
    BackHandler { if (menu != null) menu = null else if (search?.panel != null) search?.panel = null else onDismiss() }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(fileRole(KakoSlot.FILE_SURROUND)).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)).padding(10.dp)) {
            val shape = RoundedCornerShape(24.dp)
            BoxWithConstraints(Modifier.fillMaxSize().clip(shape).background(fileRole(KakoSlot.DIALOG_BACKGROUND)).border(3.dp, fileRole(KakoSlot.DIALOG_BORDER), shape).padding(3.dp)) {
                // opened filters take the room of the head, the path and the storage, never that of the list and the pills
                val filtering = looking && filters.open && search?.panel == null && maxHeight < 1100.dp
                val low = filtering || maxHeight < (if (search == null) 560.dp else 700.dp); val short = maxHeight < 700.dp; val veryLow = maxHeight < 330.dp; val wide = maxWidth >= 560.dp; val filterRoom = ((maxHeight - 390.dp) / 2).coerceIn(80.dp, 330.dp)
                // where the tools and the path end: a menu opens under what was tapped
                var underTools by remember { mutableIntStateOf(0) }; var underPath by remember { mutableIntStateOf(0) }
                Column(Modifier.fillMaxSize()) {
                    if (!low) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(50.dp).border(2.5.dp, modeColor, CircleShape), contentAlignment = Alignment.Center) { Icon(modeIcon, null, tint = modeColor, modifier = Modifier.size(28.dp)) }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(when (mode) { KakoFileMode.SAVE -> R.string.kako_files_save_title; KakoFileMode.OPEN -> R.string.kako_files_open_title; KakoFileMode.DIRECTORY -> R.string.kako_files_directory_title }),
                                    color = fileRole(KakoSlot.DIALOG_TITLE), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() },
                                )
                                if (what.isNotEmpty()) Text(what, color = note, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
                    }
                    if (!veryLow) Row(
                        Modifier.fillMaxWidth().height(52.dp).onGloballyPositioned { underTools = (it.positionInParent().y + it.size.height).toInt() }.padding(start = 18.dp, end = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(if (mode == KakoFileMode.SAVE) R.string.kako_files_save_in else R.string.kako_files_location), color = fileRole(KakoSlot.DIALOG_TITLE), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Tool(if (search == null) Icons.Rounded.Search else Icons.Rounded.SearchOff, stringResource(if (search == null) R.string.kako_files_search_by else R.string.kako_files_search_end)) { search = if (search == null) KakoSearchState() else null }
                        Tool(orderIcon(order), stringResource(R.string.kako_files_sort)) { menu = Menu.ORDER }
                        Tool(lookIcon(look), stringResource(R.string.kako_files_look)) { menu = Menu.LOOK }
                        Tool(if (hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, stringResource(if (hidden) R.string.kako_files_hidden else R.string.kako_files_hidden_off)) {
                            hidden = !hidden; prefs.edit().putBoolean(HIDDEN, hidden).apply()
                        }
                    } else Spacer(Modifier.height(10.dp))
                    val all = found?.all ?: NOTHING
                    search?.let { s ->
                        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SearchField(s, fileRole(KakoSlot.BUTTON_BORDER)) { search = null }
                            if (!veryLow) SearchPills(s)
                            if (!veryLow && s.way == KakoSearchWay.TAGS && s.panel != KakoSearchPanel.HOW && !(filtering && short)) TagOffers(s, all, tagList)
                        }
                    }
                    val helping = search?.takeIf { it.panel != null }
                    if (helping != null) SearchPanel(helping, all, tagList, Modifier.fillMaxWidth().weight(1f).padding(start = 14.dp, end = 14.dp, bottom = 4.dp))
                    else {
                    if (!filtering) Box(Modifier.onGloballyPositioned { underPath = (it.positionInParent().y + it.size.height).toInt() }) {
                        PathBox(at, volume, directoryColor, boxFrame, onPlaces = { menu = Menu.PLACES }, onType = { menu = null; typing = true }) { enter(it) }
                    }
                    if (!low) Room(volume?.root ?: at, again)
                    if (!veryLow && looking) search?.let { s -> found?.takeIf { it.error == null }?.let { SearchFilters(s, it, filters, little = low, most = filterRoom) } }

                    // the list, in a box of its own that takes the room that is left
                    val box = RoundedCornerShape(16.dp)
                    Column(Modifier.fillMaxWidth().weight(1f).padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 4.dp).clip(box).border(1.25.dp, boxFrame, box).padding(1.25.dp)) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (looking) stringResource(if (found?.done == false) R.string.kako_search_running else R.string.kako_search_results)
                                else if (read == null) stringResource(R.string.kako_files_reading) else if (read.second == null) "" else stringResource(R.string.kako_files_count, shown.count { it.directory }, shown.count { !it.directory }),
                                color = note, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            if (mode != KakoFileMode.OPEN) FilePill(stringResource(R.string.kako_files_new_directory), icon = Icons.Rounded.CreateNewFolder, iconTint = directoryColor, textSize = 14.sp) { making = true }
                            else if (several) {
                                val can = shown.filter { takes(it) }.map { it.path }
                                val all = can.isNotEmpty() && marked.containsAll(can)
                                if (can.isNotEmpty()) FilePill(stringResource(if (all) R.string.kako_files_mark_none else R.string.kako_files_mark_all), icon = if (all) Icons.Rounded.RemoveDone else Icons.Rounded.DoneAll, textSize = 14.sp) { marked = if (all) emptySet() else marked + can }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(divider))
                        val error = found?.error?.takeIf { looking }
                        val says = when {
                            error != null || looking && (shown.isNotEmpty() || found?.done != true) -> null
                            looking -> R.string.kako_files_none
                            read == null || shown.isNotEmpty() -> null
                            read.second == null -> R.string.kako_files_unreadable
                            read.second.isNullOrEmpty() -> R.string.kako_files_empty
                            else -> R.string.kako_files_none
                        }
                        if (error != null) Text(stringResource(R.string.kako_search_regex_error, error), color = fileRole(KakoSlot.TEXT_ERROR), fontSize = 15.sp, modifier = Modifier.padding(16.dp))
                        else if (says != null) Text(stringResource(says), color = if (says == R.string.kako_files_unreadable) fileRole(KakoSlot.TEXT_ERROR) else note, fontSize = 15.sp, modifier = Modifier.padding(16.dp))
                        else BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                            // another list begins at its top
                            key(at, order, hidden, search?.spec, look) { Entries(at, groups, volume?.takeIf { it.root == at }?.label ?: at.name, look, maxWidth, maxHeight, wide, ::stand) }
                        }
                    }
                    }

                    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp)) {
                        if (mode == KakoFileMode.SAVE) {
                            if (!veryLow) Row(Modifier.padding(start = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Edit, null, tint = fileRole(KakoSlot.FILE_NAME), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.kako_files_name), color = fileRole(KakoSlot.DIALOG_TEXT), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                            NameField(written) { written = it }
                        }
                        // too wide for one line — "Use this directory" in Japanese on the folded screen — the pills stand under each other
                        FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilePill(stringResource(android.R.string.cancel), icon = Icons.Rounded.Close, textSize = 16.sp, onClick = onDismiss)
                            FilePill(
                                when (mode) {
                                    KakoFileMode.SAVE -> stringResource(R.string.kako_files_save)
                                    KakoFileMode.OPEN -> if (several && taken.isNotEmpty()) stringResource(R.string.kako_files_open_several, taken.size) else stringResource(R.string.kako_files_open)
                                    KakoFileMode.DIRECTORY -> stringResource(R.string.kako_files_use)
                                },
                                main = true, icon = modeIcon, iconTint = modeColor, textSize = 16.sp,
                                // nothing is saved into, or chosen as, a directory that cannot be read
                                enabled = read?.second != null && when (mode) { KakoFileMode.SAVE -> written.isNotBlank(); KakoFileMode.OPEN -> taken.isNotEmpty(); KakoFileMode.DIRECTORY -> true },
                            ) {
                                when (mode) {
                                    KakoFileMode.DIRECTORY -> finish(emptyList())
                                    KakoFileMode.OPEN -> finish(taken)
                                    // a file that is there is replaced only on a second word
                                    KakoFileMode.SAVE -> { val there = listOf(written.trim()).filter { File(at, it).isFile }; if (there.isEmpty()) finish(listOf(written.trim())) else replacing = there }
                                }
                            }
                        }
                    }
                }
                // drawn inside the panel, not as a popup, so that it stays within it in every size
                menu?.let { open ->
                    Box(Modifier.matchParentSize().clickable(remember { MutableInteractionSource() }, indication = null) { menu = null })
                    val top = with(LocalDensity.current) { (if (open == Menu.PLACES) underPath else underTools).toDp() }
                    MenuPanel(Modifier.align(if (open == Menu.PLACES) Alignment.TopStart else Alignment.TopEnd).padding(start = 14.dp, end = 14.dp, top = top, bottom = 14.dp).widthIn(max = if (open == Menu.PLACES) 360.dp else 250.dp)) {
                        val tool = fileRole(KakoSlot.FILE_TOOL)
                        when (open) {
                            Menu.ORDER -> KakoFiles.Order.entries.forEach { o ->
                                val label = when (o) { KakoFiles.Order.NAME -> R.string.kako_files_sort_name; KakoFiles.Order.DATE -> R.string.kako_files_sort_date; KakoFiles.Order.SIZE -> R.string.kako_files_sort_size; KakoFiles.Order.KIND -> R.string.kako_files_sort_kind }
                                MenuRow(orderIcon(o), tool, stringResource(label), chosen = o == order) { menu = null; order = o; prefs.edit().putInt(ORDER, o.ordinal).apply() }
                            }
                            Menu.LOOK -> KakoFiles.Look.entries.forEach { l ->
                                val label = when (l) { KakoFiles.Look.COLUMNS -> R.string.kako_files_look_columns; KakoFiles.Look.LIST -> R.string.kako_files_look_list; KakoFiles.Look.COMPACT -> R.string.kako_files_look_compact; KakoFiles.Look.TILES -> R.string.kako_files_look_tiles; KakoFiles.Look.LARGE -> R.string.kako_files_look_large }
                                MenuRow(lookIcon(l), tool, stringResource(label), chosen = l == look) { menu = null; look = l; prefs.edit().putString(lookKey, l.name).apply() }
                            }
                            Menu.PLACES -> {
                                MenuWord(stringResource(R.string.kako_files_storages))
                                volumes.forEach { v -> MenuRow(Icons.Rounded.SdStorage, directoryColor, v.label, chosen = v === volume) { enter(v.root) } }
                                if (lately.isNotEmpty()) MenuWord(stringResource(R.string.kako_files_used_last))
                                lately.forEach { dir -> MenuRow(Icons.Rounded.History, directoryColor, volumes.firstOrNull { it.root == dir }?.label ?: dir.name, below = dir.path) { enter(dir) } }
                                MenuRow(Icons.Rounded.Keyboard, tool, stringResource(R.string.kako_files_type_path)) { menu = null; typing = true }
                            }
                        }
                    }
                }
            }
        }
        if (making) NewDirectory(at, onDismiss = { making = false }) { making = false; again++; enter(it) }
        if (typing) TypePath(at, onDismiss = { typing = false }) { typing = false; enter(it) }
        if (replacing.isNotEmpty()) FileSubDialog(
            onDismiss = { replacing = emptyList() }, title = stringResource(R.string.kako_files_replace_title), icon = Icons.Rounded.Save, iconTint = fileRole(KakoSlot.BUTTON_DELETE), warns = true,
            buttons = {
                FilePill(stringResource(android.R.string.cancel)) { replacing = emptyList() }
                FilePill(stringResource(R.string.kako_files_replace), main = true, destructive = true) { replacing = emptyList(); finish(listOf(written.trim())) }
            },
        ) { Text(stringResource(R.string.kako_files_replace_one, replacing.firstOrNull().orEmpty())) }
    }
}

private fun orderIcon(o: KakoFiles.Order): ImageVector = when (o) {
    KakoFiles.Order.NAME -> Icons.Rounded.SortByAlpha
    KakoFiles.Order.DATE -> Icons.Rounded.Schedule
    KakoFiles.Order.SIZE -> Icons.Rounded.Scale
    KakoFiles.Order.KIND -> Icons.Rounded.Category
}

private fun lookIcon(l: KakoFiles.Look): ImageVector = when (l) {
    KakoFiles.Look.COLUMNS -> Icons.Rounded.ViewColumn
    KakoFiles.Look.LIST -> Icons.Rounded.ViewStream
    KakoFiles.Look.COMPACT -> Icons.Rounded.ViewHeadline
    KakoFiles.Look.TILES -> Icons.Rounded.ViewModule
    KakoFiles.Look.LARGE -> Icons.Rounded.GridView
}

/** A tool of the list; its icon shows how it stands. */
@Composable
private fun Tool(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = fileRole(KakoSlot.FILE_TOOL), modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun MenuPanel(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape).background(fileRole(KakoSlot.MENU_BACKGROUND)).border(1.5.dp, fileRole(KakoSlot.MENU_BORDER), shape).verticalScroll(rememberScrollState()).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
    )
}

@Composable
private fun MenuWord(word: String) = Text(word, color = fileRole(KakoSlot.NOTE), fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp, top = 2.dp))

/** A row of a menu: a pill as wide as the menu; the one in use has the thick frame, bold words and a tick. */
@Composable
internal fun MenuRow(icon: ImageVector, tint: Color, label: String, chosen: Boolean = false, below: String = "", opens: Boolean = false, onClick: () -> Unit) {
    val ink = fileRole(KakoSlot.MENU_LABEL); val shape = filePillShape()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 42.dp).clip(shape).filePillFrame(chosen, fileRole(KakoSlot.MENU_ROW_FRAME), shape).clickable(role = Role.Button, onClick = onClick).semantics { selected = chosen }.padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(label, color = ink, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            if (below.isNotEmpty()) Text(below, color = fileRole(KakoSlot.NOTE), fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.StartEllipsis)
        }
        if (chosen) Icon(Icons.Rounded.Check, null, tint = ink, modifier = Modifier.padding(start = 8.dp).size(20.dp))
        if (opens) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink, modifier = Modifier.padding(start = 8.dp).size(20.dp))
    }
}

/**
 * The path in a box: the storage, which opens the places, and every directory down to the open one, each a way there. A long
 * press anywhere on it asks for a path to be typed.
 */
@Composable
private fun PathBox(at: File, volume: KakoFiles.Volume?, directory: Color, frame: Color, onPlaces: () -> Unit, onType: () -> Unit, onGo: (File) -> Unit) {
    val parts = remember(at, volume) { generateSequence(at) { if (it == volume?.root) null else it.parentFile }.toList().reversed() }
    val dim = fileRole(KakoSlot.NOTE); val ink = fileRole(KakoSlot.DIALOG_TEXT)
    val type by rememberUpdatedState(onType)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(BOX).border(1.25.dp, frame, BOX).pointerInput(Unit) { detectTapGestures(onLongPress = { type() }) }, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.combinedClickable(onClickLabel = stringResource(R.string.kako_files_places), role = Role.Button, onLongClick = onType, onClick = onPlaces).padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Folder, null, tint = directory, modifier = Modifier.size(22.dp))
            val alone = parts.size == 1
            Text(volume?.label ?: "/", color = if (alone) ink else dim, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (alone) FontWeight.Bold else null, modifier = Modifier.widthIn(max = 180.dp).padding(start = 8.dp, top = 10.dp, bottom = 10.dp))
            Icon(Icons.Rounded.ArrowDropDown, null, tint = dim, modifier = Modifier.size(20.dp))
        }
        val scroll = rememberScrollState()
        // the open directory is the end of the path, and the end is what is in sight
        LaunchedEffect(at, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
        Row(Modifier.weight(1f).horizontalScroll(scroll).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            parts.drop(1).forEach { dir ->
                val last = dir == at
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = dim, modifier = Modifier.size(18.dp))
                Text(
                    dir.name, color = if (last) ink else dim, fontSize = 15.sp, maxLines = 1, fontWeight = if (last) FontWeight.Bold else null,
                    modifier = Modifier.combinedClickable(role = Role.Button, onLongClick = onType) { if (!last) onGo(dir) }.padding(horizontal = 8.dp, vertical = 10.dp),
                )
            }
        }
    }
}

/** How full the storage at [root] is, in words and as a bar; in the warning's colour where less than a tenth is free. */
@Composable
private fun Room(root: File, again: Int) {
    val room by produceState(0L to 0L, root, again) { value = withContext(Dispatchers.IO) { root.totalSpace to root.usableSpace } }
    val (all, free) = room
    val low = all > 0 && free < all / 10
    val ink = fileRole(if (low) KakoSlot.SCHEME_WARNING else KakoSlot.PROGRESS)
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 8.dp)) {
        Row {
            Text(if (all > 0) stringResource(R.string.kako_files_used, KakoFiles.size(all - free), KakoFiles.size(all)) else " ", color = fileRole(KakoSlot.NOTE), fontSize = 12.sp, maxLines = 1, modifier = Modifier.weight(1f))
            Text(if (all > 0) stringResource(R.string.kako_files_free, KakoFiles.size(free)) else " ", color = if (low) ink else fileRole(KakoSlot.NOTE), fontSize = 12.sp, maxLines = 1)
        }
        val bar = RoundedCornerShape(50)
        Box(Modifier.fillMaxWidth().padding(top = 2.dp).height(4.dp).clip(bar).background(fileRole(KakoSlot.SLIDER_INACTIVE).copy(alpha = 0.5f))) {
            if (all > 0) Box(Modifier.fillMaxWidth(((all - free).toFloat() / all).coerceIn(0f, 1f)).height(4.dp).clip(bar).background(ink))
        }
    }
}

/** What a row of the list holds: the heading of a directory with how much was found in it, or entries side by side. */
private class Line(val dir: String?, val count: Int, val entries: List<KakoFiles.Entry>)

/**
 * What lies in the directory [at] — or, by directory, what was found in it and below —, in the [look] chosen, with the grip
 * of a list that does not fit. [here] is what the open directory is called.
 */
@Composable
private fun BoxScope.Entries(at: File, groups: List<Pair<String?, List<KakoFiles.Entry>>>, here: String, look: KakoFiles.Look, width: Dp, tall: Dp, wide: Boolean, stand: (KakoFiles.Entry) -> Stand) {
    val columns = when (look) {
        KakoFiles.Look.COLUMNS -> (width / 300.dp).toInt()
        KakoFiles.Look.LIST, KakoFiles.Look.COMPACT -> 1
        KakoFiles.Look.TILES -> (width / 104.dp).toInt()
        KakoFiles.Look.LARGE -> (width / 168.dp).toInt()
    }.coerceAtLeast(1)
    val tiles = look == KakoFiles.Look.TILES || look == KakoFiles.Look.LARGE
    // the rows of a table: the entries side by side are as high as the highest, so that the line under them runs straight
    val rows = remember(groups, columns) { groups.flatMap { (dir, of) -> (if (dir == null) emptyList() else listOf(Line(dir, of.size, emptyList()))) + of.chunked(columns).map { Line(null, 0, it) } } }
    val state = rememberLazyListState()
    LazyColumn(Modifier.fillMaxSize(), state, contentPadding = PaddingValues(top = if (tiles) 2.dp else 0.dp, bottom = 8.dp)) {
        items(rows, key = { it.dir?.let { d -> "\n$d" } ?: it.entries.first().path }, contentType = { it.dir != null }) { line ->
            val row = line.entries
            if (line.dir != null) Row(Modifier.fillMaxWidth().lined(beside = false).padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Folder, null, tint = fileRole(KakoSlot.FILE_DIRECTORY), modifier = Modifier.size(20.dp))
                Text(if (line.dir.isEmpty()) here else "/ " + line.dir.replace("/", " / "), color = fileRole(KakoSlot.LIST_TEXT), fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.StartEllipsis, modifier = Modifier.weight(1f, fill = false).padding(start = 10.dp).semantics { heading() })
                Text(line.count.toString(), color = fileRole(KakoSlot.NOTE), fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
            } else Row(if (columns > 1 && !tiles) Modifier.fillMaxWidth().height(IntrinsicSize.Min) else Modifier.fillMaxWidth()) {
                row.forEachIndexed { i, e ->
                    val place = Modifier.weight(1f); val lined = place.then(if (columns > 1) Modifier.fillMaxHeight() else Modifier).lined(beside = i < columns - 1)
                    when {
                        tiles -> FileTile(at, e, stand(e), large = look == KakoFiles.Look.LARGE, place)
                        look == KakoFiles.Look.COMPACT -> FileLine(e, stand(e), wide, lined)
                        else -> FileRow(e, stand(e), lined)
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Grip(state, tall)
}

/** The thin line between two entries: under each, and beside it where another column follows. */
@Composable
private fun Modifier.lined(beside: Boolean): Modifier {
    val line = fileRole(KakoSlot.FILE_ROW_LINE)
    return drawBehind {
        val thick = 1.dp.toPx()
        drawLine(line, Offset(0f, size.height - thick / 2), Offset(size.width, size.height - thick / 2), thick)
        if (beside) drawLine(line, Offset(size.width - thick / 2, 0f), Offset(size.width - thick / 2, size.height), thick)
    }
}

/** The mark of an entry and its tap. */
@Composable
private fun Modifier.standing(s: Stand, mark: Dp): Modifier =
    clip(MARK).then(if (s.marked) Modifier.border(mark, fileRole(KakoSlot.FILE_MARK), MARK) else Modifier)
        .then(s.tap?.let { Modifier.clickable(role = Role.Button, onClick = it).semantics { selected = s.marked } } ?: Modifier)

@Composable
private fun ink(s: Stand): Color = fileRole(if (s.bright) KakoSlot.LIST_TEXT else KakoSlot.FILE_BACK)

@Composable
private fun EntryIcon(e: KakoFiles.Entry, s: Stand, modifier: Modifier) =
    Icon(if (e.directory) Icons.Rounded.Folder else fileIcon(e.name), null, tint = if (e.directory) fileRole(KakoSlot.FILE_DIRECTORY) else ink(s), modifier = modifier)

/** When an entry was changed, the same in every language. */
private fun stamp(e: KakoFiles.Entry): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(Date(e.changed))

@Composable
private fun FileRow(e: KakoFiles.Entry, s: Stand, modifier: Modifier) {
    Row(modifier.padding(horizontal = 4.dp).standing(s, 3.dp).padding(horizontal = 10.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        EntryIcon(e, s, Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(e.name, color = ink(s), fontSize = 16.sp, lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val about = remember(e) { if (e.directory) stamp(e) else stamp(e) + " · " + KakoFiles.size(e.size) }
            Text(about, color = fileRole(KakoSlot.LIST_SECONDARY), fontSize = 13.sp, lineHeight = 15.sp, maxLines = 1)
        }
    }
}

/** The compact look: one line an entry, its name cut in the middle. The mark is thinner: at 3 dp it would cut the letters' tails. */
@Composable
private fun FileLine(e: KakoFiles.Entry, s: Stand, wide: Boolean, modifier: Modifier) {
    Row(modifier.padding(horizontal = 4.dp).standing(s, 2.dp).padding(horizontal = 8.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        EntryIcon(e, s, Modifier.size(16.dp))
        Text(e.name, color = ink(s), fontSize = 14.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f).padding(start = 8.dp))
        val about = remember(e, wide) { listOfNotNull(if (wide) stamp(e) else null, if (e.directory) null else KakoFiles.size(e.size)).joinToString(" · ") }
        if (about.isNotEmpty()) Text(about, color = fileRole(KakoSlot.LIST_SECONDARY), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
    }
}

/** A tile: the picture of a file that has one, else its icon as large as a picture would be, and the name under it. */
@Composable
private fun FileTile(at: File, e: KakoFiles.Entry, s: Stand, large: Boolean, modifier: Modifier) {
    val picture = if (e.directory) null else rememberFilePicture(File(at, e.path), e)
    Column(modifier.padding(1.dp).standing(s, 3.dp).padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().aspectRatio(if (large) 4f / 3f else 5f / 4f).clip(RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = if (s.bright) 1f else 0.45f)
            // an icon is drawn with a margin inside its square: it is enlarged by that margin
            else EntryIcon(e, s, Modifier.fillMaxSize().scale(if (e.directory) 1.5f else 1.2f))
        }
        Text(e.name, color = ink(s), fontSize = 13.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.dp))
        if (large) Text(if (e.directory) stamp(e) else KakoFiles.size(e.size), color = fileRole(KakoSlot.LIST_SECONDARY), fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1)
    }
}

/**
 * The grip of a list that does not fit, on a thin line at its right edge. Only the grip is dragged; every other touch goes to
 * the list. While it is held it follows the finger, and the list follows it.
 */
@Composable
private fun BoxScope.Grip(state: LazyListState, tall: Dp) {
    val more by remember(state) { derivedStateOf { (state.layoutInfo.totalItemsCount - state.layoutInfo.visibleItemsInfo.size).coerceAtLeast(0) } }
    if (more == 0) return
    val part by remember(state) {
        derivedStateOf {
            val first = state.layoutInfo.visibleItemsInfo.firstOrNull()
            when {
                !state.canScrollForward -> 1f
                first == null || first.size == 0 -> 0f
                else -> ((first.index - first.offset.toFloat() / first.size) / more.coerceAtLeast(1)).coerceIn(0f, 1f)
            }
        }
    }
    val scope = rememberCoroutineScope()
    val grip = minOf(72.dp, tall / 3); val way = tall - grip
    var held by remember { mutableStateOf(false) }
    var pulled by remember { mutableFloatStateOf(0f) }
    val top = way * (if (held) pulled else part)
    val ink = fileRole(KakoSlot.FILE_GRIP)
    Box(Modifier.align(Alignment.TopEnd).padding(end = 2.5.dp).width(1.25.dp).height(tall).background(fileRole(KakoSlot.LIST_DIVIDER)))
    Box(Modifier.align(Alignment.TopEnd).offset(y = top).size(if (held) 8.dp else 6.dp, grip).background(ink, CircleShape))
    // keyed by the height alone: how many entries are in sight changes while the list runs, and must not end the drag
    Box(Modifier.align(Alignment.TopEnd).offset(y = top - 10.dp).size(20.dp, grip + 20.dp).semantics { testTag = "grip" }.pointerInput(state, tall) {
        val reach = way.toPx().coerceAtLeast(1f)
        detectVerticalDragGestures(onDragStart = { pulled = part; held = true }, onDragEnd = { held = false }, onDragCancel = { held = false }) { change, moved ->
            change.consume()
            pulled = (pulled + moved / reach).coerceIn(0f, 1f)
            val to = pulled * more; val size = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0
            // at the very end the last entry is laid bare whole
            scope.launch { if (pulled >= 1f) state.scrollToItem(state.layoutInfo.totalItemsCount - 1) else state.scrollToItem(to.toInt(), ((to - to.toInt()) * size).toInt()) }
        }
    })
}

/** The name of the file that is saved; its frame is heavier while it is written in. The keyboard comes with a tap on it. */
@Composable
private fun NameField(value: String, onChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp); val label = stringResource(R.string.kako_files_name)
    Row(Modifier.fillMaxWidth().border(if (focused) 2.dp else 1.25.dp, fileRole(KakoSlot.FIELD_FRAME), shape).padding(horizontal = 12.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(fileIcon(value), null, tint = fileRole(KakoSlot.FILE_NAME), modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value, { onChange(it.replace('\n', ' ').take(400)) }, Modifier.weight(1f).padding(vertical = 11.dp).onFocusChanged { focused = it.isFocused }.semantics { contentDescription = label }, maxLines = 3,
            textStyle = TextStyle(fontFamily = LocalTextStyle.current.fontFamily, color = fileRole(KakoSlot.FIELD_TEXT), fontSize = 17.sp), cursorBrush = SolidColor(fileRole(KakoSlot.TEXT_CURSOR)),
        )
    }
}

/** Asks for the name of a new directory in [at], makes it, and hands it over. */
@Composable
private fun NewDirectory(at: File, onDismiss: () -> Unit, onMade: (File) -> Unit) {
    var name by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    FileSubDialog(
        onDismiss = onDismiss, title = stringResource(R.string.kako_files_new_directory), icon = Icons.Rounded.CreateNewFolder, iconTint = fileRole(KakoSlot.FILE_DIRECTORY),
        buttons = {
            FilePill(stringResource(android.R.string.cancel), onClick = onDismiss)
            FilePill(stringResource(R.string.kako_files_make), main = true, enabled = name.isNotBlank()) {
                val clean = name.trim()
                val dir = File(at, clean)
                if (clean != "." && clean != ".." && '/' !in clean && runCatching { dir.mkdir() }.getOrDefault(false)) onMade(dir) else failed = true
            }
        },
    ) {
        FileTextField(name, { name = it; failed = false }, singleLine = true, hint = stringResource(R.string.kako_files_directory_name))
        if (failed) Text(stringResource(R.string.kako_files_make_failed), color = fileRole(KakoSlot.TEXT_ERROR), fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Asks for a path, typed or pasted, and hands over the directory there, or the one a file lies in. */
@Composable
private fun TypePath(at: File, onDismiss: () -> Unit, onGo: (File) -> Unit) {
    var text by remember { mutableStateOf(at.path) }
    var failed by remember { mutableStateOf(false) }
    FileSubDialog(
        onDismiss = onDismiss, wide = true, title = stringResource(R.string.kako_files_go_path), icon = Icons.Rounded.Keyboard, iconTint = fileRole(KakoSlot.FILE_TOOL),
        buttons = {
            FilePill(stringResource(android.R.string.cancel), onClick = onDismiss)
            FilePill(stringResource(R.string.kako_files_go), main = true, enabled = text.isNotBlank()) {
                val there = KakoFiles.typed(text)
                val dir = there?.takeIf { it.isDirectory } ?: there?.takeIf { it.isFile }?.parentFile
                if (dir != null) onGo(dir) else failed = true
            }
        },
    ) {
        FileTextField(text, { text = it.replace('\n', ' '); failed = false }, singleLine = true, hint = stringResource(R.string.kako_files_path))
        if (failed) Text(stringResource(R.string.kako_files_no_path), color = fileRole(KakoSlot.TEXT_ERROR), fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
    }
}
