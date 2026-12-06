/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/**
 * Fork: WireGuard tabs.
 *
 * A tab whose GeckoView session context id is "kako-wg:<profile>" sends every channel through
 * the local CONNECT proxy 白い熊 考直 (kojiki) offers for that WireGuard profile; every other
 * tab is left alone. The app asks kojiki for the proxy (KakoWgTabs.kt) and hands the answer
 * over as a preference on the DEFAULT branch, which is never written to prefs.js:
 *
 *   kako.wg.proxy.<hex of the profile name> = {"up":true,"host":…,"port":…,"auth":"Basic …"}
 *                                           | {"up":false,"error":…}
 *
 * The rule is fail closed. A channel of a WireGuard tab never gets a direct connection: while
 * the answer is outstanding it waits, and when there is none, or the profile is down, it is
 * pointed at a loopback port nothing listens on.
 */

// GeckoView hands the context id over as "gvctx" + the hex of its bytes. This is "kako-wg:".
const CONTEXT_PREFIX = "gvctx6b616b6f2d77673a";
const PREF_BRANCH = "kako.wg.proxy.";
// How long a channel waits for the app's answer before it is refused.
const WAIT_MS = 8000;
const DEAD_HOST = "127.0.0.1";
const DEAD_PORT = 1;
// After the filters of extensions, so that none of them can route a WireGuard tab elsewhere.
const FILTER_POSITION = 1000000;

const FLAGS =
  Ci.nsIProxyInfo.TRANSPARENT_PROXY_RESOLVES_HOST |
  Ci.nsIProxyInfo.ALWAYS_TUNNEL_VIA_PROXY;

export const KakoWgProxy = {
  QueryInterface: ChromeUtils.generateQI([
    "nsIProtocolProxyChannelFilter",
    "nsIObserver",
  ]),

  _pps: null,
  // key -> Set of { callback, timer }
  _waiting: new Map(),

  init() {
    if (this._pps) {
      return;
    }
    this._pps = Cc["@mozilla.org/network/protocol-proxy-service;1"].getService(
      Ci.nsIProtocolProxyService
    );
    this._pps.registerChannelFilter(this, FILTER_POSITION);
    Services.prefs.addObserver(PREF_BRANCH, this);
  },

  /** The hex profile key of a WireGuard tab's channel, or null for any other channel. */
  keyOf(channel) {
    let contextId;
    try {
      contextId = channel.loadInfo?.originAttributes?.geckoViewSessionContextId;
    } catch (e) {
      return null;
    }
    if (!contextId || !contextId.startsWith(CONTEXT_PREFIX)) {
      return null;
    }
    return contextId.slice(CONTEXT_PREFIX.length);
  },

  dead() {
    return this._pps.newProxyInfo(
      "http",
      DEAD_HOST,
      DEAD_PORT,
      "",
      "",
      FLAGS,
      0,
      null
    );
  },

  /**
   * The proxy-info for a profile key: the live proxy, the dead one when the profile is down,
   * or undefined while the app has not answered yet.
   */
  infoFor(key) {
    if (!/^[0-9a-f]+$/.test(key)) {
      return this.dead();
    }
    let config;
    try {
      config = JSON.parse(Services.prefs.getStringPref(PREF_BRANCH + key, ""));
    } catch (e) {
      return undefined;
    }
    if (!config || typeof config != "object") {
      return undefined;
    }
    const port = Number(config.port);
    if (
      config.up !== true ||
      typeof config.host != "string" ||
      !config.host ||
      !Number.isInteger(port) ||
      port < 1 ||
      port > 65535
    ) {
      return this.dead();
    }
    return this._pps.newProxyInfo(
      "http",
      config.host,
      port,
      typeof config.auth == "string" ? config.auth : "",
      // Connections of one profile are never shared with another profile or with a plain tab.
      "kako-wg-" + key,
      FLAGS,
      0,
      null
    );
  },

  applyFilter(channel, defaultProxyInfo, callback) {
    const key = this.keyOf(channel);
    if (key === null) {
      callback.onProxyFilterResult(defaultProxyInfo);
      return;
    }
    let info;
    try {
      info = this.infoFor(key);
    } catch (e) {
      console.error("KakoWgProxy", e);
      info = this.dead();
    }
    if (info) {
      callback.onProxyFilterResult(info);
      return;
    }

    let set = this._waiting.get(key);
    if (!set) {
      set = new Set();
      this._waiting.set(key, set);
    }
    const entry = { callback, timer: null };
    entry.timer = Cc["@mozilla.org/timer;1"].createInstance(Ci.nsITimer);
    entry.timer.initWithCallback(
      () => {
        if (set.delete(entry)) {
          callback.onProxyFilterResult(this.dead());
        }
      },
      WAIT_MS,
      Ci.nsITimer.TYPE_ONE_SHOT
    );
    set.add(entry);
  },

  observe(subject, topic, data) {
    if (topic != "nsPref:changed" || !data.startsWith(PREF_BRANCH)) {
      return;
    }
    const key = data.slice(PREF_BRANCH.length);
    const set = this._waiting.get(key);
    if (!set || !set.size) {
      return;
    }
    let info;
    try {
      info = this.infoFor(key);
    } catch (e) {
      info = this.dead();
    }
    if (!info) {
      return;
    }
    this._waiting.delete(key);
    for (const entry of set) {
      entry.timer.cancel();
      entry.callback.onProxyFilterResult(info);
    }
  },
};
