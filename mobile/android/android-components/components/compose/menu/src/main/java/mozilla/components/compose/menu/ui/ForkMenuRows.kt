/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.compose.menu.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.fork.ForkMenuPillRow
import mozilla.components.compose.base.fork.ForkMenuToggleRow
import mozilla.components.compose.base.text.value
import mozilla.components.compose.base.theme.AcornTheme
import mozilla.components.compose.base.theme.ForkIconRole
import mozilla.components.compose.base.theme.ForkMenuStyle
import mozilla.components.compose.menu.store.MenuEvent
import mozilla.components.compose.menu.data.MenuItemActionButton
import mozilla.components.compose.menu.data.MenuItemBadge
import mozilla.components.compose.menu.data.MenuItemSummary
import mozilla.components.compose.menu.data.MenuItemTitle
import mozilla.components.ui.icons.R as iconsR

/*
 * Fork: 白い熊 火狐. The rows of the menu in the black-yellow UI: every action row is an outlined
 * pill as wide as the menu, its icon inside at the left and coloured by what the row does, a ›
 * at the right when the row opens something; a switch row stays plain, with the outlined switch.
 *
 * From 162 the menu is assembled from items each feature provides and drawn here, so what the
 * old menu said row by row (the icon's role, the ›) is read off the row's icon instead.
 */

/** What a row does, judged by its icon, which colours the icon. */
internal fun forkRoleOf(@DrawableRes icon: Int?): ForkIconRole =
    when (icon) {
        iconsR.drawable.mozac_ic_external_link_24,
        iconsR.drawable.mozac_ic_device_desktop_24,
        iconsR.drawable.mozac_ic_more_grid_24,
        iconsR.drawable.mozac_ic_arrow_clockwise_24,
        iconsR.drawable.mozac_ic_back_24,
        iconsR.drawable.mozac_ic_forward_24,
        -> ForkIconRole.CONNECT

        iconsR.drawable.mozac_ic_tool_24,
        iconsR.drawable.mozac_ic_lightbulb_24,
        iconsR.drawable.mozac_ic_lightning_24,
        iconsR.drawable.mozac_ic_translate_24,
        iconsR.drawable.mozac_ic_translate_active_24,
        -> ForkIconRole.MESSAGE

        iconsR.drawable.mozac_ic_bookmark_24,
        iconsR.drawable.mozac_ic_bookmark_fill_24,
        iconsR.drawable.mozac_ic_bookmark_tray_fill_24,
        iconsR.drawable.mozac_ic_download_24,
        iconsR.drawable.mozac_ic_tab_group_24,
        iconsR.drawable.mozac_ic_add_to_homescreen_24,
        iconsR.drawable.mozac_ic_collection_24,
        iconsR.drawable.mozac_ic_save_file_24,
        iconsR.drawable.mozac_ic_print_24,
        iconsR.drawable.mozac_ic_pin_24,
        iconsR.drawable.mozac_ic_pin_fill_24,
        iconsR.drawable.mozac_ic_share_android_24,
        -> ForkIconRole.SHARE

        iconsR.drawable.mozac_ic_login_24,
        iconsR.drawable.mozac_ic_avatar_circle_24,
        iconsR.drawable.mozac_ic_avatar_warning_circle_fill_multicolor_24,
        -> ForkIconRole.CONTACT

        iconsR.drawable.mozac_ic_private_mode_fill_24 -> ForkIconRole.BLOCK

        iconsR.drawable.mozac_ic_cross_circle_fill_24,
        iconsR.drawable.mozac_ic_cross_24,
        -> ForkIconRole.DELETE

        else -> ForkIconRole.VIEW
    }

/** Whether a row with this icon opens a screen, a dialog or a picker, and so carries the ›. */
internal fun forkOpens(@DrawableRes icon: Int?): Boolean =
    when (icon) {
        iconsR.drawable.mozac_ic_tool_24,
        iconsR.drawable.mozac_ic_home_24,
        iconsR.drawable.mozac_ic_settings_24,
        iconsR.drawable.mozac_ic_bookmark_fill_24,
        iconsR.drawable.mozac_ic_lightbulb_24,
        iconsR.drawable.mozac_ic_tab_group_24,
        iconsR.drawable.mozac_ic_add_to_homescreen_24,
        iconsR.drawable.mozac_ic_collection_24,
        iconsR.drawable.mozac_ic_print_24,
        iconsR.drawable.mozac_ic_translate_24,
        iconsR.drawable.mozac_ic_translate_active_24,
        iconsR.drawable.mozac_ic_history_24,
        iconsR.drawable.mozac_ic_bookmark_tray_fill_24,
        iconsR.drawable.mozac_ic_download_24,
        iconsR.drawable.mozac_ic_login_24,
        -> true

        else -> false
    }

private val MenuItemIcon.resId: Int?
    get() = (this as? MenuItemIconRes)?.iconRes

/**
 * A menu row in the black-yellow UI.
 *
 * @param style The menu colours.
 * @param title The row's title.
 * @param onClickEvent What a tap dispatches.
 * @param onInteraction Where events go.
 * @param onShownEvent What is dispatched when the row is shown.
 * @param onLongClickEvent What a long press dispatches.
 * @param role The row's [Role]; a [Role.Switch] is drawn as a switch row.
 * @param summary A second line.
 * @param icon The row's icon.
 * @param badge A badge; for a switch row it is the state the switch already shows.
 * @param actionButton A button at the right end.
 * @param trailingIcon An icon telling what a tap does; it becomes the ›.
 * @param state The state of the row.
 * @param showNewIndicator Whether the icon carries a notification dot.
 */
@Composable
@Suppress("LongParameterList", "CyclomaticComplexMethod")
internal fun ForkMenuListItem(
    style: ForkMenuStyle,
    title: MenuItemTitle,
    onClickEvent: MenuEvent?,
    onInteraction: (MenuEvent) -> Unit,
    modifier: Modifier = Modifier,
    onShownEvent: MenuEvent? = null,
    onLongClickEvent: MenuEvent? = null,
    role: Role = Role.Button,
    summary: MenuItemSummary? = null,
    icon: MenuItemIcon? = null,
    badge: MenuItemBadge? = null,
    actionButton: MenuItemActionButton? = null,
    @DrawableRes trailingIcon: Int? = null,
    state: MenuItemState = MenuItemState.DEFAULT,
    showNewIndicator: Boolean = false,
) {
    LaunchedEffect(onShownEvent) { onShownEvent?.let { onInteraction(it) } }

    val label = title.text.value
    val enabled = state != MenuItemState.DISABLED
    val iconRes = icon?.resId
    val painter = icon?.painter
    // A picture (a favicon, an extension's own icon) keeps its colours.
    val tint = if (icon != null && iconRes == null) Color.Unspecified else null
    val iconRole = forkRoleOf(iconRes)

    if (role == Role.Switch) {
        ForkMenuToggleRow(
            label = label,
            checked = state == MenuItemState.ACTIVE || badge?.state == MenuItemState.ACTIVE,
            onCheckedChange = { onClickEvent?.let(onInteraction) },
            style = style,
            modifier = modifier,
            icon = painter,
            role = iconRole,
            enabled = enabled,
            iconTint = tint,
            supportingText = summary?.text?.value,
            trailing = actionButton?.let { { ForkActionButton(it, onInteraction) } },
        )
        return
    }

    ForkMenuPillRow(
        label = label,
        onClick = onClickEvent?.let { { onInteraction(it) } },
        style = style,
        modifier = modifier,
        icon = painter,
        role = iconRole,
        opens = trailingIcon != null || forkOpens(iconRes),
        destructive = iconRole == ForkIconRole.DELETE,
        enabled = enabled,
        supportingText = summary?.text?.value,
        iconTint = tint,
        highlighted = showNewIndicator || icon?.isHighlighted == true,
        onLongClick = onLongClickEvent?.let { { onInteraction(it) } },
        trailing =
            if (badge != null || actionButton != null) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        badge?.let {
                            Text(text = it.text.value, style = AcornTheme.typography.caption)
                        }
                        actionButton?.let {
                            Spacer(Modifier.width(8.dp))
                            ForkActionButton(it, onInteraction)
                        }
                    }
                }
            } else {
                null
            },
    )
}

@Composable
private fun ForkActionButton(button: MenuItemActionButton, onInteraction: (MenuEvent) -> Unit) {
    androidx.compose.material3.IconButton(onClick = { onInteraction(button.onClickEvent) }) {
        androidx.compose.material3.Icon(
            painter = androidx.compose.ui.res.painterResource(button.icon),
            contentDescription = button.contentDescription.value,
        )
    }
}
