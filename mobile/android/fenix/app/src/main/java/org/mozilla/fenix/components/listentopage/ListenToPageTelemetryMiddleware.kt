/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.listentopage

import mozilla.components.feature.listentopage.ListenAction
import mozilla.components.feature.listentopage.ListenState
import mozilla.components.lib.state.Middleware
import mozilla.components.lib.state.Store
import mozilla.components.support.base.facts.Fact
import mozilla.components.support.base.facts.FactProcessor

/**
 * Fork: 白い熊 火狐 records no telemetry. Upstream's middleware recorded every Listen to Page
 * action and media-control fact into Glean; this keeps its place in the store and the fact
 * registry and passes everything through untouched.
 */
internal class ListenToPageTelemetryMiddleware : Middleware<ListenState, ListenAction>, FactProcessor {
    override fun invoke(
        store: Store<ListenState, ListenAction>,
        next: (ListenAction) -> Unit,
        action: ListenAction,
    ) {
        next(action)
    }

    override fun process(fact: Fact) = Unit
}
