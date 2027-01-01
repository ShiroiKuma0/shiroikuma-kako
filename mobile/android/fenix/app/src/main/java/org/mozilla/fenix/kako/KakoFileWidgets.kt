/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// The few parts the file dialog is built from: its pills, the small dialogs over it, their text field.

/** The present colour of [slot]. */
@Composable
internal fun fileRole(slot: KakoSlot): Color {
    // Read so that a colour changed on the UI page repaints at once.
    KakoTheme.revision.intValue
    return Color(KakoTheme.color(LocalContext.current, slot))
}

internal fun filePillShape(): Shape = CircleShape

/** The frame of a pill: 3 dp for the main action, 1.25 dp for every other. */
internal fun Modifier.filePillFrame(main: Boolean, color: Color, shape: Shape = filePillShape()): Modifier =
    border(if (main) 3.dp else 1.25.dp, color, shape)

/** An outlined pill, never filled; the [main] one has the thick frame and bold text. A [picture] stands in the place of the [icon]. */
@Composable
@Suppress("LongParameterList")
internal fun FilePill(
    label: String,
    main: Boolean = false,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    destructive: Boolean = false,
    enabled: Boolean = true,
    textSize: TextUnit = 16.sp,
    picture: Painter? = null,
    opens: Boolean = false,
    onClick: () -> Unit,
) {
    val ink = fileRole(if (destructive) KakoSlot.BUTTON_DELETE else if (main) KakoSlot.BUTTON_MAIN_TEXT else KakoSlot.BUTTON_TEXT)
    val frame = fileRole(if (destructive) KakoSlot.BUTTON_DELETE else if (main) KakoSlot.BUTTON_MAIN_BORDER else KakoSlot.BUTTON_BORDER)
    Row(
        Modifier.alpha(if (enabled) 1f else KakoTheme.DISABLED_ALPHA)
            .clip(filePillShape())
            .background(fileRole(KakoSlot.BUTTON_BACKGROUND))
            .filePillFrame(main, frame)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // As large as the line of the label is high.
        val size = with(LocalDensity.current) { (textSize * ICON_TO_TEXT).toDp() }
        if (picture != null) {
            Image(picture, null, Modifier.size(size))
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, null, tint = iconTint ?: ink, modifier = Modifier.size(size))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, color = ink, fontSize = textSize, fontWeight = if (main) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        if (opens) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = ink, modifier = Modifier.size(size))
    }
}

private const val ICON_TO_TEXT = 1.3f

/** A small dialog over the file dialog: title with icon, [content], the pills. One that [warns] has a red frame and title; [head] stands in
 * the place of the icon, [pinned] over the content and stays. Without [scrolls] the content scrolls by itself, a long list, and takes the whole height. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("LongParameterList")
internal fun FileSubDialog(
    onDismiss: () -> Unit,
    title: String,
    icon: ImageVector,
    iconTint: Color,
    wide: Boolean = false,
    warns: Boolean = false,
    head: (@Composable () -> Unit)? = null,
    scrolls: Boolean = true,
    pinned: (@Composable () -> Unit)? = null,
    buttons: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = !wide)) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            Modifier.then(if (wide) Modifier.padding(horizontal = 16.dp).widthIn(max = if (scrolls) 560.dp else 900.dp) else Modifier)
                .fillMaxWidth()
                .clip(shape)
                .background(fileRole(KakoSlot.DIALOG_BACKGROUND))
                .border(3.dp, fileRole(if (warns) KakoSlot.TEXT_ERROR else KakoSlot.DIALOG_BORDER), shape)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (head != null) head() else Icon(icon, null, tint = iconTint, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    color = fileRole(if (warns) KakoSlot.TEXT_ERROR else KakoSlot.DIALOG_TITLE),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
            CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(color = fileRole(KakoSlot.DIALOG_TEXT))) {
                pinned?.invoke()
                Column(Modifier.weight(1f, fill = !scrolls).then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)) { content() }
            }
            Spacer(Modifier.height(16.dp))
            // Pills wrap under each other when a translation makes them too wide for one line.
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                buttons()
            }
        }
    }
}

@Composable
internal fun FileTextField(value: String, onChange: (String) -> Unit, singleLine: Boolean = false, hint: String = "") {
    Box(
        Modifier.fillMaxWidth()
            .border(1.25.dp, fileRole(KakoSlot.FIELD_FRAME), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (value.isEmpty() && hint.isNotEmpty()) Text(hint, color = fileRole(KakoSlot.FIELD_HINT), fontSize = 16.sp)
        BasicTextField(
            value,
            onChange,
            Modifier.fillMaxWidth(),
            singleLine = singleLine,
            textStyle = TextStyle(fontFamily = LocalTextStyle.current.fontFamily, color = fileRole(KakoSlot.FIELD_TEXT), fontSize = 16.sp),
            cursorBrush = SolidColor(fileRole(KakoSlot.TEXT_CURSOR)),
        )
    }
}
