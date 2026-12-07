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
 * Both carry "at" (a time, so that every answer changes the preference and is observed) and
 * "woke": whether the app had asked kojiki to turn the profile on. kojiki turns a profile it
 * woke off again when it is idle, and the port of the last answer is then dead. So the load of
 * a page — a top-level document — in a tab whose profile was not woken lately waits for the
 * app's next such answer; the app asks for one whenever a WireGuard tab begins to load.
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
// kojiki keeps a profile it woke for ten minutes after the last ask; an answer older than this
// is not trusted for a new page.
const WOKE_FRESH_MS = 5 * 60 * 1000;
// How long a page waits for the app's fresh answer; kojiki itself waits up to 5 s for the proxy.
const WOKE_WAIT_MS = 6000;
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
  // key -> Set of { callback, timer, needWoke }
  _waiting: new Map(),
  // key -> when the app last handed an answer to an ask that woke the profile
  _wokeAt: new Map(),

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
    // A new page in a profile that was not woken lately: the port known here may be dead, and
    // the app is asking kojiki at this moment. Wait for that answer, whatever is known now.
    const needWoke = this.isPage(channel) && !this.wokeLately(key);
    let info;
    try {
      info = this.infoFor(key);
    } catch (e) {
      console.error("KakoWgProxy", e);
      info = this.dead();
    }
    if (info && !needWoke) {
      callback.onProxyFilterResult(info);
      return;
    }

    let set = this._waiting.get(key);
    if (!set) {
      set = new Set();
      this._waiting.set(key, set);
    }
    const entry = { callback, timer: null, needWoke };
    entry.timer = Cc["@mozilla.org/timer;1"].createInstance(Ci.nsITimer);
    entry.timer.initWithCallback(
      () => {
        if (set.delete(entry)) {
          // No fresh answer: what is known decides, and with nothing known the channel is
          // refused. Never a direct connection.
          let late;
          try {
            late = this.infoFor(key);
          } catch (e) {
            late = null;
          }
          callback.onProxyFilterResult(late || this.dead());
        }
      },
      info ? WOKE_WAIT_MS : WAIT_MS,
      Ci.nsITimer.TYPE_ONE_SHOT
    );
    set.add(entry);
  },

  /** Whether the channel loads a top-level document. */
  isPage(channel) {
    try {
      return (
        channel.loadInfo.externalContentPolicyType ==
        Ci.nsIContentPolicy.TYPE_DOCUMENT
      );
    } catch (e) {
      return false;
    }
  },

  wokeLately(key) {
    const at = this._wokeAt.get(key);
    return at !== undefined && Date.now() - at < WOKE_FRESH_MS;
  },

  /** Whether the answer now stored for a key is one to an ask that woke the profile. */
  isWokeAnswer(key) {
    try {
      return (
        JSON.parse(Services.prefs.getStringPref(PREF_BRANCH + key, ""))
          ?.woke === true
      );
    } catch (e) {
      return false;
    }
  },

  observe(subject, topic, data) {
    if (topic != "nsPref:changed" || !data.startsWith(PREF_BRANCH)) {
      return;
    }
    const key = data.slice(PREF_BRANCH.length);
    const woke = this.isWokeAnswer(key);
    if (woke) {
      this._wokeAt.set(key, Date.now());
    }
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
    for (const entry of [...set]) {
      // A page that waits for a woken profile is not let go by any other answer.
      if (entry.needWoke && !woke) {
        continue;
      }
      set.delete(entry);
      entry.timer.cancel();
      entry.callback.onProxyFilterResult(info);
    }
  },
};
