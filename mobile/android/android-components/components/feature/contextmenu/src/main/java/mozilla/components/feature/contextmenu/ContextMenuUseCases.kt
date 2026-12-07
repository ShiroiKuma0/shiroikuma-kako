/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.feature.contextmenu

import mozilla.components.browser.state.action.ContentAction
import mozilla.components.browser.state.selector.findTab
import mozilla.components.browser.state.action.CopyInternetResourceAction
import mozilla.components.browser.state.action.ShareResourceAction
import mozilla.components.browser.state.state.content.DownloadState
import mozilla.components.browser.state.state.content.ShareResourceState
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.concept.engine.HitResult

/**
 * Contains use cases related to the context menu feature.
 *
 * @param store the application's [BrowserStore].
 */
class ContextMenuUseCases(store: BrowserStore) {
    class ConsumeHitResultUseCase(private val store: BrowserStore) {
        /** Consumes the [HitResult] from the [BrowserStore] with the given [tabId]. */
        operator fun invoke(tabId: String) {
            store.dispatch(ContentAction.ConsumeHitResultAction(tabId))
        }
    }

    class InjectDownloadUseCase(private val store: BrowserStore) {
        /**
         * Adds a [DownloadState] to the [BrowserStore] with the given [tabId].
         *
         * This is a hacky workaround. After we have migrated everything from browser-session to browser-state we should
         * revisits this and find a better solution.
         */
        operator fun invoke(tabId: String, download: DownloadState) {
            store.dispatch(
                ContentAction.UpdateDownloadAction(
                    tabId,
                    kakoReferrer(tabId, download),
                )
            )
        }

        /**
         * Fork: a picture saved from its own tab would name itself as the referrer, and a server
         * that answers only requests coming from its own site refuses that (403, 白い熊, 2026-12-08).
         * The tab it was opened from is named instead, as the tab's own load did.
         */
        private fun kakoReferrer(tabId: String, download: DownloadState): DownloadState {
            if (download.referrerUrl != download.url) return download
            val opener = store.state.findTab(tabId)?.parentId
                ?.let { store.state.findTab(it) }?.content?.url
            return if (opener.isNullOrEmpty()) download else download.copy(referrerUrl = opener)
        }
    }

    /** Usecase allowing adding a new 'share' [ShareResourceState.InternetResource] to the [BrowserStore] */
    class InjectShareInternetResourceUseCase(private val store: BrowserStore) {
        /** Adds a specific [ShareResourceState.InternetResource] to be shared to the [BrowserStore]. */
        operator fun invoke(tabId: String, internetResource: ShareResourceState.InternetResource) {
            store.dispatch(ShareResourceAction.AddShareAction(tabId, internetResource))
        }
    }

    /** Use case allowing adding a new 'copy' [ShareResourceState.InternetResource] to the [BrowserStore] */
    class InjectCopyInternetResourceUseCase(private val store: BrowserStore) {
        /** Adds a specific [ShareResourceState.InternetResource] to be copied to the [BrowserStore]. */
        operator fun invoke(tabId: String, internetResource: ShareResourceState.InternetResource) {
            store.dispatch(CopyInternetResourceAction.AddCopyAction(tabId, internetResource))
        }
    }

    val consumeHitResult = ConsumeHitResultUseCase(store)
    val injectDownload = InjectDownloadUseCase(store)
    val injectShareFromInternet = InjectShareInternetResourceUseCase(store)
    val injectCopyFromInternet = InjectCopyInternetResourceUseCase(store)
}
