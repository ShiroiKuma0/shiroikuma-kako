/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mozilla.components.compose.base.fork.ForkSwitch
import mozilla.components.compose.base.theme.ForkSwitchStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mozilla.fenix.R

/**
 * The editor of a pill of the share dialog — an app, a direct target, something the browser does:
 * "Edit…" in the menu of a long press. The form was chosen by 白い熊 on 2026-12-31 and is the same in
 * every sister app (the theme's "The editor of a share pill"): everything open, nothing behind a
 * further tap. After 白い熊 空中線 (sk/SkShareEditor.kt).
 *
 * It opens by itself, on a target that [isNew], when the app that was asked for a destination says that
 * it is a protected one. Nothing is written before Save; Cancel keeps nothing.
 *
 * @param onPicking Another screen opens to have the destination or a picture chosen, and the dialog stays.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod")
internal fun KakoShareEditor(of: KakoShareTarget, isNew: Boolean, onPicking: () -> Unit, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val before = remember { if (isNew) null else KakoShareLinks.edits(context)[of.key] }
    var target by remember { mutableStateOf(of) }
    // Only a protected destination is edited before it is kept.
    var warned by remember { mutableStateOf(isNew) }
    var name by remember { mutableStateOf(of.shownName(before)) }
    var icon by remember { mutableStateOf(before?.icon) }
    var picture by remember { mutableStateOf(before?.picture) }
    var color by remember { mutableStateOf(before?.color) }
    var frame by remember { mutableStateOf(before?.frame == true) }
    var text by remember { mutableStateOf(before?.text == true) }
    var coloring by remember { mutableStateOf(false) }
    var listing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val unnamed = stringResource(R.string.kako_share_unnamed)
    val exists = stringResource(R.string.kako_share_exists)
    val gone = stringResource(R.string.kako_share_app_gone)
    val unread = stringResource(R.string.kako_share_picture_unread)

    // Only what differs from the pill as it is by itself.
    val edit = KakoShareEdit(
        name = name.trim().takeIf { it.isNotEmpty() && it != target.label },
        icon = icon,
        picture = picture,
        color = color,
        frame = color != null && frame,
        text = color != null && text,
    ).takeIf { it.changed }

    val choose = rememberLauncherForActivityResult(KakoShareLinks.Pick()) { picked ->
        val old = target.link
        if (picked != null && old != null) {
            val link = KakoShareLinks.Link(old.app, picked.destination, picked.label ?: unnamed, picked.picture)
            if (link.key != of.key && KakoShareLinks.links(context).any { it.key == link.key }) {
                KakoHints.toast(context, exists)
            } else {
                // A name of one's own stays, the name of the old destination does not.
                if (edit?.name == null) name = link.name
                target = KakoShareTarget(link.key, link.name, target.icon, link = link)
                warned = picked.guarded
            }
        }
    }

    fun take(make: () -> KakoSharePicture?) {
        scope.launch {
            val made = withContext(Dispatchers.IO) { make() }
            if (made == null) {
                KakoHints.toast(context, unread)
            } else {
                picture = made
                icon = null
            }
        }
    }
    val choosePicture = rememberLauncherForActivityResult(
        remember { KakoFileContract(ActivityResultContracts.GetContent(), R.string.kako_files_for_share_icon) },
    ) { uri -> if (uri != null) take { KakoShareIcons.ofFile(context, uri) } }

    fun save() {
        val link = target.link
        if (link == null) {
            KakoShareLinks.setEdit(context, target.key, edit)
        } else if (!KakoShareLinks.save(context, if (isNew) null else of.key, link, edit)) {
            KakoHints.toast(context, exists)
            return
        }
        onSaved()
    }

    val glyphColor = target.glyphColor()
    if (coloring) {
        KakoColorPicker(
            title = stringResource(R.string.kako_share_color),
            start = color ?: glyphColor.toArgb(),
            alpha = false,
            swatches = KAKO_SHARE_COLORS,
            // The pill itself, as it will look with the two switches.
            preview = { KakoSharePreview(target, KakoShareEdit(edit?.name, icon, picture, it, frame, text)) },
            onCancel = { coloring = false },
        ) {
            color = it
            coloring = false
        }
    }
    if (listing) {
        KakoAppIconDialog(onDismiss = { listing = false }) { id ->
            listing = false
            take { KakoShareIcons.ofApp(context, id) }
        }
    }
    FileSubDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.kako_share_editor),
        icon = Icons.Rounded.Edit,
        iconTint = fileRole(KakoSlot.DIALOG_TITLE),
        wide = true,
        buttons = {
            Foot(
                reset = if (edit == null) {
                    null
                } else {
                    {
                        name = target.label
                        icon = null
                        picture = null
                        color = null
                        frame = false
                        text = false
                    }
                },
                save = stringResource(if (isNew) R.string.kako_share_editor_add else R.string.kako_files_save),
                onCancel = onDismiss,
                onSave = ::save,
            )
        },
    ) {
        if (warned) Caution()
        // The pill as it will be.
        KakoSharePreview(target, edit)

        target.link?.let { link ->
            Caption(R.string.kako_share_send_to)
            SendTo(target, link) {
                onPicking()
                runCatching { choose.launch(link.app to link.destination) }.onFailure { KakoHints.toast(context, gone) }
            }
        }

        Caption(R.string.kako_share_name)
        FileTextField(name, { name = it }, singleLine = true, hint = target.label)

        Caption(R.string.kako_share_icon)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            fun wear(key: String?) {
                icon = key
                picture = null
            }
            Tile(icon == null && picture == null, target.label, { wear(null) }) { KakoShareOwnIcon(target, Modifier.fillMaxSize(), color) }
            KAKO_SHARE_GLYPHS.entries.forEachIndexed { at, (key, glyph) ->
                Tile(icon == key && picture == null, stringResource(R.string.kako_share_icon_number, at + 1), { wear(key) }) { Icon(glyph, null, tint = color?.let { Color(it) } ?: glyphColor, modifier = Modifier.fillMaxSize()) }
            }
        }

        // Any app's icon, any picture: the one in use shows it, and then no tile above is marked.
        FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val ofApp = picture?.takeIf { it.ofApp }
            val ofFile = picture?.takeIf { !it.ofApp }
            FilePill(
                stringResource(R.string.kako_share_app_icon),
                main = ofApp != null,
                icon = Icons.Rounded.Apps,
                iconTint = fileRole(KakoSlot.FOUND_APPS),
                textSize = 15.sp,
                picture = ofApp?.image,
                opens = true,
            ) { listing = true }
            FilePill(
                stringResource(R.string.kako_share_picture),
                main = ofFile != null,
                icon = Icons.Rounded.Image,
                iconTint = fileRole(KakoSlot.FOUND_PICTURES),
                textSize = 15.sp,
                picture = ofFile?.image,
                opens = true,
            ) {
                onPicking()
                runCatching { choosePicture.launch("image/*") }.onFailure { KakoHints.toast(context, unread) }
            }
        }

        Caption(R.string.kako_share_color)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            // First the colours the icon has by itself: those of a picture, or the one of a glyph.
            OwnColors(color == null, if (picture != null || icon == null && target.own == null) null else glyphColor) { color = null }
            KAKO_SHARE_COLORS.forEach { each -> Swatch(each, color == each) { color = each } }
            // Last any other colour; it shows the one in use when that is none of the swatches.
            val other = color?.takeIf { it !in KAKO_SHARE_COLORS }
            Swatch(other, other != null, "…") { coloring = true }
        }

        Spacer(Modifier.height(8.dp))
        Toggle(R.string.kako_share_color_frame, frame, color != null) { frame = it }
        Toggle(R.string.kako_share_color_text, text, color != null) { text = it }
    }
}

@Composable
private fun Caption(label: Int) = Text(stringResource(label), color = fileRole(KakoSlot.NOTE), fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))

/** Said when the destination is chosen, not at later edits. */
@Composable
private fun Caution() {
    val ink = fileRole(KakoSlot.SHARE_CAUTION)
    Row(
        Modifier.fillMaxWidth().border(1.25.dp, ink, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Lock, null, tint = ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.kako_share_protected), color = ink, fontSize = 14.sp)
    }
    Spacer(Modifier.height(8.dp))
}

/** The destination, and the way back to the chooser of its app. */
@Composable
private fun SendTo(target: KakoShareTarget, link: KakoShareLinks.Link, onClick: () -> Unit) {
    val ink = fileRole(KakoSlot.BUTTON_TEXT)
    Row(
        Modifier.fillMaxWidth()
            .clip(filePillShape())
            .background(fileRole(KakoSlot.BUTTON_BACKGROUND))
            .filePillFrame(false, fileRole(KakoSlot.BUTTON_BORDER))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (target.icon != null) Image(target.icon, null, Modifier.size(22.dp)) else Icon(Icons.Rounded.Share, null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(link.name, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink, modifier = Modifier.padding(start = 8.dp).size(20.dp))
    }
}

/** One icon to choose; the chosen one has the thick frame. */
@Composable
private fun Tile(chosen: Boolean, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier.size(44.dp)
            .clip(shape)
            .border(if (chosen) 3.dp else 1.dp, fileRole(if (chosen) KakoSlot.ACCENT else KakoSlot.SHARE_TILE), shape)
            .selectable(chosen, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(9.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** "Own colours", with the [one] colour the icon has, or null: those of a picture. */
@Composable
private fun OwnColors(chosen: Boolean, one: Color?, onClick: () -> Unit) {
    Row(
        Modifier.clip(filePillShape())
            .filePillFrame(chosen, fileRole(if (chosen) KakoSlot.ACCENT else KakoSlot.BUTTON_BORDER))
            .selectable(chosen, role = Role.RadioButton, onClick = onClick)
            .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val many = listOf(KakoSlot.SECTION_FLASH, KakoSlot.SECTION_REACH, KakoSlot.SECTION_WORDS, KakoSlot.SECTION_FRAME).map { fileRole(it) }
        Box(Modifier.size(34.dp).background(if (one == null) Brush.linearGradient(many) else SolidColor(one), CircleShape).border(1.dp, fileRole(KakoSlot.SHARE_TILE), CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.kako_share_own_colors), color = fileRole(KakoSlot.DIALOG_TEXT), fontSize = 14.sp, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
    }
}

/** One colour to choose; the chosen one has a ring around it with the ground between, so that yellow shows it too. */
@Composable
private fun Swatch(argb: Int?, chosen: Boolean, sign: String? = null, onClick: () -> Unit) {
    val label = if (sign != null || argb == null) stringResource(R.string.kako_share_color_other) else kakoHex(argb, alpha = false)
    Box(
        Modifier.size(34.dp)
            .clip(CircleShape)
            .then(if (chosen) Modifier.border(3.dp, fileRole(KakoSlot.ACCENT), CircleShape) else Modifier)
            .selectable(chosen, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize()
                .padding(if (chosen) 5.dp else 0.dp)
                .background(argb?.let { Color(it) } ?: Color.Transparent, CircleShape)
                .border(1.dp, fileRole(KakoSlot.SHARE_TILE), CircleShape),
        )
        // Over a colour of one's own the ring alone says it.
        if (sign != null && argb == null) Text(sign, color = fileRole(KakoSlot.DIALOG_TEXT), fontSize = 16.sp)
    }
}

/** What else the colour goes to; without one it has nothing to do and stands back. */
@Composable
private fun Toggle(label: Int, on: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .alpha(if (enabled) 1f else KakoTheme.DISABLED_ALPHA)
            .toggleable(on, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val style = ForkSwitchStyle(
            on = fileRole(KakoSlot.SWITCH_ON),
            onDot = fileRole(KakoSlot.SWITCH_ON_DOT),
            off = fileRole(KakoSlot.SWITCH_OFF),
            offDot = fileRole(KakoSlot.SWITCH_OFF_DOT),
        )
        ForkSwitch(on, null, style)
        Spacer(Modifier.width(12.dp))
        Text(stringResource(label), color = fileRole(KakoSlot.DIALOG_TEXT), fontSize = 16.sp, modifier = Modifier.weight(1f))
    }
}

/** Reset at the left where something was changed, the others at the right; Reset on a line of its own when it is too narrow. */
@Composable
private fun Foot(reset: (() -> Unit)?, save: String, onCancel: () -> Unit, onSave: () -> Unit) {
    Layout(
        content = {
            FilePill(stringResource(android.R.string.cancel), onClick = onCancel)
            FilePill(save, main = true, onClick = onSave)
            if (reset != null) FilePill(stringResource(R.string.kako_share_editor_reset), onClick = reset)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { parts, room ->
        val gap = 8.dp.roundToPx()
        val wide = room.maxWidth
        val (cancel, main) = parts.take(2).map { it.measure(Constraints(maxWidth = wide)) }
        val back = parts.getOrNull(2)?.measure(Constraints(maxWidth = wide))
        val stacked = back != null && back.width + gap + cancel.width + gap + main.width > wide
        val y = if (stacked) back.height + gap else 0
        layout(wide, y + maxOf(cancel.height, main.height, if (stacked) 0 else back?.height ?: 0)) {
            back?.placeRelative(0, 0)
            main.placeRelative(wide - main.width, y)
            cancel.placeRelative(wide - main.width - gap - cancel.width, y)
        }
    }
}
