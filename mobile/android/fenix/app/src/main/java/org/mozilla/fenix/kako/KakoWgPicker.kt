/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import mozilla.components.browser.state.selector.selectedTab
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import mozilla.components.ui.icons.R as iconsR

/**
 * The choice of a WireGuard profile for one tab: for a tab that is about to be opened, and for
 * a tab that is open — which then moves to the profile picked, or out of every tunnel
 * ([KakoWgTabs.move]).
 *
 * The list is kojiki's: the profiles whose local proxy this app may use, in the groups and the
 * order they have on kojiki's WireGuard page. A group is a row that is stepped into; the path
 * line on top steps back out. A search field looks through every profile and group name, and
 * at the top level the default of the UI settings and the profiles used last stand above
 * everything. A profile that is off can be picked: kojiki turns it on when the tab asks.
 */
object KakoWgPicker {
    /**
     * Asks which profile the next tab of a WireGuard page is opened with. [onPicked] is not
     * called when the dialog is left without a choice.
     */
    fun forNewTab(context: Context, onPicked: (String) -> Unit) {
        pick(
            context = context,
            title = R.string.kako_wg_pick_title_new,
            current = KakoWgTabs.profile(context),
            withNone = false,
        ) { profile -> if (profile != null) onPicked(profile.name) }
    }

    /**
     * Asks which tunnel the tab [tabId] — the selected tab when null — goes through from now
     * on, and moves it there. Going into a tunnel, or from one to another, asks nothing more;
     * leaving every tunnel is confirmed, because the same page then loads over the direct line.
     */
    fun forTab(context: Context, tabId: String? = null) {
        val store = context.components.core.store
        val tab =
            (if (tabId != null) store.state.tabs.firstOrNull { it.id == tabId } else store.state.selectedTab)
                ?: return
        val current = KakoWgTabs.profileOf(tab.contextId)
        pick(
            context = context,
            title = R.string.kako_wg_pick_title_tab,
            current = current,
            withNone = true,
        ) { profile ->
            when {
                profile?.name == current -> Unit
                profile == null -> confirmLeaving(context) {
                    KakoWgTabs.move(context, tab.id, null)
                    KakoHints.toast(context, context.getString(R.string.kako_wg_left))
                }
                else -> {
                    KakoWgTabs.move(context, tab.id, profile.name)
                    KakoHints.toast(context, context.getString(R.string.kako_wg_moved, profile.name))
                }
            }
        }
    }

    private fun confirmLeaving(context: Context, onConfirmed: () -> Unit) {
        AlertDialog.Builder(context)
            .setTitle(R.string.kako_wg_leave_title)
            .setMessage(R.string.kako_wg_leave_message)
            .setPositiveButton(R.string.kako_wg_leave_confirm) { _, _ -> onConfirmed() }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
            .applyKakoBorder()
            .show()
    }

    /**
     * Asks kojiki for its profiles and shows the choice.
     *
     * @param current the profile marked as chosen; null marks "no tunnel" when that row exists.
     * @param withNone whether "No tunnel" is offered, under the list.
     * @param onNoAnswer called in place of the choice when kojiki does not answer — an older
     *   kojiki, or none. Without it the default of the settings and [current] are all that is
     *   offered then.
     * @param onPicked called with the profile, or with null for "No tunnel". A profile kojiki
     *   did not list has the id -1.
     */
    fun pick(
        context: Context,
        title: Int,
        current: String?,
        withNone: Boolean,
        onNoAnswer: (() -> Unit)? = null,
        onPicked: (KakoWgTabs.Profile?) -> Unit,
    ) {
        KakoWgTabs.listProfiles(context) { answer ->
            if (answer == null && onNoAnswer != null) {
                onNoAnswer()
                return@listProfiles
            }
            val default = KakoWgTabs.profile(context)
            val profiles =
                answer ?: listOfNotNull(default.takeIf { it.isNotEmpty() }, current?.takeIf { it.isNotEmpty() })
                    .distinct()
                    .map { KakoWgTabs.Profile(id = -1, name = it, on = true, proxy = "") }
            // The answer comes a moment after the tap; the screen it was asked from may be gone.
            runCatching {
                if (profiles.isEmpty()) {
                    val message = if (answer == null) R.string.kako_wg_no_answer else R.string.kako_wg_profile_no_list
                    AlertDialog.Builder(context)
                        .setTitle(title)
                        .setMessage(message)
                        .setPositiveButton(android.R.string.ok, null)
                        .create()
                        .applyKakoBorder()
                        .show()
                } else {
                    Chooser(context, title, profiles, answer != null, default, current, withNone, onPicked).show()
                }
            }
        }
    }

    /** A group one level under the place shown: its name, and every profile at or under it. */
    private class Group(val path: List<String>, val members: List<KakoWgTabs.Profile>) {
        val name: String get() = path.last()

        /** A group stands where the first profile under it stands. */
        val place: Int get() = members.minOf { it.place }
    }

    @Suppress("LongParameterList")
    private class Chooser(
        private val context: Context,
        private val title: Int,
        private val profiles: List<KakoWgTabs.Profile>,
        /** Whether the states are kojiki's; a list made up of stored names has none to show. */
        private val listed: Boolean,
        private val default: String,
        private val current: String?,
        private val withNone: Boolean,
        private val onPicked: (KakoWgTabs.Profile?) -> Unit,
    ) {
        private var at: List<String> = emptyList()
        private var query = ""
        private lateinit var dialog: AlertDialog
        private lateinit var pathLine: LinearLayout
        private lateinit var pathScroll: HorizontalScrollView
        private lateinit var list: LinearLayout
        private lateinit var scroll: ScrollView
        private lateinit var search: EditText

        private val ink = KakoTheme.color(context, KakoSlot.DIALOG_TEXT)
        private val note = KakoTheme.color(context, KakoSlot.NOTE)

        fun show() {
            val content = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                val side = context.kakoDp(SIDE_PAD_DP)
                setPadding(side, context.kakoDp(GAP_DP), side, 0)
                // The field is not entered until it is touched: the list is what is looked at.
                isFocusableInTouchMode = true
            }
            dialog = AlertDialog.Builder(context)
                .setCustomTitle(titleView())
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .create()
                .applyKakoBorder()

            search = EditText(context).apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                setSingleLine()
                hint = context.getString(R.string.kako_wg_pick_search)
                textSize = NAME_TEXT_SIZE_SP
                val icon = KakoRowIcons.tinted(context, iconsR.drawable.mozac_ic_search_24, note, context.kakoDp(ICON_DP))
                setCompoundDrawablesRelative(icon, null, null, null)
                compoundDrawablePadding = context.kakoDp(ICON_GAP_DP)
                addTextChangedListener(
                    object : TextWatcher {
                        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                        override fun afterTextChanged(s: Editable?) {
                            val now = s?.toString().orEmpty().trim()
                            if (now != query) {
                                query = now
                                fill()
                            }
                        }
                    },
                )
            }
            KakoPills.editText(search, ownLine = true)
            content.addView(search, matchWidth())

            pathLine = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            pathScroll = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(pathLine)
            }
            content.addView(pathScroll, matchWidth().apply { topMargin = context.kakoDp(GAP_DP) })

            list = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                val pad = context.kakoDp(BOX_PAD_DP)
                setPadding(pad, pad, pad, pad)
            }
            // The box takes the height that is left and scrolls inside it.
            scroll = ScrollView(context).apply {
                background = GradientDrawable().apply {
                    cornerRadius = context.kakoDp(BOX_RADIUS_DP).toFloat()
                    setStroke(context.kakoDp(BOX_FRAME_DP), KakoTheme.color(context, KakoSlot.DIALOG_BORDER))
                }
                clipToOutline = true
                val frame = context.kakoDp(BOX_FRAME_DP)
                setPadding(frame, frame, frame, frame)
                addView(list)
            }
            content.addView(
                scroll,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply {
                    topMargin = context.kakoDp(GAP_DP)
                },
            )

            if (withNone) {
                // Outside the box, so that the way out of every tunnel is always in view.
                val none = current == null
                content.addView(
                    row(
                        icon = mark(none),
                        name = context.getString(R.string.kako_wg_pick_none),
                        bold = none,
                        pill = true,
                        main = none,
                    ) { choose(null) },
                    matchWidth().apply { topMargin = context.kakoDp(GAP_DP) },
                )
            }

            // Opened where the tab's profile stands, so that the way to its neighbours is short.
            at = profiles.firstOrNull { it.name == current }?.path.orEmpty()
            fill()
            dialog.show()
        }

        private fun choose(profile: KakoWgTabs.Profile?) {
            dialog.dismiss()
            onPicked(profile)
        }

        private fun matchWidth() =
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

        private fun under(path: List<String>): List<KakoWgTabs.Profile> =
            profiles.filter { it.path.size >= path.size && it.path.subList(0, path.size) == path }

        /** The groups one level under [path], each once. */
        private fun groupsUnder(path: List<String>): List<Group> =
            under(path)
                .filter { it.path.size > path.size }
                .groupBy { it.path.subList(0, path.size + 1) }
                .map { (groupPath, members) -> Group(groupPath, members) }

        private fun allGroups(): List<Group> =
            profiles.flatMap { profile -> (1..profile.path.size).map { profile.path.subList(0, it) } }
                .distinct()
                .map { Group(it, under(it)) }

        private fun fill() {
            fillPath()
            list.removeAllViews()
            val rows = mutableListOf<View>()
            if (query.isNotEmpty()) {
                // Every name, wherever it stands; a profile says where it was found.
                allGroups()
                    .filter { it.name.contains(query, ignoreCase = true) }
                    .sortedBy { it.place }
                    .forEach { rows += groupRow(it, where = it.path.dropLast(1)) }
                profiles
                    .filter { it.name.contains(query, ignoreCase = true) }
                    .sortedWith(compareBy({ it.place }, { it.id }))
                    .forEach { rows += profileRow(it, where = it.path) }
                if (rows.isEmpty()) rows += noteRow(context.getString(R.string.kako_wg_pick_nothing))
            } else {
                if (at.isEmpty()) {
                    val names = (listOf(default) + KakoWgTabs.recent(context)).filter { it.isNotEmpty() }.distinct()
                    val recent = names.mapNotNull { name -> profiles.firstOrNull { it.name == name } }
                    // Worth a block of its own only when there is something to step past.
                    if (recent.isNotEmpty() && profiles.size > recent.size) {
                        rows += noteRow(context.getString(R.string.kako_wg_pick_recent))
                        recent.forEach { rows += profileRow(it, where = it.path) }
                        rows += noteRow(context.getString(R.string.kako_wg_pick_all))
                    }
                }
                // Groups and profiles in the one order they were dragged into on kojiki's page.
                val here: List<Pair<Int, View>> =
                    groupsUnder(at).map { it.place to groupRow(it, where = null) } +
                        profiles.filter { it.path == at }
                            .sortedBy { it.id }
                            .map { it.place to profileRow(it, where = null) }
                here.sortedBy { it.first }.forEach { rows += it.second }
            }
            rows.forEachIndexed { index, view ->
                list.addView(view, matchWidth())
                if (index < rows.size - 1) {
                    list.addView(
                        View(context).apply {
                            setBackgroundColor(KakoTheme.color(context, KakoSlot.PAGE_DIVIDER))
                        },
                        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply {
                            marginStart = context.kakoDp(ROW_INNER_PAD_DP)
                            marginEnd = context.kakoDp(ROW_INNER_PAD_DP)
                        },
                    )
                }
            }
            scroll.scrollTo(0, 0)
        }

        /** The path line: every level a pill that steps back to it; the last is where we are. */
        private fun fillPath() {
            pathLine.removeAllViews()
            val shown = query.isEmpty() && at.isNotEmpty()
            pathScroll.visibility = if (shown) View.VISIBLE else View.GONE
            if (!shown) return
            val levels = listOf(context.getString(R.string.kako_wg_pick_top)) + at
            levels.forEachIndexed { index, name ->
                val last = index == levels.lastIndex
                if (index > 0) {
                    pathLine.addView(
                        TextView(context).apply {
                            this.text = "›"
                            setTextColor(note)
                            textSize = NAME_TEXT_SIZE_SP
                            val pad = context.kakoDp(PATH_GAP_DP)
                            setPadding(pad, 0, pad, 0)
                        },
                    )
                }
                pathLine.addView(
                    TextView(context).apply {
                        this.text = name
                        setTextColor(ink)
                        textSize = NOTE_TEXT_SIZE_SP
                        if (last) setTypeface(typeface, Typeface.BOLD)
                        background = context.kakoPillBackground(main = last)
                        val side = context.kakoDp(PATH_PAD_DP)
                        val above = context.kakoDp(PATH_PAD_V_DP)
                        setPadding(side, above, side, above)
                        if (!last) {
                            setOnClickListener {
                                at = at.take(index)
                                fill()
                            }
                        }
                    },
                )
            }
            pathScroll.post { pathScroll.fullScroll(View.FOCUS_RIGHT) }
        }

        private fun groupRow(group: Group, where: List<String>?): View {
            val on = group.members.count { it.on }
            val count =
                if (listed && on > 0) {
                    context.getString(R.string.kako_wg_pick_group_count_on, group.members.size, on)
                } else {
                    context.getString(R.string.kako_wg_pick_group_count, group.members.size)
                }
            val icon =
                AppCompatResources.getDrawable(context, iconsR.drawable.mozac_ic_folder_24)?.mutate()?.apply {
                    setTint(KakoTheme.color(context, KakoSlot.MENU_ICON_VIEW))
                }
            return row(
                icon = icon,
                name = group.name,
                under = where?.takeIf { it.isNotEmpty() }?.joinToString(" › "),
                end = "$count  ›",
            ) {
                at = group.path
                if (query.isNotEmpty()) {
                    // Clearing the field fills the list again, at the new place.
                    search.setText("")
                } else {
                    fill()
                }
            }
        }

        private fun profileRow(profile: KakoWgTabs.Profile, where: List<String>?): View {
            val chosen = profile.name == current
            val state =
                when {
                    !listed -> ""
                    profile.on -> context.getString(R.string.kako_wg_profile_on)
                    else -> context.getString(R.string.kako_wg_profile_off)
                }
            val place = where?.takeIf { it.isNotEmpty() }?.joinToString(" › ")
            val isDefault = profile.name == default
            return row(
                icon = mark(chosen),
                name = profile.name,
                under =
                    listOfNotNull(place, context.getString(R.string.kako_wg_pick_default).takeIf { isDefault })
                        .joinToString(" · ")
                        .ifEmpty { null },
                end = state,
                endStrong = listed && profile.on,
                bold = chosen,
                pill = chosen,
                main = chosen,
            ) { choose(profile) }
        }

        private fun noteRow(label: String): View =
            TextView(context).apply {
                this.text = label
                setTextColor(note)
                textSize = NOTE_TEXT_SIZE_SP
                setTypeface(typeface, Typeface.BOLD)
                val pad = context.kakoDp(ROW_INNER_PAD_DP)
                setPadding(pad, context.kakoDp(ROW_PAD_DP), pad, context.kakoDp(ROW_PAD_DP))
            }

        @Suppress("LongParameterList")
        private fun row(
            icon: Drawable?,
            name: String,
            under: String? = null,
            end: String = "",
            endStrong: Boolean = false,
            bold: Boolean = false,
            pill: Boolean = false,
            main: Boolean = false,
            onClick: () -> Unit,
        ): View =
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val pad = context.kakoDp(ROW_INNER_PAD_DP)
                setPadding(pad, context.kakoDp(ROW_PAD_DP), pad, context.kakoDp(ROW_PAD_DP))
                minimumHeight = context.kakoDp(ROW_MIN_HEIGHT_DP)
                if (pill) background = context.kakoPillBackground(main = main)
                addView(
                    ImageView(context).apply {
                        setImageDrawable(icon)
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    },
                    LinearLayout.LayoutParams(context.kakoDp(ICON_DP), context.kakoDp(ICON_DP)).apply {
                        marginEnd = context.kakoDp(ICON_GAP_DP)
                    },
                )
                addView(
                    LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        addView(
                            TextView(context).apply {
                                this.text = name
                                setTextColor(ink)
                                textSize = NAME_TEXT_SIZE_SP
                                if (bold) setTypeface(typeface, Typeface.BOLD)
                            },
                        )
                        if (under != null) {
                            addView(
                                TextView(context).apply {
                                    this.text = under
                                    setTextColor(note)
                                    textSize = NOTE_TEXT_SIZE_SP
                                },
                            )
                        }
                    },
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
                )
                if (end.isNotEmpty()) {
                    addView(
                        TextView(context).apply {
                            this.text = end
                            setTextColor(if (endStrong) ink else note)
                            textSize = NOTE_TEXT_SIZE_SP
                            gravity = Gravity.END
                        },
                        LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        ).apply { marginStart = context.kakoDp(ICON_GAP_DP) },
                    )
                }
                setOnClickListener { onClick() }
            }

        /** The title line: the globe and what is chosen. */
        private fun titleView(): View =
            TextView(context).apply {
                val color = KakoTheme.color(context, KakoSlot.DIALOG_TITLE)
                setText(title)
                setTextColor(color)
                setTypeface(typeface, Typeface.BOLD)
                textSize = TITLE_TEXT_SIZE_SP
                gravity = Gravity.CENTER_VERTICAL
                val globe = AppCompatResources.getDrawable(context, iconsR.drawable.mozac_ic_globe_24)?.mutate()
                globe?.setTint(KakoTheme.color(context, KakoSlot.MENU_ICON_CONNECT))
                setCompoundDrawablesRelativeWithIntrinsicBounds(globe, null, null, null)
                compoundDrawablePadding = context.kakoDp(ICON_GAP_DP)
                setPadding(
                    context.kakoDp(TITLE_PAD_DP),
                    context.kakoDp(TITLE_TOP_DP),
                    context.kakoDp(TITLE_PAD_DP),
                    context.kakoDp(GAP_DP),
                )
            }

        /** The selection mark: a ring, in the chosen colour with a dot on the current row. */
        private fun mark(chosen: Boolean): Drawable {
            val color = KakoTheme.color(context, if (chosen) KakoSlot.RADIO_ON else KakoSlot.RADIO_OFF)
            val ring = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(context.kakoDp(MARK_RING_DP), color)
            }
            if (!chosen) return ring
            val dot = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
            val inset = context.kakoDp(MARK_DOT_INSET_DP)
            return LayerDrawable(arrayOf(ring, dot)).apply { setLayerInset(1, inset, inset, inset, inset) }
        }
    }

    private const val SIDE_PAD_DP = 16f
    private const val GAP_DP = 8f
    private const val ROW_PAD_DP = 6f
    private const val ROW_INNER_PAD_DP = 14f
    private const val ROW_MIN_HEIGHT_DP = 44f
    private const val BOX_PAD_DP = 4f
    private const val BOX_RADIUS_DP = 16f
    private const val BOX_FRAME_DP = 1f
    private const val TITLE_PAD_DP = 24f
    private const val TITLE_TOP_DP = 16f
    private const val TITLE_TEXT_SIZE_SP = 20f
    private const val ICON_DP = 18f
    private const val ICON_GAP_DP = 12f
    private const val MARK_RING_DP = 2f
    private const val MARK_DOT_INSET_DP = 5f
    private const val PATH_GAP_DP = 6f
    private const val PATH_PAD_DP = 12f
    private const val PATH_PAD_V_DP = 5f
    private const val NAME_TEXT_SIZE_SP = 16f
    private const val NOTE_TEXT_SIZE_SP = 13f
}
