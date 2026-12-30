/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/**
 * Fork: a zoom per site, with reflow, as the desktop has it.
 *
 * The app keeps the values (KakoSiteZoom.kt) and hands all of them over as one preference on
 * the DEFAULT branch, which is never written to prefs.js:
 *
 *   kako.zoom.sites = {"normal": {"<host>": 1.25, …}, "private": {"<host>": 1.1, …}}
 *
 * A private tab takes the value of "private", and that of "normal" where there is none. They
 * are here before a page is, so a page gets its zoom the moment the engine says where it is,
 * without a question to the app. The factor is BrowsingContext.fullZoom, which the engine
 * multiplies with the global font size.
 */

const PREF = "kako.zoom.sites";
// The bounds of the engine on Android: zoom.minPercent and zoom.maxPercent.
const MIN = 0.2;
const MAX = 4;

export const KakoSiteZoom = {
  _sites: null,

  init() {
    if (this._sites) {
      return;
    }
    this._read();
    Services.prefs.addObserver(PREF, () => {
      this._read();
      for (const win of Services.wm.getEnumerator("navigation:geckoview")) {
        const browser = win.browser;
        if (browser?.currentURI) {
          this.apply(browser, browser.currentURI);
        }
      }
    });
  },

  _read() {
    let sites;
    try {
      sites = JSON.parse(Services.prefs.getStringPref(PREF, "{}"));
    } catch (e) {}
    this._sites = { normal: sites?.normal ?? {}, private: sites?.private ?? {} };
  },

  /** The zoom of a page: 1 for everything that is not a web page of a site. */
  zoomFor(uri, isPrivate) {
    if (!uri.schemeIs("http") && !uri.schemeIs("https")) {
      return 1;
    }
    const { normal, private: priv } = this._sites;
    const host = uri.host;
    let zoom;
    if (isPrivate && Object.hasOwn(priv, host)) {
      zoom = priv[host];
    } else if (Object.hasOwn(normal, host)) {
      zoom = normal[host];
    }
    return typeof zoom == "number" && zoom >= MIN && zoom <= MAX ? zoom : 1;
  },

  /** Gives the tab the zoom of the site it is at. Called at every change of its address. */
  apply(browser, uri) {
    const context = browser.browsingContext;
    if (!context || !this._sites) {
      return;
    }
    // The PDF viewer has a zoom of its own, and stands at the address of the file; a picture or
    // a video in a tab is fitted to the screen.
    const zoom =
      browser.contentPrincipal?.spec?.startsWith("resource://pdf.js/") ||
      browser.isSyntheticDocument
        ? 1
        : this.zoomFor(uri, context.usePrivateBrowsing);
    if (context.fullZoom != zoom) {
      context.fullZoom = zoom;
    }
  },
};
