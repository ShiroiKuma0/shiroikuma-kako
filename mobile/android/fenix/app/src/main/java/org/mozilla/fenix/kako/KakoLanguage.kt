/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import java.util.Locale
import mozilla.components.browser.state.action.SearchAction
import mozilla.components.support.locale.LocaleManager
import mozilla.components.support.locale.LocaleUseCases
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.nimbus.FxNimbus
import org.mozilla.fenix.settings.advanced.isDefaultLocaleSelected
import org.mozilla.fenix.utils.LocaleUtils

/**
 * The app's language, as the first section of the 白い熊 火狐 UI page sets it.
 *
 * There is one stored value and this is not a second one: the choice is read and written
 * through the same [LocaleManager] that upstream's own picker (Settings → Language) uses, so
 * the two always agree. That manager keeps the tag in the app's own preferences, wraps the
 * application context as well as every activity, and re-asserts the choice at each start — so
 * it survives a sideload update, and a notification or a reply to a sister app is in the chosen
 * language too.
 *
 * The list is the short one of [KakoLanguageTable], written once by `tools/kako/gen_languages.py`:
 * 日本語, English and the languages that have most of upstream's strings, one row per language.
 * The build declares the same list (`BuildConfig.SUPPORTED_LOCALE_ARRAY` is cut down to it), so
 * upstream's picker offers the same few. A language chosen earlier that is no longer listed
 * stays in force and is shown as the current row.
 */
object KakoLanguage {

    /** The stored choice, whether or not it is still listed; null follows the system. */
    private fun stored(context: Context): Locale? =
        if (LocaleManager.isDefaultLocaleSelected(context)) null else LocaleManager.getCurrentLocale(context)

    /** The current choice as the row shows it: the language's own name, or "System default". */
    fun currentLabel(context: Context): String =
        stored(context)?.let { ownName(it) } ?: context.getString(R.string.kako_language_system)

    /** One line of the picker: a language, or with a null [locale] "System default". */
    private class Line(val locale: Locale?, val country: String, val flag: Int) {
        val name: String = locale?.let { ownName(it) }.orEmpty()

        /** The country in the language itself; none for a language without a sensible country. */
        val region: String =
            if (locale == null || country.isEmpty()) {
                ""
            } else {
                Locale.Builder().setRegion(country).build().getDisplayCountry(locale)
            }

        /** The tag as shown: a language declared without a country shows its likely one. */
        val tag: String =
            when {
                locale == null -> ""
                locale.country.isEmpty() && country.isNotEmpty() -> "${locale.toLanguageTag()}-$country"
                else -> locale.toLanguageTag()
            }
    }

    private fun ownName(locale: Locale): String =
        LocaleUtils.getDisplayName(Locale.forLanguageTag(locale.language))
            .takeIf { it.isNotBlank() && !it.equals(locale.language, ignoreCase = true) }
            ?: LocaleUtils.getDisplayName(locale)

    private fun same(a: Locale?, b: Locale?): Boolean =
        if (a == null || b == null) a == b else a.toLanguageTag() == b.toLanguageTag()

    /**
     * The single-choice dialog. From top to bottom: the title with the globe; 日本語, then
     * English, as two full-width pills that never scroll — the current one thick, the other
     * thin; one framed box that scrolls by itself, with "System default" first and every other
     * listed language by its own name, as plain rows with hairlines between them and the
     * current one in a thick pill; Cancel. A pill or a row is, left to right: the selection
     * mark, the flag, the language's name in its own language with its country beneath, and the
     * tag, right-aligned in a column of its own. Choosing one applies it at once and closes the
     * dialog.
     */
    fun showPicker(activity: Activity) {
        val selected = stored(activity)
        val lines =
            KakoLanguageTable.entries.map { Line(Locale.forLanguageTag(it.tag), it.country, it.flag) }
        val pinned =
            KakoLanguageTable.pinned.mapNotNull { tag ->
                lines.firstOrNull { same(it.locale, Locale.forLanguageTag(tag)) }
            }
        val boxed = mutableListOf(Line(null, "", KakoLanguageTable.globe))
        boxed += lines.filter { it !in pinned }
        // A language chosen earlier that the list no longer holds: a row of its own, so that
        // what is in force is what is shown.
        if (selected != null && lines.none { same(it.locale, selected) }) {
            boxed += Line(selected, selected.country, KakoLanguageTable.globe)
        }
        val system = boxed.first()
        val rest = boxed.drop(1).sortedWith(compareBy({ it.name.lowercase(it.locale!!) }, { it.tag }))

        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val side = activity.kakoDp(SIDE_PAD_DP)
            setPadding(side, activity.kakoDp(ROW_GAP_DP), side, 0)
        }
        val dialog = AlertDialog.Builder(activity)
            .setCustomTitle(title(activity))
            .setView(content)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
            .applyKakoBorder()

        fun add(parent: LinearLayout, line: Line, pill: Boolean) {
            val current = same(line.locale, selected)
            val view = row(activity, line, current, pill) {
                dialog.dismiss()
                if (!current) choose(activity, line.locale)
            }
            parent.addView(
                view,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { if (pill) bottomMargin = activity.kakoDp(ROW_GAP_DP) },
            )
        }

        // The pinned pair, outside the box: always in view.
        pinned.forEach { add(content, it, pill = true) }

        val list = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val pad = activity.kakoDp(BOX_PAD_DP)
            setPadding(pad, pad, pad, pad)
        }
        val entries = listOf(system) + rest
        entries.forEachIndexed { index, line ->
            add(list, line, pill = false)
            val current = same(line.locale, selected)
            val nextCurrent = entries.getOrNull(index + 1)?.let { same(it.locale, selected) } ?: false
            // A hairline between rows, inset to the box; none beside the current row's pill.
            if (index < entries.size - 1 && !current && !nextCurrent) {
                list.addView(
                    View(activity).apply {
                        setBackgroundColor(KakoTheme.color(activity, KakoSlot.PAGE_DIVIDER))
                    },
                    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                        marginStart = activity.kakoDp(ROW_INNER_PAD_DP)
                        marginEnd = activity.kakoDp(ROW_INNER_PAD_DP)
                    },
                )
            }
        }
        // The box takes the height that is left and scrolls inside it.
        content.addView(
            ScrollView(activity).apply {
                background = GradientDrawable().apply {
                    cornerRadius = activity.kakoDp(BOX_RADIUS_DP).toFloat()
                    setStroke(activity.kakoDp(BOX_FRAME_DP), KakoTheme.color(activity, KakoSlot.DIALOG_BORDER))
                }
                clipToOutline = true
                val frame = activity.kakoDp(BOX_FRAME_DP)
                setPadding(frame, frame, frame, frame)
                addView(list)
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f),
        )
        dialog.show()
    }

    /** The title line: the globe and "App language". */
    private fun title(context: Context): View =
        TextView(context).apply {
            val color = KakoTheme.color(context, KakoSlot.DIALOG_TITLE)
            setText(R.string.kako_section_language)
            setTextColor(color)
            setTypeface(typeface, Typeface.BOLD)
            textSize = TITLE_TEXT_SIZE_SP
            gravity = Gravity.CENTER_VERTICAL
            val globe = AppCompatResources.getDrawable(context, iconsR.drawable.mozac_ic_globe_24)?.mutate()
            globe?.setTint(color)
            setCompoundDrawablesRelativeWithIntrinsicBounds(globe, null, null, null)
            compoundDrawablePadding = context.kakoDp(MARK_GAP_DP)
            setPadding(
                context.kakoDp(TITLE_PAD_DP),
                context.kakoDp(TITLE_TOP_DP),
                context.kakoDp(TITLE_PAD_DP),
                context.kakoDp(ROW_GAP_DP),
            )
        }

    /**
     * One language. A [pill] is framed whatever its state — thick when current, thin
     * otherwise; a plain row is framed only when current.
     */
    private fun row(context: Context, line: Line, current: Boolean, pill: Boolean, onClick: () -> Unit): View {
        val text = KakoTheme.color(context, KakoSlot.DIALOG_TEXT)
        val note = KakoTheme.color(context, KakoSlot.NOTE)
        val name = line.name.ifEmpty { context.getString(R.string.kako_language_system) }

        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            // The tag column stays at the right on every row, whatever the language's direction.
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            val pad = context.kakoDp(ROW_INNER_PAD_DP)
            setPadding(pad, context.kakoDp(ROW_PAD_DP), pad, context.kakoDp(ROW_PAD_DP))
            minimumHeight = context.kakoDp(ROW_MIN_HEIGHT_DP)
            if (pill || current) background = context.kakoPillBackground(main = current)
            addView(
                View(context).apply { background = mark(context, current) },
                LinearLayout.LayoutParams(context.kakoDp(MARK_DP), context.kakoDp(MARK_DP)).apply {
                    marginEnd = context.kakoDp(MARK_GAP_DP)
                },
            )
            addView(
                ImageView(context).apply {
                    setImageResource(line.flag)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                },
                LinearLayout.LayoutParams(context.kakoDp(FLAG_WIDTH_DP), context.kakoDp(FLAG_HEIGHT_DP)).apply {
                    marginEnd = context.kakoDp(MARK_GAP_DP)
                },
            )
            addView(
                LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(
                        TextView(context).apply {
                            this.text = name
                            setTextColor(text)
                            textSize = NAME_TEXT_SIZE_SP
                            if (current) setTypeface(typeface, Typeface.BOLD)
                        },
                    )
                    if (line.region.isNotEmpty()) {
                        addView(
                            TextView(context).apply {
                                this.text = line.region
                                setTextColor(note)
                                textSize = NOTE_TEXT_SIZE_SP
                            },
                        )
                    }
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
            )
            if (line.tag.isNotEmpty()) {
                addView(
                    TextView(context).apply {
                        this.text = line.tag
                        typeface = Typeface.MONOSPACE
                        setTextColor(note)
                        textSize = NOTE_TEXT_SIZE_SP
                        gravity = Gravity.END
                    },
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { marginStart = context.kakoDp(MARK_GAP_DP) },
                )
            }
            setOnClickListener { onClick() }
        }
    }

    /** The selection mark: a ring, in the chosen colour with a dot on the current row. */
    private fun mark(context: Context, current: Boolean): Drawable {
        val color = KakoTheme.color(context, if (current) KakoSlot.RADIO_ON else KakoSlot.RADIO_OFF)
        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setStroke(context.kakoDp(MARK_RING_DP), color)
        }
        if (!current) return ring
        val dot = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
        val inset = context.kakoDp(MARK_DOT_INSET_DP)
        return LayerDrawable(arrayOf(ring, dot)).apply { setLayerInset(1, inset, inset, inset, inset) }
    }

    /**
     * Applies the choice at once, for this app only — the same steps upstream's own picker
     * takes: store it, refresh what depends on the language, and rebuild the screen.
     */
    private fun choose(activity: Activity, locale: Locale?) {
        val store = activity.components.core.store
        val useCases = LocaleUseCases(store)
        val effective = locale ?: LocaleManager.getSystemDefault()
        if (locale == null) {
            LocaleManager.resetToSystemDefault(activity, useCases)
        } else {
            LocaleManager.setNewLocale(activity, useCases, locale)
        }
        store.dispatch(SearchAction.RefreshSearchEnginesAction)
        updateBaseConfiguration(activity, effective)
        // Cached experiment values hold strings of the old language.
        FxNimbus.features.nimbusValidation.withCachedValue(null)
        activity.recreate()
    }

    @Suppress("DEPRECATION")
    private fun updateBaseConfiguration(context: Context, locale: Locale) {
        val resources = context.applicationContext.resources
        val config = resources.configuration
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }

    private const val SIDE_PAD_DP = 16f
    private const val ROW_GAP_DP = 8f
    private const val ROW_PAD_DP = 6f
    private const val ROW_INNER_PAD_DP = 14f
    private const val ROW_MIN_HEIGHT_DP = 48f
    private const val BOX_PAD_DP = 4f
    private const val BOX_RADIUS_DP = 16f
    private const val BOX_FRAME_DP = 1f
    private const val TITLE_PAD_DP = 24f
    private const val TITLE_TOP_DP = 16f
    private const val TITLE_TEXT_SIZE_SP = 20f
    private const val MARK_DP = 18f
    private const val MARK_GAP_DP = 12f
    private const val MARK_RING_DP = 2f
    private const val MARK_DOT_INSET_DP = 5f
    // The flags are 136 × 128 bitmaps.
    private const val FLAG_WIDTH_DP = 25.5f
    private const val FLAG_HEIGHT_DP = 24f
    private const val NAME_TEXT_SIZE_SP = 16f
    private const val NOTE_TEXT_SIZE_SP = 13f
}
