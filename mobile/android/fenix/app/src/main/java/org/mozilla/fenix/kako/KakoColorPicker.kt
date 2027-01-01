/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import android.content.ContextWrapper
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.mozilla.fenix.R
import org.mozilla.fenix.theme.FirefoxTheme
import java.util.Locale
import kotlin.math.roundToInt

// The colour picker of the house (白い熊, 2026-12-31): a live preview, swatches, RGB sliders and the
// colour as a number. The UI page and the editor of the share pills ask with it. After 白い熊 空中線
// (sk/SkPickers.kt).

private const val OPAQUE = 0xFF000000.toInt()
private const val RGB = 0xFFFFFF
private const val CHANNEL = 0xFF
private const val RED = 16
private const val GREEN = 8
private const val ALPHA = 24
private const val HEX = 16
private const val RGB_DIGITS = 6
private const val ARGB_DIGITS = 8

// The swatches offered to pick from are data, not the colour of anything: they are what a role can be
// set to, and stay literal.
private val PRESETS = listOf(
    0xFF000000, 0xFF101010, 0xFF202020, 0xFF404040, 0xFF808080, 0xFFFFFFFF,
    0xFFFFFF00, 0xFFFFD600, 0xFFFFC107, 0xFFFF9800, 0xFFFF5722, 0xFFF44336,
    0xFFE91E63, 0xFF9C27B0, 0xFF673AB7, 0xFF3F51B5, 0xFF2196F3, 0xFF03A9F4,
    0xFF00BCD4, 0xFF009688, 0xFF4CAF50, 0xFF8BC34A, 0xFFCDDC39, 0xFF795548,
).map { it.toInt() }

/**
 * The picker for the colour of [slot], for a screen that is made of Views. "Back to the default" is
 * there for a role that carries a colour of its own.
 */
class KakoColorPickerDialog(
    private val context: Context,
    private val slot: KakoSlot,
    private val onPicked: (Int?) -> Unit,
) {
    fun show() {
        val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<ComponentActivity>().firstOrNull() ?: return
        // The dialog has a window of its own; this view is only the place it is composed from.
        val host = ComposeView(activity)
        fun close() = (host.parent as? ViewGroup)?.removeView(host)
        host.setContent {
            FirefoxTheme {
                KakoColorPicker(
                    title = stringResource(slot.labelRes),
                    start = remember { KakoTheme.color(context, slot) },
                    onInherit = if (remember { KakoTheme.isOverridden(context, slot) }) {
                        {
                            close()
                            onPicked(null)
                        }
                    } else {
                        null
                    },
                    onCancel = { close() },
                ) {
                    close()
                    onPicked(it)
                }
            }
        }
        activity.addContentView(host, ViewGroup.LayoutParams(0, 0))
    }
}

/**
 * Asks for a colour, beginning with [start]. At the top the [preview], which follows every movement and
 * stays in sight; then the [swatches], the sliders — red, green, blue and, with [alpha], how solid it
 * is — and the colour as a number. All of them follow each other. Cancel changes nothing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
@Suppress("LongParameterList")
internal fun KakoColorPicker(
    title: String,
    start: Int,
    alpha: Boolean = true,
    swatches: List<Int> = PRESETS,
    preview: @Composable (Int) -> Unit = { ColorSample(it) },
    onInherit: (() -> Unit)? = null,
    onCancel: () -> Unit,
    onPicked: (Int) -> Unit,
) {
    var argb by remember { mutableIntStateOf(start) }
    fun with(value: Int, at: Int) {
        argb = (argb and (CHANNEL shl at).inv()) or (value shl at)
    }
    FileSubDialog(
        onDismiss = onCancel,
        title = title,
        icon = Icons.Rounded.Palette,
        iconTint = fileRole(KakoSlot.DIALOG_TITLE),
        wide = true,
        pinned = {
            preview(argb)
            Spacer(Modifier.height(12.dp))
        },
        buttons = {
            if (onInherit != null) FilePill(stringResource(R.string.kako_color_inherit), onClick = onInherit)
            FilePill(stringResource(android.R.string.cancel), onClick = onCancel)
            FilePill(stringResource(android.R.string.ok), main = true) { onPicked(argb) }
        },
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            swatches.forEach { each -> Swatch(each, each == argb) { argb = each } }
        }
        Spacer(Modifier.height(8.dp))
        Channel(stringResource(R.string.kako_color_red), (argb ushr RED) and CHANNEL) { with(it, RED) }
        Channel(stringResource(R.string.kako_color_green), (argb ushr GREEN) and CHANNEL) { with(it, GREEN) }
        Channel(stringResource(R.string.kako_color_blue), argb and CHANNEL) { with(it, 0) }
        if (alpha) Channel(stringResource(R.string.kako_color_alpha), (argb ushr ALPHA) and CHANNEL) { with(it, ALPHA) }
        Spacer(Modifier.height(8.dp))
        HexField(argb, alpha) { argb = it }
    }
}

/** The colour written as #RRGGBB, or with [alpha] as #AARRGGBB. */
internal fun kakoHex(argb: Int, alpha: Boolean): String =
    if (alpha) String.format(Locale.ROOT, "#%08X", argb) else String.format(Locale.ROOT, "#%06X", argb and RGB)

/** What [text] says, #RRGGBB or with [alpha] also #AARRGGBB; null while it is not a colour. */
private fun readHex(text: String, alpha: Boolean): Int? {
    val digits = text.trim().removePrefix("#")
    if (digits.any { it !in '0'..'9' && it.lowercaseChar() !in 'a'..'f' }) return null
    return when (digits.length) {
        RGB_DIGITS -> digits.toLong(HEX).toInt() or OPAQUE
        ARGB_DIGITS -> if (alpha) digits.toLong(HEX).toInt() else null
        else -> null
    }
}

/** What is being typed stays as it is, and counts as soon as it is a colour; any other change is written into it. */
@Composable
private fun HexField(argb: Int, alpha: Boolean, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(kakoHex(argb, alpha)) }
    LaunchedEffect(argb) { if (readHex(text, alpha) != argb) text = kakoHex(argb, alpha) }
    FileTextField(
        text,
        { typed ->
            text = typed.trim().take(ARGB_DIGITS + 1)
            readHex(text, alpha)?.let(onChange)
        },
        singleLine = true,
        hint = if (alpha) "#AARRGGBB" else "#RRGGBB",
    )
}

@Composable
private fun Channel(name: String, value: Int, onChange: (Int) -> Unit) {
    val ink = fileRole(KakoSlot.DIALOG_TEXT)
    val active = fileRole(KakoSlot.SLIDER_ACTIVE)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = ink, fontSize = 13.sp, maxLines = 1, modifier = Modifier.width(64.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, CHANNEL)) },
            valueRange = 0f..CHANNEL.toFloat(),
            colors = SliderDefaults.colors(thumbColor = active, activeTrackColor = active, inactiveTrackColor = fileRole(KakoSlot.SLIDER_INACTIVE)),
            modifier = Modifier.weight(1f).height(34.dp).semantics { contentDescription = name },
        )
        Text("$value", color = ink, fontSize = 13.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.width(36.dp).padding(start = 6.dp))
    }
}

/** The colour as a ground, as a frame and as text, on the app's ground. */
@Composable
private fun ColorSample(argb: Int) {
    val shape = RoundedCornerShape(12.dp)
    val small = RoundedCornerShape(8.dp)
    val color = Color(argb)
    Row(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(fileRole(KakoSlot.BACKGROUND))
            .border(1.25.dp, fileRole(KakoSlot.DIALOG_BORDER), shape)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(56.dp, 40.dp).clip(small).background(color))
        Box(Modifier.size(56.dp, 40.dp).border(3.dp, color, small))
        Column {
            Text(stringResource(R.string.kako_color_sample), color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(kakoHex(argb, alpha = true), color = color, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        }
    }
}

/** One colour to take; the one in use has a ring around it with the ground between. */
@Composable
private fun Swatch(argb: Int, chosen: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp)
            .clip(CircleShape)
            .then(if (chosen) Modifier.border(3.dp, fileRole(KakoSlot.ACCENT), CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = kakoHex(argb, alpha = false) },
    ) {
        Box(
            Modifier.fillMaxSize()
                .padding(if (chosen) 5.dp else 0.dp)
                .background(Color(argb), CircleShape)
                .border(1.dp, fileRole(KakoSlot.SHARE_TILE), CircleShape),
        )
    }
}
