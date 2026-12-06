/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.toolbar

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.text.TextUtils
import androidx.annotation.VisibleForTesting
import androidx.appcompat.content.res.AppCompatResources
import androidx.navigation.NavController
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mozilla.components.browser.state.action.ContentAction
import mozilla.components.browser.state.action.EngineAction
import mozilla.components.browser.state.search.SearchEngine
import mozilla.components.browser.state.selector.getNormalOrPrivateTabs
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.state.BrowserState
import mozilla.components.browser.state.state.SecurityInfo
import mozilla.components.browser.state.state.selectedOrDefaultSearchEngine
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.browser.thumbnails.BrowserThumbnails
import mozilla.components.browser.thumbnails.facts.BrowserThumbnailsFacts
import mozilla.components.browser.toolbar.R as toolbarR
import mozilla.components.compose.browser.toolbar.concept.Action
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButton
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButton.State.DEFAULT
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButton.State.DISABLED
import mozilla.components.compose.browser.toolbar.concept.Action.ActionButtonRes
import mozilla.components.compose.browser.toolbar.concept.Action.TabCounterAction
import mozilla.components.compose.browser.toolbar.concept.PageOrigin
import mozilla.components.compose.browser.toolbar.concept.PageOrigin.Companion.ContextualMenuOption
import mozilla.components.compose.browser.toolbar.concept.PageOrigin.Companion.PageOriginContextualMenuInteractions.CopyToClipboardClicked
import mozilla.components.compose.browser.toolbar.concept.PageOrigin.Companion.PageOriginContextualMenuInteractions.LoadFromClipboardClicked
import mozilla.components.compose.browser.toolbar.concept.PageOrigin.Companion.PageOriginContextualMenuInteractions.PasteFromClipboardClicked
import mozilla.components.compose.browser.toolbar.store.BrowserDisplayToolbarAction
import mozilla.components.compose.browser.toolbar.store.BrowserDisplayToolbarAction.BrowserActionsEndUpdated
import mozilla.components.compose.browser.toolbar.store.BrowserDisplayToolbarAction.BrowserActionsSecondRowUpdated
import mozilla.components.compose.browser.toolbar.store.BrowserDisplayToolbarAction.BrowserActionsStartUpdated
import mozilla.components.compose.browser.toolbar.store.BrowserDisplayToolbarAction.NavigationActionsUpdated
import mozilla.components.compose.browser.toolbar.store.BrowserDisplayToolbarAction.PageActionsEndUpdated
import mozilla.components.compose.browser.toolbar.store.BrowserDisplayToolbarAction.UpdateProgressBarConfig
import mozilla.components.compose.browser.toolbar.store.BrowserEditToolbarAction.SearchQueryUpdated
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarAction
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarAction.Init
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.BrowserToolbarEvent
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.BrowserToolbarEvent.Source
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarInteraction.CombinedEventAndMenu
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuAccentDivider
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuButton
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuButton.ContentDescription.StringContentDescription
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuButton.ContentDescription.StringResContentDescription
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuButton.Icon.DrawableResIcon
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuButton.Text.StringResText
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuButton.Text.StringText
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarMenuItem.BrowserToolbarMenuDivider
import mozilla.components.compose.browser.toolbar.store.BrowserToolbarState
import mozilla.components.compose.browser.toolbar.store.ProgressBarConfig
import mozilla.components.compose.browser.toolbar.ui.BrowserToolbarQuery
import mozilla.components.concept.engine.EngineSession.LoadUrlFlags
import mozilla.components.concept.engine.permission.SitePermissions
import mozilla.components.concept.engine.permission.SitePermissionsStorage
import mozilla.components.concept.engine.prompt.ShareData
import mozilla.components.concept.engine.utils.ABOUT_HOME_URL
import mozilla.components.concept.storage.BookmarksStorage
import mozilla.components.feature.ipprotection.store.IPProtectionAction
import mozilla.components.feature.ipprotection.store.IPProtectionStore
import mozilla.components.feature.ipprotection.store.state.Authorized
import mozilla.components.feature.ipprotection.store.state.ProxyActivation
import mozilla.components.feature.listentopage.settings.ListenSettings
import mozilla.components.feature.listentopage.settings.shouldShow
import mozilla.components.feature.pictureinpicture.PictureInPictureUseCases
import mozilla.components.feature.session.SessionUseCases
import mozilla.components.feature.session.TrackingProtectionUseCases
import mozilla.components.feature.summarize.R as summariesR
import mozilla.components.lib.publicsuffixlist.PublicSuffixList
import mozilla.components.lib.state.Action as MVIAction
import mozilla.components.lib.state.Middleware
import mozilla.components.lib.state.State
import mozilla.components.lib.state.Store
import mozilla.components.lib.state.ext.flow
import mozilla.components.service.fxa.manager.AccountState
import mozilla.components.service.fxa.store.SyncStatus
import mozilla.components.service.fxa.sync.SyncReason
import mozilla.components.support.base.log.logger.Logger
import mozilla.components.support.ktx.kotlin.applyRegistrableDomainSpan
import mozilla.components.support.ktx.kotlin.getOrigin
import mozilla.components.support.ktx.kotlin.isContentUrl
import mozilla.components.support.ktx.kotlin.isUrl
import mozilla.components.support.ktx.util.URLStringUtils
import mozilla.components.support.utils.ClipboardHandler
import mozilla.components.ui.icons.R as iconsR
import mozilla.components.ui.tabcounter.R as tabcounterR
import org.mozilla.fenix.NavGraphDirections
import org.mozilla.fenix.R
import org.mozilla.fenix.browser.BrowserFragmentDirections
import org.mozilla.fenix.browser.browsingmode.BrowsingMode
import org.mozilla.fenix.browser.browsingmode.BrowsingMode.Normal
import org.mozilla.fenix.browser.browsingmode.BrowsingMode.Private
import org.mozilla.fenix.browser.browsingmode.BrowsingModeManager
import org.mozilla.fenix.browser.readermode.ReaderModeController
import org.mozilla.fenix.browser.store.BrowserScreenAction
import org.mozilla.fenix.browser.store.BrowserScreenStore
import org.mozilla.fenix.components.AppStore
import org.mozilla.fenix.components.NimbusComponents
import org.mozilla.fenix.components.UseCases
import org.mozilla.fenix.components.accounts.FenixFxAEntryPoint
import org.mozilla.fenix.components.appstate.AppAction.BookmarkAction
import org.mozilla.fenix.components.appstate.AppAction.CurrentTabClosed
import org.mozilla.fenix.components.appstate.AppAction.SearchAction.SearchEnded
import org.mozilla.fenix.components.appstate.AppAction.SearchAction.SearchStarted
import org.mozilla.fenix.components.appstate.AppAction.SnackbarAction.ShowSnackbar
import org.mozilla.fenix.components.appstate.AppAction.SnackbarAction.SnackbarDismissed
import org.mozilla.fenix.components.appstate.AppAction.URLCopiedToClipboard
import org.mozilla.fenix.components.appstate.snackbar.SnackbarState
import org.mozilla.fenix.components.menu.MenuAccessPoint
import org.mozilla.fenix.components.menu.MenuCustomizationRepository
import org.mozilla.fenix.components.menu.configuration.BrowserMenuConfiguration
import org.mozilla.fenix.components.attribution.MetricsUtils
import org.mozilla.fenix.components.attribution.toSearchAccessPoint
import org.mozilla.fenix.components.share.ShareSource
import org.mozilla.fenix.components.toolbar.BrowserToolbarTestTags.SITE_INFO_INSECURE_CONNECTION
import org.mozilla.fenix.components.toolbar.BrowserToolbarTestTags.SITE_INFO_LOCAL_FILE
import org.mozilla.fenix.components.toolbar.BrowserToolbarTestTags.SITE_INFO_SECURE
import org.mozilla.fenix.components.toolbar.BrowserToolbarTestTags.SITE_INFO_TRACKING_PROTECTION_OFF
import org.mozilla.fenix.components.toolbar.BrowserToolbarTestTags.SITE_INFO_UNKNOWN
import org.mozilla.fenix.components.toolbar.DisplayActions.AddBookmarkClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.EditBookmarkClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.EditShortcutClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.HomepageClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.MenuClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.NavigateBackClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.NavigateBackLongClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.NavigateForwardClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.NavigateForwardLongClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.RefreshClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.ShareClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.ShortcutLongClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.StopRefreshClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.SummarizeClicked
import org.mozilla.fenix.components.toolbar.DisplayActions.TranslateClicked
import org.mozilla.fenix.components.toolbar.PageEndActionsInteractions.PictureInPictureClicked
import org.mozilla.fenix.components.toolbar.PageEndActionsInteractions.ReaderModeClicked
import org.mozilla.fenix.components.toolbar.PageOriginInteractions.OriginClicked
import org.mozilla.fenix.components.toolbar.TabCounterInteractions.AddNewPrivateTab
import org.mozilla.fenix.components.toolbar.TabCounterInteractions.AddNewTab
import org.mozilla.fenix.components.toolbar.TabCounterInteractions.CloseCurrentTab
import org.mozilla.fenix.components.toolbar.TabCounterInteractions.TabCounterClicked
import org.mozilla.fenix.components.toolbar.TabCounterInteractions.TabCounterLongClicked
import org.mozilla.fenix.components.usecases.ShareUseCases
import org.mozilla.fenix.ext.canGoBackInHistoryOrToStories
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.ext.nav
import org.mozilla.fenix.ext.navigateSafe
import org.mozilla.fenix.kako.KakoExtensionMenus
import org.mozilla.fenix.kako.KakoSyncAvatar
import org.mozilla.fenix.kako.KakoTheme
import org.mozilla.fenix.nimbus.FxNimbus
import org.mozilla.fenix.settings.ShortcutType
import org.mozilla.fenix.summarization.SummarizationNavigator
import org.mozilla.fenix.summarization.onboarding.SummarizationFeatureDiscoveryConfiguration
import org.mozilla.fenix.tabstray.ext.isActiveDownload
import org.mozilla.fenix.tabstray.redux.state.Page
import org.mozilla.fenix.translations.TranslationsEnabledSettings
import org.mozilla.fenix.utils.Settings
import org.mozilla.fenix.utils.Stories.hasUrlOfAHomeScreenStory
import org.mozilla.fenix.utils.Stories.hasUrlOfAStoriesScreenStory

/**
 * Fork: what one level of nesting costs an extension menu entry, since the popup has no
 * submenus to put a child in.
 */
private const val EXTENSION_MENU_INDENT = "    "

// Fork: how long the account button holds its sync verdict before going back to the avatar.
private const val SYNC_FLASH_DURATION_MS = 1_500L

// Fork: a sync that never reports back must not leave the button spinning forever.
private const val SYNC_TIMEOUT_MS = 30_000L

// Fork: how long to let a requested sync actually get going before calling it a
// no-show. FxaAccountManager.syncNow drops the request with nothing but an info log
// when the manager is not FxaState.Connected or no sync manager is configured, and
// its `state` is private so we cannot ask beforehand -- so we ask afterwards, via
// the public isSyncActive(). That flag is only raised once the dispatcher really
// starts, hence the grace period rather than an immediate check.
private const val SYNC_START_GRACE_MS = 8_000L

// Fork: how long the account button waits between attempts at fetching the avatar.
// The last step repeats for as long as the picture is missing; a finished sync, which
// proves the network is back, cuts the wait short.
private val AVATAR_RETRY_DELAYS_MS = longArrayOf(10_000L, 30_000L, 60_000L, 120_000L, 300_000L)

@VisibleForTesting
internal sealed class DisplayActions(override val source: Source) : BrowserToolbarEvent {
    data class MenuClicked(override val source: Source) : DisplayActions(source)

    data class NavigateBackClicked(override val source: Source) : DisplayActions(source)

    data class NavigateBackLongClicked(override val source: Source) : DisplayActions(source)

    data object NavigateForwardClicked : DisplayActions(Source.AddressBar.BrowserStart)

    data object NavigateForwardLongClicked : DisplayActions(Source.AddressBar.BrowserStart)

    data class RefreshClicked(val bypassCache: Boolean) : DisplayActions(Source.AddressBar.BrowserStart)

    data object StopRefreshClicked : DisplayActions(Source.AddressBar.BrowserStart)

    data class AddBookmarkClicked(override val source: Source) : DisplayActions(source)

    data class EditBookmarkClicked(override val source: Source) : DisplayActions(source)

    data class ShareClicked(override val source: Source) : DisplayActions(source)

    data class TranslateClicked(override val source: Source) : DisplayActions(source)

    data class HomepageClicked(override val source: Source) : DisplayActions(source)

    data class SummarizeClicked(override val source: Source) : DisplayActions(source)

    data class ShortcutLongClicked(override val source: Source) : DisplayActions(source)

    data class EditShortcutClicked(override val source: Source) : DisplayActions(source)

    // Fork: a pinned extension's toolbar button was tapped.
    data class ExtensionActionClicked(val extensionId: String) : DisplayActions(Source.AddressBar.BrowserEnd)

    // Fork: long-press menu on a pinned extension — move it one slot or unpin it.
    data class ExtensionMoveClicked(val extensionId: String, val delta: Int) :
        DisplayActions(Source.AddressBar.BrowserEnd)
    data class ExtensionUnpinClicked(val extensionId: String) : DisplayActions(Source.AddressBar.BrowserEnd)

    // Fork: the long-press menu of a pinned extension was opened, and one of the
    // extension's own entries in it was tapped.
    data class ExtensionMenuOpened(val extensionId: String) :
        DisplayActions(Source.AddressBar.BrowserEnd)
    data class ExtensionMenuItemClicked(val extensionId: String, val itemKey: String) :
        DisplayActions(Source.AddressBar.BrowserEnd)

    // Fork: the manage-extensions button at the end of the pinned extension row.
    data object ManageExtensionsClicked : DisplayActions(Source.AddressBar.BrowserEnd)

    // Fork: the Mozilla-account avatar left of the menu — a tap runs "Sync now",
    // a long press opens the account screen.
    data object SyncNowClicked : DisplayActions(Source.AddressBar.BrowserEnd)
    data object AccountSettingsClicked : DisplayActions(Source.AddressBar.BrowserEnd)

    // Fork: long-pressing the menu button opens the 白い熊 火狐 UI page.
    data class MenuLongClicked(override val source: Source) : DisplayActions(source)
}

@VisibleForTesting
internal sealed class StartPageActions(override val source: Source) : BrowserToolbarEvent {
    data object SiteInfoClicked : StartPageActions(Source.AddressBar.PageStart)

    data object ProxyActivationAnimationFinished : StartPageActions(Source.AddressBar.PageStart)
}

@VisibleForTesting
internal sealed class TabCounterInteractions : BrowserToolbarEvent {
    data class TabCounterClicked(override val source: Source) : TabCounterInteractions()

    data class TabCounterLongClicked(override val source: Source) : TabCounterInteractions()

    data class AddNewTab(override val source: Source) : TabCounterInteractions()

    data class AddNewPrivateTab(override val source: Source) : TabCounterInteractions()

    data object CloseCurrentTab : TabCounterInteractions()
}

@VisibleForTesting
internal sealed class PageOriginInteractions : BrowserToolbarEvent {
    data object OriginClicked : PageOriginInteractions()
}

@VisibleForTesting
internal sealed class PageEndActionsInteractions(override val source: Source) : BrowserToolbarEvent {
    data class ReaderModeClicked(val isActive: Boolean) : PageEndActionsInteractions(Source.AddressBar.PageEnd)

    data class PictureInPictureClicked(val isActive: Boolean) : PageEndActionsInteractions(Source.AddressBar.PageEnd)
}

internal object BrowserToolbarTestTags {
    const val SITE_INFO_LOCAL_FILE = "browser.toolbar.site.info.local.file"
    const val SITE_INFO_UNKNOWN = "browser.toolbar.site.info.unknown"
    const val SITE_INFO_SECURE = "browser.toolbar.site.info.secure"
    const val SITE_INFO_INSECURE_CONNECTION = "browser.toolbar.site.info.insecure.connection"
    const val SITE_INFO_TRACKING_PROTECTION_OFF = "browser.toolbar.site.info.tracking.protection.off"
}

/**
 * [Middleware] responsible for configuring and handling interactions with the composable toolbar.
 *
 * @param uiContext [Context] used for various system interactions.
 * @param appStore [AppStore] allowing to integrate with other features of the applications.
 * @param browserScreenStore [BrowserScreenStore] used for integration with other browser screen functionalities.
 * @param browserStore [BrowserStore] to sync from.
 * @param ipProtectionStore [IPProtectionStore] to observe IP protection proxy status.
 * @param permissionsStorage [SitePermissionsStorage] to find currently selected tab site permissions.
 * @param bookmarksStorage [BookmarksStorage] to read and write bookmark data related to the current site.
 * @param trackingProtectionUseCases [TrackingProtectionUseCases] allowing to query tracking protection data of the
 *   current tab.
 * @param useCases [UseCases] helping this integrate with other features of the applications.
 * @param sessionUseCases [SessionUseCases] for interacting with the current session.
 * @param pictureInPictureUseCases [PictureInPictureUseCases] for opening and closing the picture-in-picture window.
 * @param shareUseCases [ShareUseCases] for sharing content via the system share sheet or the in-app [ShareFragment].
 * @param nimbusComponents [NimbusComponents] used for accessing Nimbus events to use in telemetry.
 * @param clipboard [ClipboardHandler] to use for reading from device's clipboard.
 * @param publicSuffixList [PublicSuffixList] used to obtain the base domain of the current site.
 * @param settings [Settings] for accessing user preferences.
 * @param summarizationFeatureSettings Web content summarization settings.
 * @param translationsFeatureSettings Web content translations availability status.
 * @param listenSettings Listen to Page availability status.
 * @param menuCustomizationRepository [MenuCustomizationRepository] persisting the user's browser menu customization.
 * @param navController [NavController] to use for navigating to other in-app destinations.
 * @param summarizationNavigator [SummarizationNavigator] used to navigate to the summarization screen.
 * @param browsingModeManager [BrowsingModeManager] for querying the current browsing mode.
 * @param readerModeController [ReaderModeController] for showing or hiding the reader view UX.
 * @param thumbnailsFeature [BrowserThumbnails] for requesting screenshots of the current tab.
 * @param isWideScreen Callback for checking if the screen is wide.
 * @param isTallScreen Callback for checking if the screen is tall.
 * @param scope [CoroutineScope] used for running long running operations in background.
 * @param ioDispatcher [CoroutineDispatcher] to use for IO operations.
 */
@Suppress("LargeClass", "LongParameterList", "TooManyFunctions")
class BrowserToolbarMiddleware(
    private val uiContext: Context,
    private val appStore: AppStore,
    private val browserScreenStore: BrowserScreenStore,
    private val browserStore: BrowserStore,
    private val ipProtectionStore: IPProtectionStore,
    private val permissionsStorage: SitePermissionsStorage,
    private val bookmarksStorage: BookmarksStorage,
    private val trackingProtectionUseCases: TrackingProtectionUseCases,
    private val useCases: UseCases,
    private val sessionUseCases: SessionUseCases = SessionUseCases(browserStore),
    private val pictureInPictureUseCases: PictureInPictureUseCases,
    private val shareUseCases: ShareUseCases,
    private val nimbusComponents: NimbusComponents,
    private val clipboard: ClipboardHandler,
    private val publicSuffixList: PublicSuffixList,
    private val settings: Settings,
    private val summarizationFeatureSettings: SummarizationFeatureDiscoveryConfiguration,
    private val translationsFeatureSettings: TranslationsEnabledSettings,
    private val listenSettings: ListenSettings,
    private val menuCustomizationRepository: MenuCustomizationRepository? = null,
    private val navController: NavController,
    private val summarizationNavigator: SummarizationNavigator,
    private val browsingModeManager: BrowsingModeManager,
    private val readerModeController: ReaderModeController,
    private val thumbnailsFeature: () -> BrowserThumbnails?,
    private val isWideScreen: () -> Boolean,
    private val isTallScreen: () -> Boolean,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : Middleware<BrowserToolbarState, BrowserToolbarAction> {
    // Fork: the account plumbing behind the toolbar's Sync-now button. Resolved lazily
    // because a middleware is built while the activity is still coming up.
    private val syncStore by lazy { uiContext.components.backgroundServices.syncStore }
    private val accountManager by lazy { uiContext.components.backgroundServices.accountManager }

    // Fork: what that button is showing, and the flash/timeout job driving it back to rest.
    private var syncButtonState = SyncButtonState.IDLE
    private var syncFlashJob: Job? = null

    // Fork: the deadline is its own job. Sharing one with the flash meant the timeout
    // could cancel itself while running, and made "which job is this?" depend on
    // whichever ran last.
    private var syncTimeoutJob: Job? = null

    // Fork: only a sync 白い熊 started from the toolbar gets a flash — background and
    // startup syncs must stay silent.
    private var isSyncRequestedFromToolbar = false

    // Fork: the one fetch-and-retry loop for the account avatar, so that the many
    // triggers below never run two fetches side by side.
    private var avatarJob: Job? = null

    @Suppress("LongMethod", "CyclomaticComplexMethod", "NestedBlockDepth", "ReturnCount", "CognitiveComplexMethod")
    override fun invoke(
        store: Store<BrowserToolbarState, BrowserToolbarAction>,
        next: (BrowserToolbarAction) -> Unit,
        action: BrowserToolbarAction,
    ) {
        when (action) {
            is Init -> {
                next(action)

                appStore.dispatch(SearchEnded)

                updateStartBrowserActions(store)
                updateStartPageActions(store)
                updateCurrentPageOrigin(store)
                updateEndPageActions(store)

                scope.launch {
                    updateEndBrowserActions(store)
                    updateNavigationActions(store)
                }

                observeProgressBarUpdates(store)
                observeOrientationChanges(store)
                observeTabsCountUpdates(store)
                observeExtensionsUpdates(store)
                observeSyncUpdates(store)
                observeMenuHighlightChanges(store)
                observeAcceptingCancellingPrivateDownloads(store)
                observePageNavigationStatus(store)
                observePageOriginUpdates(store)
                observeSelectedTabBookmarkedUpdates(store)
                observeReaderModeUpdates(store)
                observeMediaSessionUpdates(store)
                observePageTranslationsUpdates(store)
                observeTranslationsFeatureAvailabilityUpdates(store)
                observePageRefreshUpdates(store)
                observePageTrackingProtectionUpdates(store)
                observePageSecurityUpdates(store)
                observePermissionHighlightsUpdates(store)
                observeIPProtectionUpdates(store)
                observeTabReloadCoverUpdates(store)
                observeListenToPageUpdates(store)
            }

            is StartPageActions.SiteInfoClicked -> {
                onSiteInfoClicked()
                next(action)
            }

            is StartPageActions.ProxyActivationAnimationFinished -> {
                ipProtectionStore.dispatch(IPProtectionAction.ActivationAction.ProxyActivationShown)
                next(action)
            }

            is MenuClicked -> {
                navController.nav(
                    R.id.browserFragment,
                    BrowserFragmentDirections.actionBrowserFragmentToMenuFragment(
                        accessPoint = MenuAccessPoint.Browser
                    ),
                )

                next(action)
            }

            is TabCounterClicked -> {
                thumbnailsFeature()
                    ?.requestScreenshot(trigger = BrowserThumbnailsFacts.CaptureAttemptedTriggers.TAB_COUNTER_CLICK)

                navController.nav(
                    R.id.browserFragment,
                    BrowserFragmentDirections.actionGlobalTabManagementFragment(
                        page =
                            when (browsingModeManager.mode) {
                                Normal -> Page.NormalTabs
                                Private -> Page.PrivateTabs
                            }
                    ),
                )

                next(action)
            }
            is AddNewTab -> {
                openNewTab(Normal)
                next(action)
            }
            is AddNewPrivateTab -> {
                openNewTab(Private)
                next(action)
            }
            is CloseCurrentTab -> {
                browserStore.state.selectedTab?.let { selectedTab ->
                    val isLastTab = browserStore.state.getNormalOrPrivateTabs(selectedTab.content.private).size == 1

                    if (!isLastTab) {
                        useCases.tabsUseCases.removeTab(selectedTab.id, selectParentIfExists = true)
                        appStore.dispatch(CurrentTabClosed(selectedTab.content.private))
                        return@let
                    }

                    if (!selectedTab.content.private) {
                        navController.navigate(
                            BrowserFragmentDirections.actionGlobalHome(sessionToDelete = selectedTab.id)
                        )
                    }

                    val privateDownloads =
                        browserStore.state.downloads.filter {
                            it.value.private && it.value.isActiveDownload()
                        }
                    if (privateDownloads.isNotEmpty() && !browserScreenStore.state.cancelPrivateDownloadsAccepted) {
                        browserScreenStore.dispatch(
                            BrowserScreenAction.ClosingLastPrivateTab(
                                tabId = selectedTab.id,
                                inProgressPrivateDownloads = privateDownloads.size,
                            )
                        )
                    } else {
                        navController.navigate(
                            BrowserFragmentDirections.actionGlobalHome(sessionToDelete = selectedTab.id)
                        )
                    }
                }
            }

            is OriginClicked -> {

                val selectedTab = browserStore.state.selectedTab ?: return
                val searchTerms = selectedTab.content.searchTerms
                if (searchTerms.isBlank()) {
                    navController.navigate(
                        BrowserFragmentDirections.actionGlobalHome(
                            focusOnAddressBar = true,
                            sessionToStartSearchFor = selectedTab.id,
                        )
                    )
                } else {
                    if (!settings.showAddressBarInFocusMode) {
                        store.dispatch(SearchQueryUpdated(BrowserToolbarQuery(searchTerms), true))
                    }
                    appStore.dispatch(SearchStarted(selectedTab.id))
                }
            }
            is CopyToClipboardClicked -> {

                val selectedTab = browserStore.state.selectedTab
                val url = selectedTab?.readerState?.activeUrl ?: selectedTab?.content?.url
                val isPrivate = selectedTab?.content?.private ?: true

                if (isPrivate) {
                    clipboard.sensitiveText = url
                } else {
                    clipboard.text = url
                }

                // Android 13+ shows by default a popup for copied text.
                // Avoid overlapping popups informing the user when the URL is copied to the clipboard.
                // and only show our snackbar when Android will not show an indication by default.
                // See
                // https://developer.android.com/develop/ui/views/touch-and-input/copy-paste#duplicate-notifications).
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                    appStore.dispatch(URLCopiedToClipboard)
                }
            }
            is PasteFromClipboardClicked -> {
                store.dispatch(SearchQueryUpdated(BrowserToolbarQuery(clipboard.text.orEmpty()), true))
                appStore.dispatch(SearchStarted(browserStore.state.selectedTabId))
            }
            is LoadFromClipboardClicked -> {
                clipboard.extractURL()?.let {
                    val searchEngine = reconcileSelectedEngine()
                    val selectedTabId = browserStore.state.selectedTabId ?: return
                    val searchAccessPoint = MetricsUtils.Source.ACTION
                    if (it.isUrl() || searchEngine == null) {
                        browserStore.dispatch(
                            ContentAction.UpdateSearchTermsAction(
                                selectedTabId,
                                "",
                            )
                        )
                    } else {
                        browserStore.dispatch(
                            ContentAction.UpdateSearchTermsAction(
                                selectedTabId,
                                it,
                            )
                        )
                        MetricsUtils.recordSearchMetrics(
                            engine = searchEngine,
                            isDefault = true,
                            searchAccessPoint = searchAccessPoint,
                            nimbusEventStore = nimbusComponents.events,
                        )
                    }

                    useCases.fenixBrowserUseCases.loadUrlOrSearch(
                        searchTermOrURL = it,
                        newTab = false,
                        searchEngine = searchEngine,
                        private = browsingModeManager.mode == Private,
                        accessPoint = searchAccessPoint.toSearchAccessPoint(),
                    )
                }
                    ?: run {
                        Logger("BrowserOriginContextMenu").error("Clipboard contains URL but unable to read text")
                    }
            }
            is NavigateBackClicked -> {
                browserStore.state.selectedTab?.let {
                    when {
                        settings.enableHomepageAsNewTab -> browserStore.dispatch(EngineAction.GoBackAction(it.id))
                        it.hasUrlOfAHomeScreenStory() -> {
                            // First attempting to go back to the existing home fragment
                            // to preserve its scroll position.
                            val popToExistingHomeFragment = navController.popBackStack(R.id.homeFragment, false)
                            if (!popToExistingHomeFragment) {
                                navController.nav(
                                    id = R.id.browserFragment,
                                    directions = NavGraphDirections.actionGlobalHome(),
                                )
                            }
                        }
                        it.hasUrlOfAStoriesScreenStory() -> {
                            // First attempting to go back to the existing stories fragment
                            // to preserve its scroll position.
                            val popToExistingStoriesFragment = navController.popBackStack(R.id.storiesFragment, false)
                            if (!popToExistingStoriesFragment) {
                                navController.nav(
                                    id = R.id.browserFragment,
                                    directions = BrowserFragmentDirections.actionBrowserFragmentToStoriesFragment(),
                                )
                            }
                        }
                        else -> browserStore.dispatch(EngineAction.GoBackAction(it.id))
                    }
                }
                next(action)
            }
            is NavigateBackLongClicked -> {
                showTabHistory()
                next(action)
            }
            is NavigateForwardClicked -> {
                browserStore.state.selectedTab?.let {
                    browserStore.dispatch(EngineAction.GoForwardAction(it.id))
                }
                next(action)
            }
            is NavigateForwardLongClicked -> {
                showTabHistory()
                next(action)
            }

            is ReaderModeClicked -> {
                when (action.isActive) {
                    true -> {
                        readerModeController.hideReaderView()
                    }
                    false -> {
                        readerModeController.showReaderView()
                    }
                }

                next(action)
            }

            is PictureInPictureClicked -> {
                if (action.isActive) {
                    pictureInPictureUseCases.closeWindow()
                } else {
                    pictureInPictureUseCases.request()
                }
                next(action)
            }

            is TranslateClicked -> {

                appStore.dispatch(SnackbarDismissed)
                navController.navigateSafe(
                    resId = R.id.browserFragment,
                    directions = BrowserFragmentDirections.actionBrowserFragmentToTranslationsDialogFragment(),
                )
                next(action)
            }

            is RefreshClicked -> {
                val tabId = browserStore.state.selectedTabId
                if (action.bypassCache) {
                    sessionUseCases.reload.invoke(
                        tabId,
                        flags = LoadUrlFlags.select(LoadUrlFlags.BYPASS_CACHE),
                    )
                } else {
                    sessionUseCases.reload(tabId)
                }
                next(action)
            }
            is StopRefreshClicked -> {
                val tabId = browserStore.state.selectedTabId
                sessionUseCases.stopLoading(tabId)
                next(action)
            }

            is AddBookmarkClicked -> {
                browserStore.state.selectedTab?.let { selectedTab ->
                    scope.launch(ioDispatcher) {
                        val result =
                            useCases.bookmarksUseCases.addBookmark(
                                url = selectedTab.content.url,
                                title = selectedTab.content.title,
                            )
                        appStore.dispatch(
                            BookmarkAction.BookmarkAdded(
                                guidToEdit = result.guidToEdit,
                                parentNode = result.parentNode,
                                source = action.source.toMetricSource(),
                            )
                        )
                    }
                }

                next(action)
            }

            is EditBookmarkClicked -> {
                val selectedTab = browserStore.state.selectedTab ?: return

                scope.launch(Dispatchers.Main) {
                    val guidToEdit: String? =
                        withContext(ioDispatcher) {
                            bookmarksStorage
                                .getBookmarksWithUrl(selectedTab.content.url)
                                .getOrDefault(listOf())
                                .firstOrNull()
                                ?.guid
                        }

                    guidToEdit?.let { guid ->
                        navController.navigateSafe(
                            R.id.browserFragment,
                            BrowserFragmentDirections.actionGlobalBookmarkEditFragment(
                                guidToEdit = guid,
                                requiresSnackbarPaddingForToolbar = true,
                            ),
                        )
                    }
                }

                next(action)
            }

            is ShareClicked -> {
                val selectedTab = browserStore.state.selectedTab ?: return
                shareUseCases.shareUrl(
                    id = selectedTab.id,
                    url = selectedTab.content.url,
                    title = selectedTab.content.title,
                    source = ShareSource.BROWSER_TOOLBAR,
                    isPrivate = selectedTab.content.private,
                    isCustomTab = false,
                    navigateToShareFragment = {
                        navController.nav(
                            R.id.browserFragment,
                            BrowserFragmentDirections.actionGlobalShareFragment(
                                sessionId = selectedTab.id,
                                data =
                                    arrayOf(
                                        ShareData(
                                            url = selectedTab.content.url,
                                            title = selectedTab.content.title,
                                            private = selectedTab.content.private,
                                        )
                                    ),
                                showPage = true,
                            ),
                        )
                    },
                )

                next(action)
            }

            is HomepageClicked -> {
                if (settings.enableHomepageAsNewTab) {
                    useCases.fenixBrowserUseCases.navigateToHomepage()
                } else {
                    val directions = BrowserFragmentDirections.actionGlobalHome()
                    navController.navigate(directions)
                }
                next(action)
            }

            is SummarizeClicked -> {
                scope.launch {
                    summarizationNavigator.navigateToSummarizationIfEligible(
                        navController = navController,
                        fromShakeGesture = false,
                    )
                }
                next(action)
            }

            is EditShortcutClicked -> {
                navController.nav(
                    R.id.browserFragment,
                    BrowserFragmentDirections.actionGlobalCustomizationFragment(
                        preferenceToScrollTo =
                            uiContext.getString(R.string.pref_key_customization_category_toolbar_shortcut)
                    ),
                )

                next(action)
            }

            // Fork: long-press on the menu button jumps to the 白い熊 火狐 UI page.
            is DisplayActions.MenuLongClicked -> {
                navController.navigate(NavGraphDirections.actionGlobalKakoUiSettingsFragment())
                next(action)
            }

            // Fork: invoke the extension's browser action exactly like the menu entry
            // does — the engine then fires the extension's click event or opens its
            // popup (surfaced by WebExtensionPopupObserver as on desktop).
            is DisplayActions.ExtensionActionClicked -> {
                val state = browserStore.state
                val global = state.extensions[action.extensionId]?.browserAction
                val tabOverride = state.selectedTab?.extensionState?.get(action.extensionId)?.browserAction
                val effective = tabOverride?.let { override ->
                    global?.copyWithOverride(override) ?: override
                } ?: global
                effective?.onClick?.invoke()
                next(action)
            }

            // Fork: reorder a pinned extension one slot and rebuild the toolbar so
            // the move shows immediately.
            is DisplayActions.ExtensionMoveClicked -> {
                val ids = settings.toolbarPinnedExtensions
                    .split(",").filter { it.isNotEmpty() }.toMutableList()
                val from = ids.indexOf(action.extensionId)
                val to = from + action.delta
                if (from != -1 && to in ids.indices) {
                    ids.removeAt(from)
                    ids.add(to, action.extensionId)
                    settings.toolbarPinnedExtensions = ids.joinToString(",")
                    scope.launch { updateEndBrowserActions(store) }
                }
                next(action)
            }

            // Fork: open the Manage Extensions page.
            is DisplayActions.ManageExtensionsClicked -> {
                navController.navigate(NavGraphDirections.actionGlobalAddonsManagementFragment())
                next(action)
            }

            // Fork: the account button — sync now, or sort the account out first.
            is DisplayActions.SyncNowClicked -> {
                onSyncNowClicked(store)
                next(action)
            }

            // Fork: long-pressing it opens the account screen instead of syncing.
            is DisplayActions.AccountSettingsClicked -> {
                navigateToAccountScreen()
                next(action)
            }

            // Fork: the long-press menu is on screen -- let the extension know, so its
            // menus.onShown listener can refresh the entries for the next opening.
            is DisplayActions.ExtensionMenuOpened -> {
                KakoExtensionMenus.notifyShown(action.extensionId)
                next(action)
            }

            // Fork: hand a tap on one of the extension's own entries back to it.
            is DisplayActions.ExtensionMenuItemClicked -> {
                KakoExtensionMenus.click(action.extensionId, action.itemKey)
                next(action)
            }

            // Fork: unpin a pinned extension from its long-press menu.
            is DisplayActions.ExtensionUnpinClicked -> {
                settings.toolbarPinnedExtensions = settings.toolbarPinnedExtensions
                    .split(",")
                    .filter { it.isNotEmpty() && it != action.extensionId }
                    .joinToString(",")
                scope.launch { updateEndBrowserActions(store) }
                next(action)
            }

            else -> next(action)
        }
    }

    private fun showTabHistory() =
        navController.nav(
            R.id.browserFragment,
            BrowserFragmentDirections.actionGlobalTabHistoryDialogFragment(activeSessionId = null),
        )

    private fun onSiteInfoClicked() {
        val tab = browserStore.state.selectedTab ?: return
        scope.launch(ioDispatcher) {
            val sitePermissions: SitePermissions? =
                tab.content.url.getOrigin()?.let { origin ->
                    permissionsStorage.findSitePermissionsBy(origin, private = tab.content.private)
                }

            scope.launch(Dispatchers.Main) {
                trackingProtectionUseCases.containsException(tab.id) { hasTrackingProtectionException ->
                    scope.launch {
                        val isTrackingProtectionEnabled =
                            tab.trackingProtection.enabled && !hasTrackingProtectionException
                        val directions =
                            BrowserFragmentDirections.actionBrowserFragmentToTrustPanelFragment(
                                sessionId = tab.id,
                                url = tab.content.url,
                                title = tab.content.title,
                                isLocalPdf = tab.content.url.isContentUrl(),
                                isSecured = tab.content.securityInfo.isSecure,
                                sitePermissions = sitePermissions,
                                certificate = tab.content.securityInfo.certificate,
                                permissionHighlights = tab.content.permissionHighlights,
                                isTrackingProtectionEnabled = isTrackingProtectionEnabled,
                            )
                        navController.nav(
                            R.id.browserFragment,
                            directions,
                        )
                    }
                }
            }
        }
    }

    private fun updateStartBrowserActions(store: Store<BrowserToolbarState, BrowserToolbarAction>) =
        store.dispatch(BrowserActionsStartUpdated(buildStartBrowserActions()))

    private fun updateStartPageActions(store: Store<BrowserToolbarState, BrowserToolbarAction>) =
        store.dispatch(BrowserDisplayToolbarAction.PageActionsStartUpdated(buildStartPageActions()))

    private suspend fun updateEndBrowserActions(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        val (inlineActions, secondRowActions) = buildEndBrowserActionRows()
        store.dispatch(BrowserActionsEndUpdated(inlineActions))
        store.dispatch(BrowserActionsSecondRowUpdated(secondRowActions))
    }

    /**
     * Fork: the pinned extension buttons depend on [browserStore]'s extension state,
     * which is empty while extensions are still loading at cold start — rebuild the
     * trailing actions whenever it changes so the icons appear without a re-entry.
     */
    private fun observeExtensionsUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.extensions }
            .collect {
                updateEndBrowserActions(store)
            }
        }
    }

    private fun buildStartPageActions(): List<Action> {
        return listOf(
                ToolbarActionConfig(ToolbarAction.SiteInfo) {
                    !browserScreenStore.state.readerModeStatus.isActive
                }
            )
            .filter { config ->
                config.isVisible()
            }
            .map { config ->
                buildAction(config.action, Source.AddressBar.PageStart)
            }
    }

    private fun updateEndPageActions(store: Store<BrowserToolbarState, BrowserToolbarAction>) =
        store.dispatch(PageActionsEndUpdated(buildEndPageActions()))

    /**
     * Devices wider than 600dp:
     * - The navigation buttons (forward, back, and refresh) are always shown on the left side of the address bar.
     */
    private fun buildStartBrowserActions(): List<Action> {
        val isWideScreen = isWideScreen()

        return listOf(
                ToolbarActionConfig(ToolbarAction.Back) { isWideScreen },
                ToolbarActionConfig(ToolbarAction.Forward) { isWideScreen },
                ToolbarActionConfig(ToolbarAction.RefreshOrStop) { isWideScreen },
            )
            .filter { config ->
                config.isVisible()
            }
            .map { config ->
                buildAction(config.action, Source.AddressBar.BrowserStart)
            }
    }

    /**
     * Devices wider than 600dp:
     * - The page action buttons (Share and Translate), which were removed from smaller devices, are shown again.
     */
    private fun buildEndPageActions(): List<Action> {
        val isWideScreen = isWideScreen()
        val tabStripEnabled = settings.isTabStripEnabled
        val simpleShortcut = ShortcutType.fromValue(settings.activeSimpleToolbarShortcutKey)
        val translateShortcutEnabled = simpleShortcut == ShortcutType.TRANSLATE
        val shareShortcutEnabled = simpleShortcut == ShortcutType.SHARE

        return listOf(
                ToolbarActionConfig(ToolbarAction.ReaderMode) {
                    browserScreenStore.state.readerModeStatus.isAvailable
                },
                ToolbarActionConfig(ToolbarAction.PictureInPicture) {
                    settings.isPictureInPictureWindowAvailable &&
                        !browserScreenStore.state.readerModeStatus.isAvailable &&
                        browserStore.state.selectedTab?.mediaSessionState != null
                },
                ToolbarActionConfig(ToolbarAction.Translate) {
                    browserScreenStore.state.pageTranslationStatus.isTranslationPossible &&
                        isWideScreen &&
                        FxNimbus.features.translations.value().mainFlowToolbarEnabled &&
                        !translateShortcutEnabled
                },
                ToolbarActionConfig(ToolbarAction.Share) {
                    isWideScreen && !tabStripEnabled && !shareShortcutEnabled
                },
            )
            .filter { config ->
                config.isVisible()
            }
            .map { config ->
                buildAction(config.action, Source.AddressBar.PageEnd)
            }
    }

    /**
     * Fork: distributes the trailing toolbar actions over the address-bar row and
     * the 白い熊 火狐 second row. Single-row mode keeps upstream's order (shortcut,
     * pinned extensions, tab counter, account, menu) inline; two-row mode keeps the
     * shortcut (the new-tab plus) right of the address bar and moves the pinned
     * extensions — followed by a manage-extensions button — tab counter, account
     * button and menu to the second row.
     */
    private suspend fun buildEndBrowserActionRows(): Pair<List<Action>, List<Action>> {
        val isWideWindow = isWideScreen()
        val isTallWindow = isTallScreen()
        val shouldUseExpandedToolbar = settings.shouldUseExpandedToolbar
        val showEndActions = !shouldUseExpandedToolbar || !isTallWindow || isWideWindow
        if (!showEndActions) return Pair(emptyList(), emptyList())

        val primary = ShortcutType.fromValue(settings.activeSimpleToolbarShortcutKey)?.toToolbarAction()
            ?.let {
                buildAction(
                    toolbarAction = it,
                    source = Source.AddressBar.BrowserEnd,
                    isShortcut = true,
                )
            }
        // The account button sits immediately left of the menu, closing the row.
        val counterSyncAndMenu = listOf(
            buildAction(ToolbarAction.TabCounter, Source.AddressBar.BrowserEnd),
            buildSyncAction(),
            buildAction(ToolbarAction.Menu, Source.AddressBar.BrowserEnd),
        )
        val extensions = buildPinnedExtensionActions()

        val twoRows = KakoTheme.isEnabled(uiContext) && KakoTheme.toolbarTwoRows(uiContext)
        return if (twoRows) {
            Pair(
                listOfNotNull(primary),
                extensions + buildManageExtensionsAction() + counterSyncAndMenu,
            )
        } else {
            Pair(listOfNotNull(primary) + extensions + counterSyncAndMenu, emptyList())
        }
    }

    /**
     * Fork: opens the Manage Extensions page — the desktop-style entry point at the
     * end of the pinned extension buttons.
     */
    private fun buildManageExtensionsAction(): Action = ActionButtonRes(
        drawableResId = iconsR.drawable.mozac_ic_extension_24,
        contentDescription = R.string.browser_menu_extensions,
        onClick = DisplayActions.ManageExtensionsClicked,
    )

    /**
     * Fork: the account button — 白い熊's Mozilla-account avatar, the same picture the
     * menu's account row wears, sitting immediately left of the menu. It doubles as the
     * report on the sync a tap starts: the sync glyph while one is in flight, a
     * checkmark flash once it lands, a warning when it fails. A long press opens the
     * account screen instead. The avatar itself is whatever [KakoSyncAvatar] has already
     * fetched; until then it is the generic glyph.
     */
    private fun buildSyncAction(): Action = when (syncButtonState) {
        SyncButtonState.SYNCING -> ActionButtonRes(
            drawableResId = iconsR.drawable.mozac_ic_sync_24,
            contentDescription = R.string.kako_sync_running,
            onClick = DisplayActions.SyncNowClicked,
            onLongClick = DisplayActions.AccountSettingsClicked,
        )

        SyncButtonState.SYNCED -> ActionButtonRes(
            drawableResId = iconsR.drawable.mozac_ic_checkmark_24,
            contentDescription = R.string.kako_sync_done,
            state = ActionButton.State.ACTIVE,
            onClick = DisplayActions.SyncNowClicked,
            onLongClick = DisplayActions.AccountSettingsClicked,
        )

        SyncButtonState.FAILED -> ActionButtonRes(
            drawableResId = iconsR.drawable.mozac_ic_warning_24,
            contentDescription = R.string.kako_sync_failed,
            onClick = DisplayActions.SyncNowClicked,
            onLongClick = DisplayActions.AccountSettingsClicked,
        )

        SyncButtonState.IDLE -> {
            val avatarUrl = syncStore.state.account?.avatar?.url
            val avatar = avatarUrl?.let { KakoSyncAvatar.drawable(uiContext, it, toolbarIconSizePx()) }
            // A rebuild that finds the picture missing makes sure a fetch is under way.
            if (avatarUrl != null && avatar == null) ensureAvatar()
            when (avatar) {
                null -> ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_avatar_circle_24,
                    contentDescription = R.string.kako_sync_now,
                    onClick = DisplayActions.SyncNowClicked,
                    onLongClick = DisplayActions.AccountSettingsClicked,
                )

                else -> ActionButton(
                    drawable = avatar,
                    // A photo must not be flooded by the theme tint.
                    shouldTint = false,
                    contentDescription = uiContext.getString(R.string.kako_sync_now),
                    onClick = DisplayActions.SyncNowClicked,
                    onLongClick = DisplayActions.AccountSettingsClicked,
                )
            }
        }
    }

    // Fork: the pinned extension buttons and the account avatar share one settable size.
    private fun toolbarIconSizePx(): Int =
        (KakoTheme.extensionIconSizeDp(uiContext) * uiContext.resources.displayMetrics.density).toInt()

    /**
     * Fork: the account button's tap. Signed in it runs a user-triggered sync — the same
     * "Sync now" the account settings page offers — with [observeSyncUpdates] reporting
     * how it ends. Signed out, or with a session that needs re-authenticating, there is
     * nothing to sync with yet, so it falls through to the account screen and the button
     * is never a dead end.
     */
    private fun onSyncNowClicked(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        if (syncStore.state.accountState != AccountState.Authenticated) {
            navigateToAccountScreen()
            return
        }

        isSyncRequestedFromToolbar = true
        setSyncButtonState(store, SyncButtonState.SYNCING)
        armSyncTimeout(store)
        scope.launch {
            accountManager.syncNow(SyncReason.User)

            // Fork: a dropped request is indistinguishable from a slow one until we
            // look. syncNow returns just as happily when it ignored us, and nothing
            // then moves SyncStatus, so observeSyncUpdates would never report and the
            // button would sit on the sync glyph until the deadline -- looking busy
            // while nothing whatsoever is happening. If the sync is still wanted and
            // the dispatcher never picked it up, say so now instead of in 30 seconds.
            delay(SYNC_START_GRACE_MS)
            if (isSyncRequestedFromToolbar && !accountManager.isSyncActive()) {
                flashSyncResult(store, SyncButtonState.FAILED, R.string.kako_sync_not_started)
            }
        }
    }

    /**
     * Fork: where the account button's long press goes — the same screen the menu's
     * account row opens for the state we are in: the account settings when signed in,
     * the re-authentication screen for a session that broke, sign-in when signed out.
     */
    private fun navigateToAccountScreen() = when (syncStore.state.accountState) {
        AccountState.Authenticated -> navController.nav(
            R.id.browserFragment,
            NavGraphDirections.actionGlobalAccountSettingsFragment(),
        )

        AccountState.AuthenticationProblem -> navController.nav(
            R.id.browserFragment,
            NavGraphDirections.actionGlobalAccountProblemFragment(
                entrypoint = FenixFxAEntryPoint.BrowserToolbar,
            ),
        )

        else -> navController.nav(
            R.id.browserFragment,
            NavGraphDirections.actionGlobalTurnOnSync(
                entrypoint = FenixFxAEntryPoint.BrowserToolbar,
            ),
        )
    }

    /**
     * Fork: keeps the account button in step with the account — the avatar is fetched
     * when the signed-in account or its picture changes — and with sync itself: a sync
     * started from this button flashes its verdict, while background and startup syncs
     * pass unannounced.
     */
    private fun observeSyncUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        syncStore.observeWhileActive {
            distinctUntilChangedBy { it.accountState to it.account?.avatar?.url }
                .collect {
                    // The rebuild starts the fetch itself when the picture is missing.
                    updateEndBrowserActions(store)
                }
        }

        // Whoever fetched the picture — the loop below, or the account screen's
        // download button — the button picks it up from here.
        scope.launch {
            KakoSyncAvatar.revision.collect { updateEndBrowserActions(store) }
        }

        syncStore.observeWhileActive {
            distinctUntilChangedBy { it.status }
                .collect { state ->
                    // Any finished sync, toolbar-started or not, proves the network is up:
                    // a picture still missing is fetched now rather than at the next retry.
                    if (state.status == SyncStatus.Idle) ensureAvatar(restart = true)

                    if (!isSyncRequestedFromToolbar) return@collect
                    when (state.status) {
                        SyncStatus.Started -> setSyncButtonState(store, SyncButtonState.SYNCING)
                        SyncStatus.Idle -> flashSyncResult(store, SyncButtonState.SYNCED)
                        SyncStatus.Error -> flashSyncResult(store, SyncButtonState.FAILED)
                        SyncStatus.NotInitialized, SyncStatus.LoggedOut -> Unit
                    }
                }
        }
    }

    /**
     * Fork: makes sure the account avatar is on its way. The first cut fetched it once,
     * when the account appeared, and a failure — the network not yet up when the app
     * started — left the generic glyph on the button until the next restart. This keeps
     * trying, backing off to [AVATAR_RETRY_DELAYS_MS]'s last step, until the picture is
     * in. [restart] abandons a loop that is waiting out a delay and tries at once.
     */
    private fun ensureAvatar(restart: Boolean = false) {
        val avatarUrl = syncStore.state.account?.avatar?.url ?: return
        if (KakoSyncAvatar.has(avatarUrl)) return
        if (avatarJob?.isActive == true) {
            if (!restart) return
            avatarJob?.cancel()
        }
        avatarJob = scope.launch {
            var attempt = 0
            while (true) {
                // The account may have changed or signed out while we waited.
                val url = syncStore.state.account?.avatar?.url ?: return@launch
                if (KakoSyncAvatar.has(url) || KakoSyncAvatar.prefetch(uiContext, url)) return@launch
                delay(AVATAR_RETRY_DELAYS_MS[attempt.coerceAtMost(AVATAR_RETRY_DELAYS_MS.lastIndex)])
                attempt++
            }
        }
    }

    /**
     * Fork: the flash — the verdict of a toolbar-started sync, held briefly on the button
     * and shown as a snackbar, after which the button goes back to wearing the avatar.
     */
    private fun flashSyncResult(
        store: Store<BrowserToolbarState, BrowserToolbarAction>,
        result: SyncButtonState,
        messageRes: Int = when (result) {
            SyncButtonState.FAILED -> R.string.kako_sync_failed
            else -> R.string.kako_sync_done
        },
    ) {
        isSyncRequestedFromToolbar = false
        // The verdict is in, so the deadline has nothing left to guard.
        syncTimeoutJob?.cancel()
        syncTimeoutJob = null
        syncFlashJob?.cancel()
        syncFlashJob = scope.launch {
            appStore.dispatch(ShowSnackbar(uiContext.getString(messageRes)))

            syncButtonState = result
            updateEndBrowserActions(store)
            delay(SYNC_FLASH_DURATION_MS)
            syncButtonState = SyncButtonState.IDLE
            updateEndBrowserActions(store)
        }
    }

    /**
     * Fork: a sync can end without ever reporting back — it is debounced away, or the
     * observer is paused — so the sync glyph is given a deadline instead of staying up
     * until the next tap.
     */
    private fun armSyncTimeout(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        syncTimeoutJob?.cancel()
        syncTimeoutJob = scope.launch {
            delay(SYNC_TIMEOUT_MS)
            // We are the deadline; clear the handle first so flashSyncResult does not
            // cancel the very coroutine calling it.
            syncTimeoutJob = null
            // Fork: a lapsed deadline used to drop the button back to the avatar in
            // silence, which reads exactly like a sync that worked. It did not work --
            // say so.
            flashSyncResult(store, SyncButtonState.FAILED, R.string.kako_sync_timeout)
        }
    }

    private fun setSyncButtonState(
        store: Store<BrowserToolbarState, BrowserToolbarAction>,
        state: SyncButtonState,
    ) {
        if (syncButtonState == state) return
        syncButtonState = state
        scope.launch { updateEndBrowserActions(store) }
    }

    /**
     * Fork: one toolbar button per pinned extension (Settings of the extension →
     * ツールバーに追加), carrying the extension's own browser-action icon and invoking
     * the action like desktop Firefox.
     */
    private suspend fun buildPinnedExtensionActions(): List<Action> {
        val pinnedIds = settings.toolbarPinnedExtensions.split(",").filter { it.isNotEmpty() }
        if (pinnedIds.isEmpty()) return emptyList()

        val state = browserStore.state
        val selectedTab = state.selectedTab
        val displayMetrics = uiContext.resources.displayMetrics
        val iconSize = (KakoTheme.extensionIconSizeDp(uiContext) * displayMetrics.density).toInt()

        return pinnedIds.mapNotNull { extensionId ->
            val extension = state.extensions[extensionId] ?: return@mapNotNull null
            if (!extension.enabled) return@mapNotNull null
            if (selectedTab?.content?.private == true && !extension.allowedInPrivateBrowsing) {
                return@mapNotNull null
            }
            val global = extension.browserAction
            val tabOverride = selectedTab?.extensionState?.get(extensionId)?.browserAction
            val extensionAction = tabOverride?.let { override ->
                global?.copyWithOverride(override) ?: override
            } ?: global ?: return@mapNotNull null

            val icon = runCatching { extensionAction.loadIcon?.invoke(iconSize) }.getOrNull()
            // loadIcon suspends on a non-cancellable GeckoResult.await(): if the view
            // scope died while we were suspended (close all tabs, exit, backgrounding),
            // the coroutine resumes anyway and would run on into fragment lambdas whose
            // requireContext() then throws. Stop here instead.
            coroutineContext.ensureActive()
            val contentDescription = extensionAction.title?.takeUnless { it.isBlank() }
                ?: extension.name
                ?: extensionId

            ActionButton(
                drawable = icon?.let { bitmap ->
                    // Scale to exactly the configured display size; pinning the bitmap
                    // density to the device's makes the drawable's intrinsic size honest.
                    val scaled = Bitmap.createScaledBitmap(bitmap, iconSize, iconSize, true)
                    scaled.density = displayMetrics.densityDpi
                    BitmapDrawable(uiContext.resources, scaled)
                } ?: AppCompatResources.getDrawable(uiContext, iconsR.drawable.mozac_ic_extension_24),
                shouldTint = icon == null,
                contentDescription = contentDescription,
                onClick = DisplayActions.ExtensionActionClicked(extensionId),
                // Long-press: the fork's own management entries (desktop-style
                // "move left/right" without leaving the toolbar), and below a yellow
                // rule whatever the extension itself offers -- the options it hangs off
                // a right-click of its toolbar button on the PC.
                onLongClick = CombinedEventAndMenu(
                    DisplayActions.ExtensionMenuOpened(extensionId),
                ) {
                    buildList {
                        add(
                            BrowserToolbarMenuButton(
                                icon = DrawableResIcon(iconsR.drawable.mozac_ic_back_24),
                                text = StringResText(R.string.kako_addon_move_left),
                                contentDescription =
                                    StringResContentDescription(R.string.kako_addon_move_left),
                                onClick = DisplayActions.ExtensionMoveClicked(extensionId, -1),
                            ),
                        )
                        add(
                            BrowserToolbarMenuButton(
                                icon = DrawableResIcon(iconsR.drawable.mozac_ic_forward_24),
                                text = StringResText(R.string.kako_addon_move_right),
                                contentDescription =
                                    StringResContentDescription(R.string.kako_addon_move_right),
                                onClick = DisplayActions.ExtensionMoveClicked(extensionId, 1),
                            ),
                        )
                        add(
                            BrowserToolbarMenuButton(
                                icon = DrawableResIcon(iconsR.drawable.mozac_ic_cross_24),
                                text = StringResText(R.string.kako_addon_remove_from_toolbar),
                                contentDescription =
                                    StringResContentDescription(R.string.kako_addon_remove_from_toolbar),
                                onClick = DisplayActions.ExtensionUnpinClicked(extensionId),
                            ),
                        )
                        addAll(extensionOwnMenuItems(extensionId))
                    }
                },
            )
        }
    }

    /**
     * Fork: the entries an extension itself contributes to its toolbar button, below a
     * yellow rule separating them from the fork's own management entries above.
     *
     * These come from `browser.menus` -- the API the fork adds to GeckoView, since
     * upstream ships it for desktop only. Empty for the great majority of extensions:
     * only those registering an item for the `browser_action`/`action` context have
     * anything to show here, which is exactly the set that offers options on a
     * right-click of the toolbar button on the PC.
     *
     * The popup has no submenus, so a nested entry is indented by its depth instead.
     * The list is a snapshot the engine last published: an extension that builds its
     * entries from `menus.onShown` sees that event fire on this opening, but its reply
     * only lands in time for the next one.
     */
    private fun extensionOwnMenuItems(extensionId: String): List<BrowserToolbarMenuItem> {
        val items = KakoExtensionMenus.itemsFor(extensionId)
        if (items.isEmpty()) return emptyList()

        return buildList {
            add(BrowserToolbarMenuAccentDivider)
            for (item in items) {
                if (item.type == KakoExtensionMenus.TYPE_SEPARATOR) {
                    add(BrowserToolbarMenuDivider)
                    continue
                }
                add(
                    BrowserToolbarMenuButton(
                        // A ticked checkbox or radio entry is marked the only way the
                        // popup can mark anything -- there is no check column.
                        icon = when {
                            item.checked -> DrawableResIcon(iconsR.drawable.mozac_ic_checkmark_24)
                            else -> null
                        },
                        text = StringText(EXTENSION_MENU_INDENT.repeat(item.depth) + item.title),
                        contentDescription = StringContentDescription(item.title),
                        // A disabled entry keeps its place but does nothing, as on the PC.
                        onClick = when {
                            item.enabled ->
                                DisplayActions.ExtensionMenuItemClicked(extensionId, item.key)
                            else -> null
                        },
                    ),
                )
            }
        }
    }

    /**
     * - Devices taller than 480dp:
     *     - The navigation bar is always shown (if the user enabled it).
     *
     * - Devices shorter than 480dp:
     *     - The navigation bar is hidden (even if the user enabled it).
     *     - The toolbar redesign customization option is also hidden.
     *
     *   Devices wider than 600dp:
     *     - The navigation bar is hidden. (even If user enabled it)
     *     - The toolbar redesign customization option is also hidden.
     */
    private suspend fun buildNavigationActions(): List<Action> {
        val isWideWindow = isWideScreen()
        val isTallWindow = isTallScreen()
        val shouldUseExpandedToolbar = settings.shouldUseExpandedToolbar
        val primarySlotAction =
            ShortcutType.fromValue(settings.toolbarExpandedShortcutKey)?.toToolbarAction(false) ?: getBookmarkAction()

        return listOf(
                ToolbarActionConfig(primarySlotAction) { shouldUseExpandedToolbar && isTallWindow && !isWideWindow },
                ToolbarActionConfig(ToolbarAction.Share) { shouldUseExpandedToolbar && isTallWindow && !isWideWindow },
                ToolbarActionConfig(ToolbarAction.NewTab) { shouldUseExpandedToolbar && isTallWindow && !isWideWindow },
                ToolbarActionConfig(ToolbarAction.TabCounter) {
                    shouldUseExpandedToolbar && isTallWindow && !isWideWindow
                },
                ToolbarActionConfig(ToolbarAction.Menu) { shouldUseExpandedToolbar && isTallWindow && !isWideWindow },
            )
            .filter { config ->
                config.isVisible()
            }
            .map { config ->
                buildAction(config.action, Source.NavigationBar)
            }
    }

    private suspend fun updateNavigationActions(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        store.dispatch(NavigationActionsUpdated(buildNavigationActions()))
    }

    private fun buildTabCounterMenu(source: Source, toolbarPosition: ToolbarPosition) =
        CombinedEventAndMenu(TabCounterLongClicked(source)) {
            val list =
                listOf(
                    BrowserToolbarMenuButton(
                        icon = DrawableResIcon(iconsR.drawable.mozac_ic_plus_24),
                        text = StringResText(tabcounterR.string.mozac_browser_menu_new_tab),
                        contentDescription = StringResContentDescription(tabcounterR.string.mozac_browser_menu_new_tab),
                        onClick = AddNewTab(source),
                    ),
                    BrowserToolbarMenuButton(
                        icon = DrawableResIcon(iconsR.drawable.mozac_ic_private_mode_fill_24),
                        text = StringResText(tabcounterR.string.mozac_browser_menu_new_private_tab),
                        contentDescription =
                            StringResContentDescription(tabcounterR.string.mozac_browser_menu_new_private_tab),
                        onClick = AddNewPrivateTab(source),
                    ),
                    BrowserToolbarMenuDivider,
                    BrowserToolbarMenuButton(
                        icon = DrawableResIcon(iconsR.drawable.mozac_ic_cross_24),
                        text = StringResText(tabcounterR.string.mozac_close_tab),
                        contentDescription = StringResContentDescription(tabcounterR.string.mozac_close_tab),
                        onClick = CloseCurrentTab,
                    ),
                )
            when (toolbarPosition) {
                ToolbarPosition.TOP -> {
                    list
                }
                ToolbarPosition.BOTTOM -> {
                    list.reversed()
                }
            }
        }

    private fun buildProgressBar(progress: Int = 0) = ProgressBarConfig(progress)

    private fun openNewTab(browsingMode: BrowsingMode) {
        if (settings.enableHomepageAsNewTab) {
            useCases.fenixBrowserUseCases.addNewHomepageTab(private = browsingMode.isPrivate)
        } else {
            val focusOnAddressBar = !settings.enableHomepageSearchBar && !settings.enableHomepageTrendingRecentSearch

            browsingModeManager.mode = browsingMode
            navController.navigate(BrowserFragmentDirections.actionGlobalHome(focusOnAddressBar = focusOnAddressBar))
        }
    }

    private fun observeProgressBarUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.selectedTab?.content?.progress }
                .collect {
                    store.dispatch(UpdateProgressBarConfig(buildProgressBar(it.selectedTab?.content?.progress ?: 0)))
                }
        }
    }

    private fun observeOrientationChanges(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        appStore.observeWhileActive {
            distinctUntilChangedBy { it.orientation }
                .collect {
                    updateStartBrowserActions(store)
                    updateEndBrowserActions(store)
                    updateEndPageActions(store)
                    updateNavigationActions(store)
                }
        }
    }

    private fun observeTabsCountUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.tabs.size }
                .collect {
                    updateEndBrowserActions(store)
                    updateNavigationActions(store)
                }
        }
    }

    private fun observeMenuHighlightChanges(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        val customizationFlow = menuCustomizationRepository?.customizedMenuInfo ?: flowOf(null)
        scope.launch {
            combine(
                    appStore.flow().map { it.supportedMenuNotifications }.distinctUntilChanged(),
                    customizationFlow,
                ) { notifications, customizationInfo ->
                    BrowserMenuConfiguration.hasNotificationToShow(notifications, customizationInfo)
                }
                .distinctUntilChanged()
                .collect {
                    updateEndBrowserActions(store)
                    updateNavigationActions(store)
                }
        }
    }

    private fun observePageOriginUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            // Fork: the session context too, for the mark of a WireGuard tab — two tabs can
            // show the same address, one bound to a profile and one not.
            distinctUntilChangedBy { it.selectedTab?.content?.url to it.selectedTab?.contextId }
                .collect {
                    updateCurrentPageOrigin(store)
                    updateEndBrowserActions(store)
                    updateNavigationActions(store)
                }
        }
    }

    private fun observeIPProtectionUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        ipProtectionStore.observeWhileActive {
            // Includes proxyActivation so start page actions rebuild once the pending pill
            // animation is consumed (ProxyActivationShown), dropping the pill again.
            distinctUntilChangedBy { it.proxyStatus to it.proxyActivation }
                .collect {
                    updateStartPageActions(store)
                }
        }
    }

    private fun observeTranslationsFeatureAvailabilityUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.translationEngine.isEngineSupported }
                .collect {
                    updateEndBrowserActions(store)
                    updateNavigationActions(store)
                }
        }
        scope.launch {
            translationsFeatureSettings.isEnabled.collect {
                updateEndBrowserActions(store)
            }
        }
    }

    private fun updateCurrentPageOrigin(store: Store<BrowserToolbarState, BrowserToolbarAction>) = scope.launch {
        val url =
            browserStore.state.selectedTab?.content?.url?.let {
                it.applyRegistrableDomainSpan(publicSuffixList)
            }
        val searchTerms = browserStore.state.selectedTab?.content?.searchTerms ?: ""

        val baseDisplayUrl = url?.let { originalUrl ->
            if (originalUrl.toString() == ABOUT_HOME_URL) {
                // Default to showing the toolbar hint when the URL is ABOUT_HOME.
                ""
            } else if (searchTerms.isNotBlank()) {
                searchTerms
            } else {
                URLStringUtils.toDisplayUrl(originalUrl)
            }
        }
        val displayUrl =
            if (browserScreenStore.state.isShowingTabReloadCover && !baseDisplayUrl.isNullOrEmpty()) {
                TextUtils.concat(
                    uiContext.getText(R.string.browser_toolbar_cached_page_indicator),
                    " | ",
                    baseDisplayUrl,
                )
            } else {
                baseDisplayUrl
            }
        // Fork: a WireGuard tab says so, and which profile, in front of its address.
        val wgLabel = org.mozilla.fenix.kako.KakoWgTabs.label(browserStore.state.selectedTab?.contextId)
        val markedUrl =
            if (wgLabel != null && !displayUrl.isNullOrEmpty()) {
                TextUtils.concat(wgLabel, " | ", displayUrl)
            } else {
                displayUrl
            }

        store.dispatch(
            BrowserDisplayToolbarAction.PageOriginUpdated(
                PageOrigin(
                    hint = R.string.search_hint,
                    title = null,
                    url = markedUrl,
                    contextualMenuOptions = ContextualMenuOption.entries,
                    onClick = OriginClicked,
                )
            )
        )
    }

    private fun observePageSecurityUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.selectedTab?.content?.securityInfo }
                .collect {
                    updateStartPageActions(store)
                }
        }
    }

    private fun observeAcceptingCancellingPrivateDownloads(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserScreenStore.observeWhileActive {
            distinctUntilChangedBy { it.cancelPrivateDownloadsAccepted }
                .collect {
                    if (it.cancelPrivateDownloadsAccepted) {
                        store.dispatch(CloseCurrentTab)
                    }
                }
        }
    }

    private fun observeReaderModeUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserScreenStore.observeWhileActive {
            distinctUntilChangedBy { it.readerModeStatus }
                .collect {
                    updateStartPageActions(store)
                    updateEndPageActions(store)
                }
        }
    }

    private fun observeListenToPageUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        if (!listenSettings.available) return
        scope.launch {
            listenSettings.enabled.collect {
                updateStartPageActions(store)
                updateEndPageActions(store)
            }
        }
    }

    private fun observeMediaSessionUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy {
                (it.selectedTab?.mediaSessionState != null) to it.isSelectedTabInPictureInPicture()
            }
                .collect {
                    updateEndPageActions(store)
                }
        }
    }

    private fun BrowserState.isSelectedTabInPictureInPicture() =
        selectedTabId != null && pictureInPictureWindow.session?.tabId == selectedTabId

    private fun observeTabReloadCoverUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserScreenStore.observeWhileActive {
            distinctUntilChangedBy { it.isShowingTabReloadCover }
                .collect {
                    updateStartPageActions(store)
                    updateCurrentPageOrigin(store)
                }
        }
    }

    private fun observePageTranslationsUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserScreenStore.observeWhileActive {
            distinctUntilChangedBy { it.pageTranslationStatus }
                .collect {
                    updateEndPageActions(store)
                    if (ShortcutType.fromValue(settings.activeSimpleToolbarShortcutKey) == ShortcutType.TRANSLATE) {
                        updateEndBrowserActions(store)
                    }
                    if (ShortcutType.fromValue(settings.toolbarExpandedShortcutKey) == ShortcutType.TRANSLATE) {
                        updateNavigationActions(store)
                    }
                }
        }
    }

    private fun observePageNavigationStatus(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy {
                arrayOf(
                    it.selectedTab?.content?.canGoBack,
                    it.selectedTab?.content?.canGoForward,
                )
            }
                .collect {
                    updateStartBrowserActions(store)
                    if (ShortcutType.fromValue(settings.activeSimpleToolbarShortcutKey) == ShortcutType.BACK) {
                        updateEndBrowserActions(store)
                    }
                    if (ShortcutType.fromValue(settings.toolbarExpandedShortcutKey) == ShortcutType.BACK) {
                        updateNavigationActions(store)
                    }
                }
        }
    }

    private fun observePageRefreshUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.selectedTab?.content?.loading == true }
                .collect { updateStartBrowserActions(store) }
        }
    }

    private fun observePageTrackingProtectionUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.selectedTab?.trackingProtection }.collect { updateStartPageActions(store) }
        }
    }

    private fun observeSelectedTabBookmarkedUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        appStore.observeWhileActive {
            distinctUntilChangedBy {
                it.snackbarState is SnackbarState.BookmarkAdded || it.snackbarState is SnackbarState.BookmarkDeleted
            }
                .collect { isBookmarked ->
                    if (ShortcutType.fromValue(settings.activeSimpleToolbarShortcutKey) == ShortcutType.BOOKMARK) {
                        updateEndBrowserActions(store)
                    }
                    if (ShortcutType.fromValue(settings.toolbarExpandedShortcutKey) == ShortcutType.BOOKMARK) {
                        updateNavigationActions(store)
                    }
                }
        }
    }

    private fun observePermissionHighlightsUpdates(store: Store<BrowserToolbarState, BrowserToolbarAction>) {
        browserStore.observeWhileActive {
            distinctUntilChangedBy { it.selectedTab?.content?.permissionHighlights }
                .collect {
                    updateStartPageActions(store)
                }
        }
    }

    private inline fun <S : State, A : MVIAction> Store<S, A>.observeWhileActive(
        crossinline observe: suspend (Flow<S>.() -> Unit)
    ): Job = scope.launch { flow().observe() }

    /**
     * Fork: what the toolbar's account button is showing — the avatar at rest, the sync
     * a tap started, and the flash reporting how that sync ended.
     */
    private enum class SyncButtonState {
        IDLE,
        SYNCING,
        SYNCED,
        FAILED,
    }

    @VisibleForTesting
    internal enum class ToolbarAction {
        NewTab,
        Back,
        Forward,
        RefreshOrStop,
        Menu,
        ReaderMode,
        PictureInPicture,
        Translate,
        TabCounter,
        SiteInfo,
        Bookmark,
        EditBookmark,
        Share,
        Homepage,
        Summarize,
    }

    private data class ToolbarActionConfig(
        val action: ToolbarAction,
        val isShortcut: Boolean = false,
        val isVisible: () -> Boolean = { true },
    )

    private fun reconcileSelectedEngine(): SearchEngine? =
        appStore.state.searchState.selectedSearchEngine?.searchEngine
            ?: browserStore.state.search.selectedOrDefaultSearchEngine

    @Suppress("LongMethod", "CyclomaticComplexMethod", "CognitiveComplexMethod")
    @VisibleForTesting
    internal fun buildAction(
        toolbarAction: ToolbarAction,
        source: Source = Source.Unknown,
        isShortcut: Boolean = false,
    ): Action =
        when (toolbarAction) {
            ToolbarAction.NewTab ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_plus_24,
                    contentDescription =
                        if (browsingModeManager.mode == Private) {
                            R.string.home_screen_shortcut_open_new_private_tab_2
                        } else {
                            R.string.home_screen_shortcut_open_new_tab_2
                        },
                    onClick =
                        if (browsingModeManager.mode == Private) {
                            AddNewPrivateTab(source)
                        } else {
                            AddNewTab(source)
                        },
                )

            ToolbarAction.Back ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_back_24,
                    contentDescription = R.string.browser_menu_back,
                    state =
                        if (browserStore.state.canGoBackInHistoryOrToStories()) {
                            ActionButton.State.DEFAULT
                        } else {
                            ActionButton.State.DISABLED
                        },
                    onClick = NavigateBackClicked(source),
                    onLongClick = NavigateBackLongClicked(source),
                )

            ToolbarAction.Forward ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_forward_24,
                    contentDescription = R.string.browser_menu_forward,
                    state =
                        if (browserStore.state.selectedTab?.content?.canGoForward == true) {
                            ActionButton.State.DEFAULT
                        } else {
                            ActionButton.State.DISABLED
                        },
                    onClick = NavigateForwardClicked,
                    onLongClick = NavigateForwardLongClicked,
                )

            ToolbarAction.RefreshOrStop -> {
                if (browserStore.state.selectedTab?.content?.loading != true) {
                    ActionButtonRes(
                        drawableResId = iconsR.drawable.mozac_ic_arrow_clockwise_24,
                        contentDescription = R.string.browser_menu_refresh,
                        onClick = RefreshClicked(bypassCache = false),
                        onLongClick = RefreshClicked(bypassCache = true),
                    )
                } else {
                    ActionButtonRes(
                        drawableResId = iconsR.drawable.mozac_ic_cross_24,
                        contentDescription = R.string.browser_menu_stop,
                        onClick = StopRefreshClicked,
                    )
                }
            }

            ToolbarAction.Menu ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_more_vertical_round_24,
                    contentDescription = R.string.content_description_menu,
                    highlighted =
                        BrowserMenuConfiguration.hasNotificationToShow(
                            appStore.state.supportedMenuNotifications,
                            menuCustomizationRepository?.customizedMenuInfo?.value,
                        ),
                    onClick = MenuClicked(source),
                    onLongClick = DisplayActions.MenuLongClicked(source),
                )

            ToolbarAction.ReaderMode ->
                ActionButtonRes(
                    drawableResId =
                        if (browserScreenStore.state.readerModeStatus.isActive) {
                            if (listenSettings.shouldShow()) {
                                iconsR.drawable.mozac_ic_reader_view_headphones_fill_24
                            } else {
                                iconsR.drawable.mozac_ic_reader_view_fill_24
                            }
                        } else {
                            if (listenSettings.shouldShow()) {
                                iconsR.drawable.mozac_ic_reader_view_headphones_24
                            } else {
                                iconsR.drawable.mozac_ic_reader_view_24
                            }
                        },
                    contentDescription =
                        if (browserScreenStore.state.readerModeStatus.isActive) {
                            R.string.browser_menu_read_close
                        } else {
                            if (listenSettings.shouldShow()) {
                                R.string.browser_menu_read_or_listen
                            } else {
                                R.string.browser_menu_read
                            }
                        },
                    state =
                        if (browserScreenStore.state.readerModeStatus.isActive) {
                            ActionButton.State.ACTIVE
                        } else {
                            ActionButton.State.DEFAULT
                        },
                    onClick = ReaderModeClicked(browserScreenStore.state.readerModeStatus.isActive),
                )

            ToolbarAction.PictureInPicture -> {
                val isActive = browserStore.state.isSelectedTabInPictureInPicture()
                ActionButtonRes(
                    drawableResId =
                        if (isActive) {
                            iconsR.drawable.mozac_ic_picture_in_picture_close_24
                        } else {
                            iconsR.drawable.mozac_ic_picture_in_picture_24
                        },
                    contentDescription =
                        if (isActive) {
                            R.string.browser_toolbar_picture_in_picture_close
                        } else {
                            R.string.browser_toolbar_picture_in_picture
                        },
                    onClick = PictureInPictureClicked(isActive),
                )
            }

            ToolbarAction.Translate ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_translate_24,
                    contentDescription = R.string.browser_toolbar_translate,
                    state =
                        if (browserScreenStore.state.pageTranslationStatus.isTranslated) {
                            ActionButton.State.ACTIVE
                        } else {
                            ActionButton.State.DEFAULT
                        },
                    onClick = TranslateClicked(source),
                )

            ToolbarAction.TabCounter -> {
                val isInPrivateMode = browsingModeManager.mode.isPrivate
                val tabsCount = browserStore.state.getNormalOrPrivateTabs(isInPrivateMode).size

                val tabCounterDescription =
                    if (isInPrivateMode) {
                        uiContext.getString(tabcounterR.string.mozac_tab_counter_private, tabsCount.toString())
                    } else {
                        uiContext.getString(tabcounterR.string.mozac_tab_counter_open_tab_tray, tabsCount.toString())
                    }

                TabCounterAction(
                    count = tabsCount,
                    contentDescription = tabCounterDescription,
                    showPrivacyMask = isInPrivateMode,
                    onClick = TabCounterClicked(source),
                    onLongClick = buildTabCounterMenu(source, settings.toolbarPosition),
                )
            }

            ToolbarAction.SiteInfo -> {
                val highlight =
                    (browserStore.state.selectedTab?.content?.permissionHighlights?.permissionsChanged == true) ||
                        (browserStore.state.selectedTab?.trackingProtection?.ignoredOnTrackingProtection == true)
                val selectedTab = browserStore.state.selectedTab
                if (browserScreenStore.state.isShowingTabReloadCover) {
                    // Placeholder warning shield while a cached thumbnail is covering the engine view.
                    buildSiteInfoAction(
                        drawableResId = iconsR.drawable.mozac_ic_shield_exclamation_mark_24,
                        contentDescription = toolbarR.string.mozac_browser_toolbar_content_description_site_info,
                        highlighted = highlight,
                        onClick = StartPageActions.SiteInfoClicked,
                        testTag = SITE_INFO_INSECURE_CONNECTION,
                    )
                } else if (selectedTab?.content?.url?.isContentUrl() == true) {
                    ActionButtonRes(
                        drawableResId = iconsR.drawable.mozac_ic_page_portrait_24,
                        contentDescription = toolbarR.string.mozac_browser_toolbar_content_description_site_info,
                        highlighted = highlight,
                        onClick = StartPageActions.SiteInfoClicked,
                        testTag = SITE_INFO_LOCAL_FILE,
                    )
                } else if (
                    selectedTab?.content?.securityInfo == null ||
                        selectedTab.content.securityInfo == SecurityInfo.Unknown
                ) {
                    buildSiteInfoAction(
                        drawableResId = iconsR.drawable.mozac_ic_globe_24,
                        contentDescription = toolbarR.string.mozac_browser_toolbar_content_description_site_info,
                        highlighted = highlight,
                        onClick = object : BrowserToolbarEvent {},
                        testTag = SITE_INFO_UNKNOWN,
                    )
                } else if (!selectedTab.content.securityInfo.isSecure) {
                    buildSiteInfoAction(
                        drawableResId = iconsR.drawable.mozac_ic_shield_slash_24,
                        contentDescription = toolbarR.string.mozac_browser_toolbar_content_description_site_info,
                        highlighted = highlight,
                        onClick = StartPageActions.SiteInfoClicked,
                        testTag = SITE_INFO_INSECURE_CONNECTION,
                    )
                } else if (
                    selectedTab.trackingProtection.enabled &&
                        !selectedTab.trackingProtection.ignoredOnTrackingProtection
                ) {
                    buildSiteInfoAction(
                        drawableResId = iconsR.drawable.mozac_ic_shield_checkmark_24,
                        contentDescription = toolbarR.string.mozac_browser_toolbar_content_description_site_info,
                        highlighted = highlight,
                        onClick = StartPageActions.SiteInfoClicked,
                        testTag = SITE_INFO_SECURE,
                    )
                } else {
                    buildSiteInfoAction(
                        drawableResId = iconsR.drawable.mozac_ic_shield_cross_24,
                        contentDescription = toolbarR.string.mozac_browser_toolbar_content_description_site_info,
                        highlighted = highlight,
                        onClick = StartPageActions.SiteInfoClicked,
                        testTag = SITE_INFO_TRACKING_PROTECTION_OFF,
                    )
                }
            }

            ToolbarAction.Bookmark -> {
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_bookmark_24,
                    contentDescription = R.string.browser_menu_bookmark_this_page_2,
                    onClick = AddBookmarkClicked(source),
                )
            }

            ToolbarAction.EditBookmark -> {
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_bookmark_fill_24,
                    contentDescription = R.string.browser_menu_edit_bookmark,
                    onClick = EditBookmarkClicked(source),
                    state = ActionButton.State.ACTIVE,
                )
            }

            ToolbarAction.Share ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_share_android_24,
                    contentDescription = R.string.browser_menu_share,
                    onClick = ShareClicked(source),
                )

            ToolbarAction.Homepage ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_home_24,
                    contentDescription = R.string.browser_menu_homepage,
                    onClick = HomepageClicked(source),
                )

            ToolbarAction.Summarize ->
                ActionButtonRes(
                    drawableResId = iconsR.drawable.mozac_ic_lightning_24,
                    contentDescription = summariesR.string.mozac_summarize_settings_summarize_pages,
                    state =
                        when (browsingModeManager.mode) {
                            Normal -> DEFAULT
                            Private -> DISABLED
                        },
                    onClick = SummarizeClicked(source),
                )
        }.run {
            when {
                isShortcut && this is ActionButtonRes -> copy(onLongClick = buildShortcutLongPressMenu(source))
                isShortcut && this is ActionButton -> copy(onLongClick = buildShortcutLongPressMenu(source))
                else -> this
            }
        }

    private fun buildSiteInfoAction(
        drawableResId: Int,
        contentDescription: Int,
        highlighted: Boolean = false,
        onClick: BrowserToolbarInteraction,
        testTag: String? = null,
    ): Action {
        val ipProtectionState = ipProtectionStore.state
        return when {
            ipProtectionState.proxyStatus == Authorized.Active ->
                Action.AnimatedPillActionRes(
                    iconResId = drawableResId,
                    overlayResId = iconsR.drawable.mozac_ic_globe_24,
                    textResId = R.string.ip_protection_toolbar_pill_label,
                    contentDescriptionResId = R.string.ip_protection_toolbar_pill_description,
                    animated = ipProtectionState.proxyActivation == ProxyActivation.TurningOn,
                    highlighted = highlighted,
                    onClick = onClick,
                    testTag = testTag,
                    onAnimationFinished = StartPageActions.ProxyActivationAnimationFinished,
                )

            ipProtectionState.proxyActivation == ProxyActivation.TurningOff ->
                Action.AnimatedPillActionRes(
                    iconResId = drawableResId,
                    overlayResId = iconsR.drawable.mozac_ic_globe_24,
                    textResId = R.string.ip_protection_toolbar_pill_label_off,
                    contentDescriptionResId = R.string.ip_protection_toolbar_pill_description_off,
                    animated = true,
                    highlighted = highlighted,
                    onClick = onClick,
                    testTag = testTag,
                    onAnimationFinished = StartPageActions.ProxyActivationAnimationFinished,
                )

            else ->
                ActionButtonRes(
                    drawableResId = drawableResId,
                    contentDescription = contentDescription,
                    highlighted = highlighted,
                    onClick = onClick,
                    testTag = testTag,
                )
        }
    }

    private fun buildShortcutLongPressMenu(source: Source) =
        CombinedEventAndMenu(ShortcutLongClicked(source)) {
            listOf(
                BrowserToolbarMenuButton(
                    icon = null,
                    text = StringResText(R.string.toolbar_shortcut_menu_edit_option),
                    contentDescription = StringResContentDescription(R.string.toolbar_shortcut_menu_edit_option),
                    onClick = EditShortcutClicked(source),
                )
            )
        }

    private fun Source.toMetricSource() =
        when (this) {
            is Source.AddressBar,
            Source.Unknown -> MetricsUtils.BookmarkAction.Source.BROWSER_TOOLBAR
            Source.NavigationBar -> MetricsUtils.BookmarkAction.Source.BROWSER_NAVBAR
        }

    private suspend fun getBookmarkAction(): ToolbarAction {
        val url = browserStore.state.selectedTab?.content?.url ?: return ToolbarAction.Bookmark
        val isBookmarked =
            withContext(ioDispatcher) {
                bookmarksStorage.getBookmarksWithUrl(url).getOrDefault(emptyList()).isNotEmpty()
            }
        return if (isBookmarked) ToolbarAction.EditBookmark else ToolbarAction.Bookmark
    }

    /**
     * Map the shortcut option to a button to show in the toolbar or the navigation bar.
     *
     * @param forToolbar `true` if the button will be used for the toolbar and `false` if it will be used for the
     *   navigation bar.
     */
    @VisibleForTesting
    internal suspend fun ShortcutType.toToolbarAction(forToolbar: Boolean = true) =
        when (this) {
            ShortcutType.NEW_TAB -> ToolbarAction.NewTab
            ShortcutType.SHARE -> ToolbarAction.Share
            ShortcutType.BOOKMARK -> getBookmarkAction()
            ShortcutType.TRANSLATE ->
                when (isTranslationsFeatureAvailable()) {
                    true -> ToolbarAction.Translate
                    else ->
                        when (forToolbar) {
                            // The first available options in settings.
                            true -> ToolbarAction.NewTab
                            else -> getBookmarkAction()
                        }
                }
            ShortcutType.HOMEPAGE -> ToolbarAction.Homepage
            ShortcutType.BACK -> ToolbarAction.Back
            ShortcutType.SUMMARIZE ->
                when {
                    summarizationFeatureSettings.canShowFeature -> ToolbarAction.Summarize
                    // The tab strip already provides a new tab button, so fall back to the default tab strip shortcut.
                    settings.isTabStripEnabled -> ToolbarAction.Share
                    else -> ToolbarAction.NewTab
                }
            ShortcutType.NONE -> null
        }

    private suspend fun isTranslationsFeatureAvailable(): Boolean {
        val isTranslationEngineSupported = browserStore.state.translationEngine.isEngineSupported ?: false
        return isTranslationEngineSupported &&
            FxNimbus.features.translations.value().mainFlowToolbarEnabled &&
            translationsFeatureSettings.isEnabled.first()
    }
}
