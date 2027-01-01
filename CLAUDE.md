# CLAUDE.md — 白い熊 火狐 (`shiroikuma.kako`)

This file is loaded automatically by Claude Code. It captures what is particular
to this fork's code, so a fresh session can pick up exactly where the previous one
left off.

**Sync, commit and release are the global skills “up”, “c” and “p”**, with this
repository's sheet `~/.claude/skills/up/repos/shiroikuma-kako.md` — the build
commands, signing, versioning, delivery and what must survive a sync are there.

## Two products, one tree (hard rule)

This fork ships **both** Firefox for Android and Firefox for Desktop from the
same tree, the same upstream tag and the same build counter:

| Product | mozconfig | objdir | Artifact in `~/tmp/` |
|---|---|---|---|
| **Android** (Fenix) | `tools/kako/mozconfig-android-src` | `objdir-kako-src` | `shiroikuma-kako_<ver>_arm64-v8a.apk` |
| **Desktop** (GNU/Linux amd64) | `tools/kako/mozconfig-desktop` | `objdir-kako-desktop` | `shiroikuma-kako_<ver>_amd64.deb` |

**Adopting a new upstream version means updating and building BOTH.** Never
rebuild only the APK and call the adoption done, and never leave the desktop
product on an older base than the Android one — they are one fork, and a version
number identifies one commit of this tree regardless of which artifact it
produced. Both therefore carry the *same* `<ver>` (`--version` on the deb script
reuses the number the APK already burned).

## Project

- Fork of [mozilla-firefox/firefox](https://github.com/mozilla-firefox/firefox)
  — the Firefox monorepo (canonical Git home since 2025-04-30; the old
  Mercurial at hg.mozilla.org is a read-only mirror).
- **Firefox for Android (Fenix) lives in `mobile/android/fenix`**, alongside
  `mobile/android/android-components` and GeckoView. We track the **release
  channel** (not Beta/Nightly): one upstream cycle every 4 weeks, tags like
  `FIREFOX_151_0_RELEASE`.
- **Firefox for Desktop lives in `browser/`**, branded from
  `browser/branding/kako` with the palette shipped as the built-in add-on
  `browser/extensions/kako-theme`. Same upstream tag as Android.
- `applicationId`: `shiroikuma.kako` (installs side-by-side with stock
  Firefox/Beta/Nightly).
- Display label: **白い熊 火狐**.
- Remotes: `origin` → `ShiroiKuma0/shiroikuma-kako` (GitHub fork),
  `upstream` → `mozilla-firefox/firefox`.
- Branches: `release` is the upstream mirror, set to the adopted release tag;
  **`custom`** carries all fork work, rebased onto that tag, and is the default
  branch on GitHub.

## Why this fork exists (the key requirement)

白い熊 installs extensions from a **custom AMO collection** — a feature stock
Firefox hides behind `Config.channel.isNightlyOrDebug` (Nightly-only). The
fork's defining patch flips those Fenix-side channel gates open on the release
channel (custom add-on collection setting, secret settings, about:config).
Extensions from a collection are AMO-signed, so the release channel's signing
enforcement never bites.

Both products compile the engine from source, so engine patches (C++, Rust, Gecko's
JavaScript modules) are possible and some exist — each is a watch-point at the next
adoption; keep them few and record them here.

**Toolchain floor (160):** NDK r30 at `~/.mozbuild/android-ndk-r30` and cmdline-tools 23.0,
installed with `./mach python python/mozboot/mozboot/android.py --ndk-only --no-interactive`
and `… --artifact-mode --no-interactive`; `mozconfig-android-src` names that NDK path.

**Android builds from source, and application-services with it (2026-09-06).**
`tools/kako/mozconfig-android-src` is the Android build: Gecko compiles from source
(~16 min) so that `--enable-appservices-in-tree` works, which is what lets Glean be
removed from application-services at source and takes the APK to **zero detected
trackers**. `tools/kako/mozconfig` is the old artifact build — faster, but one
tracker, because prebuilt app-services AARs carry Glean.

**The megazord links mozglue again from 160 on, and that is correct** (160.0.1+001,
2026-11-24). The history, because the check has flipped twice:

- 155: a `libmegazord.so` with `libmozglue.so` in its `NEEDED` list freed a bionic
  allocation through mozjemalloc and segfaulted in `arena_dalloc` (`mozjemalloc.cpp`) the
  moment `places.sqlite` was opened. That force-closed 155.0.1+008, +011 and +014.
- 156–157: upstream stopped linking mozglue into the megazord, and the rule here was
  "`NEEDED` must NOT list `libmozglue.so`".
- 160: upstream bug 2035575 removed the root cause — the vendored application-services no
  longer calls `std::fs::canonicalize` on Android, which was the call that handed Rust a
  bionic allocation to free — and linked mozglue back in. `check_binary` now **requires**
  the dependency and rejects imports of bionic functions that allocate outside mozjemalloc.
  So on a 160+ base `readelf -d` listing `libmozglue.so` is the expected result, and the
  build's own guard is what watches the hazard.

`tools/kako/stage-megazord.sh` stays retired. What is still worth checking on the built
APK is that the library is the in-tree one, not a stale published AAR — UniFFI verifies a
checksum symbol per method at binding load, so a mismatched library means logins, autofill,
synced tabs and extension storage all fail on first use:

```bash
APK=~/tmp/shiroikuma-kako_<ver>_arm64-v8a.apk
unzip -p "$APK" lib/arm64-v8a/libmegazord.so > /tmp/mz.so
nm -D --defined-only /tmp/mz.so | grep -c uniffi_logins_checksum_method_loginsbridgedengine_reset_last_sync
                                             # must be 1 on a 156+ base
```

**Verify by launching, never by scanning.** 155.0.1+006 and +008 scanned clean and
force-closed. A pid seconds after `monkey` is not proof either — check that no crash
notification fired, and load a page, which exercises the places storage that crashes.

**But never run the install yourself** (白い熊, 2026-09-10). Builds are delivered by
`adb push` and 白い熊 installs them; ask 白い熊 to install and say when it is done, then
run the checks below against the installed app. Everything read-only stays available
— `adb shell`, `logcat`, `dumpsys`, `screencap`, the app's own automation export.

```bash
# 白い熊 installs; then:
adb shell am force-stop shiroikuma.kako && adb logcat -c
adb shell am start -n shiroikuma.kako/org.mozilla.fenix.HomeActivity
sleep 18
adb logcat -d | grep -c 'mozac.lib.crash.notification'   # must be 0
adb shell pidof shiroikuma.kako                          # must print a pid
```

Native crashes give nothing on this phone (Huawei suppresses tombstones and the
crash buffer). To debug one, set `debuggable = true` on the release build type, then
`adb shell "run-as shiroikuma.kako cat 'files/mozilla/<profile>/minidumps/<id>.dmp'"`
and walk it with `~/.mozbuild/minidump-stackwalk`; resolve offsets against the
unstripped libraries in `objdir-kako-src/dist/bin`. That is how the crash above was
found. Remove the flag before shipping.

## No trackers, ever (hard rule)

The APK contains **zero trackers** as of 155.0.1+019. Adjust and Sentry are deleted
at source; Glean is stripped from Fenix, android-components, the longfox module
**and** the vendored application-services, and the Glean SDK is not in the APK at
all. `lib-crash`'s two crash-upload services are deleted as well — see below.

**155.0.1+017 was NOT tracker-free, whatever the line here used to claim.**
応用管理 showed it as "2 trackers" all along, both from `lib-crash`:
`mozilla.components.lib.crash.service.SendCrashReportService` and
`SendCrashTelemetryService`. The claim survived because the only check ever run was
the Glean grep below, and a Glean grep is not a tracker check — it answers one
signature out of Exodus's 588. Deleted in +019 together with `CrashReporter`'s
`sendCrashReport`/`sendCrashTelemetry` and their manifest entries; crash *handling*,
the local crash database and `CrashNotification` all stay, and `MozillaSocorroService`
stays registered because `CrashReporter`'s `init` requires a non-empty service list —
so the crash prompt's own Report button is the one remaining route to Mozilla, and it
takes an explicit tap (白い熊, 2026-09-09).

An upstream adoption will drag all of it back in. Strip it again, and check the dex
and the manifest rather than trusting the source — **every name below, not just
Glean**:

```bash
APK=~/tmp/shiroikuma-kako_<ver>_arm64-v8a.apk
for c in mozilla/telemetry/glean com/adjust/sdk io/sentry \
         mozilla/components/lib/crash/service/SendCrashReportService \
         mozilla/components/lib/crash/service/SendCrashTelemetryService; do
  printf '%-58s %s\n' "$c" "$(unzip -p "$APK" 'classes*.dex' | grep -c -a -o -F "$c")"
done                                                  # every count must be 0
```

And confirm against the tool that actually judges it: 応用管理 → the app's page →
the trackers pill. A dex grep only finds what it was told to look for; that pill is
the number 白い熊 sees.

The `metrics.yaml` files under `third_party/application-services` are **kept**: the
Rust `build.rs` of each component runs `glean_parser` over them and the build fails
without them. They no longer reach the dex, because the Glean Gradle plugin that
turned them into Kotlin is gone from those modules.

That means, in Fenix, android-components, the longfox module *and* the vendored
application-services: no `libs.mozilla.glean`, no `glean-gradle-plugin`, no
`metrics.yaml`/`pings.yaml`, and no `GleanMetrics` call sites. An upstream
adoption will drag all of it back in; strip it again before shipping, and check
the dex with the five-name loop above rather than trusting the source.

**When stripping telemetry, real code hides inside it.** Deleting statements by
their receiver silently removed `PlacesConnection.runMaintenance`'s vacuum,
optimize and checkpoint calls, Nimbus's `fetchExperiments()`, and — worst — the
whole `TabsTray(...)` composable, because `TabsTray` is both a Glean metrics
category and the tab manager's Compose function. Audit every removal: anything
inside a `measure {}` wrapper, and any name used in call form (`Name(`) rather
than as `Name.metric.record(...)`.

**`nimbus-fml` in `~/.mozbuild` is a stub** that panics with "a place-holder for
the app-services monorepo migration"; builds only passed while Gradle had
`nimbusValidate` cached. Build the real one from the vendored source and install
it over the stub:

```bash
cargo build --release --manifest-path \
  third_party/application-services/components/support/nimbus-fml/Cargo.toml
cp target/release/nimbus-fml ~/.mozbuild/nimbus-fml/nimbus-fml
```

The monorepo also forces `allWarningsAsErrors` on every Kotlin task, which the
UniFFI-generated bindings trip; `ProjectPlugin.kt` exempts the vendored
application-services and uniffi-bindgen trees.

## Target device & environment

- Huawei Mate XT (tri-fold, Android 13, non-rooted). ABI shipped: `arm64-v8a` only.
- Dev machine: Tuxedo OS Prague (TZ Europe/Prague, Japanese locale — Java
  tools print Japanese).
- Mozilla toolchain: `~/.mozbuild` (created by `./mach bootstrap`, GeckoView
  Artifact Mode choice).
- Keystore: `~/.android-keystores/kako-custom.jks`
  - alias: `kako`
  - keystore + key password: read from `~/.android-keystores/kako-custom.pw` (mode 600, one
    line) — `apksigner … --ks-pass file:$HOME/.android-keystores/kako-custom.pw`; for `keytool` /
    `jarsigner`, `-storepass:file ~/.android-keystores/kako-custom.pw`.
  - **Pass `--ks-pass` alone, never `--key-pass` as well.** When both name the same file,
    `apksigner` reads the store password from line 1 and the key password from line 2, and the
    one-line file ends the run with "Failed to read Key … password for signer #1 : end of file
    reached". With `--ks-pass` alone it uses the store password for the key, which is right for
    this PKCS12 keystore.
  - **The signing password is never written into a tracked file** (nor a commit message or a
    reply); it lives in the `.pw` file and in 白い熊's private Org record (2026-11-30).

## Icon

Black/yellow line-traced Nightly fox (#000000 bg, #FFFF00 strokes, width 1.8
on the 77.4×80 viewBox, paths black-filled and stroked in reordered z-order so
ear/muzzle/cheek/tail contours stay visible). Master SVGs:
`tools/kako/icon/icon-final.svg` (+ `-round`). Previews mirrored at
`~/tmp/shiroikuma-kako-icon-preview{,-round}.png`.

## 白い熊 UI — colour roles, the MIXED way (160.0.1+002, 2026-11-24)

The black-yellow skill is applied in full to the Android app; 白い熊's decisions of
2026-11-24 were the MIXED colour way, full-width pills in the main menu too, and the
desktop product as a second step.

- **The role table is generated.** Edit the table in `tools/kako/gen_roles.py` and run it;
  never edit `fenix/kako/KakoRoleTable.kt`, `res/values/kako_roles.xml` or the two
  `kako_role_strings.xml` by hand. A role needs a consumer in the same change — a swatch
  that colours nothing is a defect.
- **The two primaries are written once**, `KAKO_PALETTE_BLACK` / `KAKO_PALETTE_YELLOW` in
  `fenix/kako/KakoTheme.kt`: black `#000000` and **pure yellow `#FFFF00`**, never material
  yellow `#FFEB3B`.
- **Upstream's XML names a role, never a value.** `KakoThemeOverlay` holds no colour; it
  points at `@color/kako_role_…`, and `KakoPalette` lays the stored values over those with
  a `ResourcesLoader` (Android 11+). The role resources live in the default `values/` only —
  a qualified copy beats the loader. Upstream colour names with a `values-night` copy cannot
  be fed; the overlay covers them.
- **Widgets go through one hook each**: compose-base `Button.kt` / `TextButton.kt` /
  `Switch.kt` / `menu/DropdownMenu.kt` draw the primitives of `compose/base/fork/ForkWidgets.kt`
  when `AcornForkOverrides` holds a style; Views pass `KakoViewInflater` (the overlay's
  `viewInflaterClass`). A new upstream file that imports Material's `AlertDialog`, `Switch`
  or a Material button directly bypasses them: after an adoption,
  `git grep -l 'import androidx.compose.material3.\(AlertDialog\|TextButton\|Switch\)$' -- mobile/android/fenix/app/src/main 'mobile/android/android-components/components/*/*/src/main'`
  must list only compose-base itself.
- **A View switch is drawn by the fork's own drawables** (`KakoSwitchDrawables.kt`, 161.0.1+014):
  track and dot colour themselves by state and refuse tint and colour filter. As tinted masks
  the Material switch of the settings screens showed one filled pill with the dot lost in it
  (白い熊, 2026-12-07, seen in private mode); why the tint filled the stroked shape was not found.
- **Never replace a `MaterialButton`'s background.** A `MaterialButtonToggleGroup` (the time
  picker's AM/PM pair) reads the shape off it and throws `IllegalStateException`. The pill is
  made through the button's own stroke, tint and corner radius.
- **Strings.** `res/values/kako_strings.xml` is English, `res/values-ja/kako_strings.xml`
  Japanese; both are written from one table by `.scratch/gen_kako_strings.py` (kept out of
  the tree, the XML is the source if it is lost). Every key not marked untranslatable must
  exist in both.

## Desktop: role table, UI page, Japanese (160.0.1+003, 2026-11-24)

- **Roles are preferences.** `browser/components/kako/KakoTheme.sys.mjs` holds the role table
  (the two primaries written once, there), stores overrides as `kako.ui.color.<role>`, and
  writes one generated USER sheet declaring `--kako-<role>` on `:root`, scoped to
  `chrome://`, `about:`, `resource://` and `moz-extension://` so web pages never see it. The
  fork's stylesheets (`browser/branding/kako/content/kako-*.css`) name roles only.
  `kako.ui.enabled` off unregisters all of it. The built-in theme manifest keeps the fixed
  black/yellow as what the platform draws before any of this runs.
- **The UI page** is `chrome://browser/content/kako/kako-ui.html`, opened from the app menu
  and from the pill at the top of Settings. Order and fold state: `kako.ui.sectionOrder`,
  `kako.ui.sectionsOpen`.
- **The fork's desktop strings live in its own Fluent files**,
  `browser/branding/kako/l10n/{en-US,ja}/kako.ftl`, with identical ids; nothing of the fork
  is left in upstream's `.ftl` files. A document that uses them links `kako.ftl`.
- **The package is multi-locale, English and Japanese.** The locale sources are a shallow
  clone of `mozilla-l10n/firefox-l10n` at `~/.mozbuild/l10n-central` (mach clones it by
  itself only on Nightly). The pipeline is `./mach build`, then
  `./mach package-multi-locale --locales en-US ja`, then `tools/kako/deb/build-deb.sh`.
  **Do not run a plain `./mach package` after it** — that repackages English only.
  `intl.locale.requested` is set to the empty string in the branding prefs, which means
  "follow the system's language".
- Check after a build: `unzip -p <app>/omni.ja res/multilocale.txt` prints `ja,en-US`.

## What an adoption must run again (161.0+002, 2026-11-29)

- **`tools/kako/gen_languages.py`** — the short list of the "App language" picker, written once.
  It measures every language against upstream's strings and refuses to write when its table and
  the measure disagree, so a language that crossed the four-fifths line is noticed. It writes
  `app/kako-languages.txt` (which `app/build.gradle` cuts `SUPPORTED_LOCALE_ARRAY` down to),
  `KakoLanguageTable.kt`, and the flag PNGs of both products (extracted from the system's Noto
  Color Emoji font).
- **`tools/kako/apply_toasts.py`** — points every `Toast.makeText(` at `ForkToast.makeText(`,
  the drop-in through which a toast takes the toast roles; `--check` lists call sites upstream
  has added since.
- **Check the desktop UI page without a display**: a small Marionette test against the built
  browser (`./mach marionette-test --headless <test>.py`, navigating to
  `chrome://browser/content/kako/kako-ui.html`) reads the page's structure — sections, chips,
  swatches, the language dialog. No screenshots. The tests are kept in `tools/kako/tests/`
  (`test_kako_ui.py`, `test_kako_longpress.py`); run them with
  `MOZCONFIG=$PWD/tools/kako/mozconfig-desktop ./mach marionette-test --headless tools/kako/tests/*.py`.

## Desktop additions of 161.0+002

- The UI page exports and imports its own state (`KakoTheme.exportState` / `importState`): the
  master switch, every stored role, section order and fold state, as one JSON file. The app
  language is not in it; it is not the page's own.
- Developer Tools and the PDF viewer's toolbar are fed from roles through
  `kako-devtools.css` and `kako-pdf.css` (白い熊, 2026-11-29); the reader view's page keeps its
  reading colours.
- **A long press on the menu button (☰) opens the UI page** (白い熊, 2026-11-29, 161.0+003):
  `PanelUI._kakoPress` in `browser/components/customizableui/content/panelUI.js`. Upstream opens
  the menu on mousedown; the fork opens it on release, and a press held for 500 ms opens the page
  instead.
- The fork's sheets are scoped with `regexp("about:(?!blank|srcdoc).*")`, never
  `url-prefix("about:")`, which also matched documents of web pages.

## WireGuard tabs (Android, first cut 161.0+005, 2026-12-06)

A tab bound to one WireGuard profile of 白い熊 考直 (kojiki), beside ordinary tabs. kojiki routes
per app, so it offers a CONNECT proxy on 127.0.0.1 per profile and tells the port and the
credentials by broadcast to an app on that profile's list.

- **A WireGuard tab is a tab whose session context id is `kako-wg:<profile>`.**
  `fenix/kako/KakoWgTabs.kt` opens it and asks kojiki; `mobile/shared/modules/geckoview/KakoWgProxy.sys.mjs`
  (started from `GeckoViewStartup`) is a channel filter on the protocol proxy service that sends
  every channel of such a context through the proxy. The two share the prefix: the module holds
  it as the hex GeckoView makes of a context id.
- **Fail closed.** A channel of a WireGuard tab never gets a direct connection: it waits up to
  8 s for the answer, and is pointed at a dead loopback port when there is none or the profile
  is down.
- **The password is never stored.** The answer travels as a preference on the DEFAULT branch
  (`kako.wg.proxy.<hex of the profile>`), which is not written to `prefs.js`, so it reaches
  neither the disk nor a backup. kojiki is therefore asked at every start and every return to
  the app. Only the profile names are kept (`shared_prefs/kako_wg_tabs`).
- **One engine line is patched for it**: `nsHttpChannelAuthProvider.cpp` sends a proxy-info's
  authorization header for type `http` too (upstream: `https` and `masque` only). An adoption
  that loses it shows as a proxy password prompt in a WireGuard tab.
- **Opened by intent only so far**:
  `am start -n shiroikuma.kako/org.mozilla.fenix.IntentReceiverActivity -a android.intent.action.VIEW -d <url> --es shiroikuma.kako.extra.WG_PROFILE <profile>`.
  No menu entry yet. The tab is marked "WG <profile>" in front of its address (toolbar) and of
  its title (tab manager) — `KakoWgTabs.label`.
- **The app's own fetches carry the tab's context (161.0+006).** Fenix fetches icons,
  re-requested downloads, context-menu saves and shared images through `GeckoViewFetchClient`,
  whose channels are the system principal's and have no session context — on +005 kojiki's trace
  showed the host looked up and connected to directly. `Request.contextId` now travels as the
  header `X-Kako-Session-Context`, which `widget/android/WebExecutorSupport.cpp` turns into the
  channel's origin attribute and never sends. `IconRequest`, `DownloadState` and
  `ShareResourceState.InternetResource` each have a `contextId` set from the tab. A new upstream
  caller of the fetch client on behalf of a tab needs the same. Not covered: a download resumed
  after a restart of the app (the context is not stored with it).
- **No early connection for a tab with a session context (161.0+007).**
  `RemoteWebNavigation._speculativeConnect` builds its principal without GeckoView's session
  context, so the connection it opened before every top-level load went out directly — a
  lookup and a flow beside the tunnel, seen in kojiki's trace. The fork returns early there
  when the browser has the attribute `geckoViewSessionContextId`. An adoption that loses it
  shows as an A and a type 65 lookup by Kako's uid at the moment a WireGuard tab loads.
- **Opened by hand from the tab manager (161.0+008).** Two pages more, in this order: Private,
  **Private WG**, Normal, **WG**, (tab groups), Synced (`Page.visiblePages`). Each lists its own
  tabs only — `TabsSnapshotMapper` takes a tab whose `contextId` is a WireGuard one off the
  normal and private lists — and its "+" opens a tab bound to the profile named once in the UI
  settings, section "Tabs" (`KakoWgTabs.profile`, kept in `shared_prefs/kako_wg_tabs`, a name
  only). "Close all" of a page closes what that page lists (`removeAllTabsButWireGuard`). The
  tab manager opens on the selected tab's page. **With "homepage as a new tab" off — the
  release default — the "+" opens an empty tab in the browser**, not the home screen: the home
  screen belongs to no tab there, and a tab made from it would have no context.
- **The marks (161.0+009).** In the tab strip a WireGuard tab wears an outlined "WG" badge in
  front of its title (`TabStripItem.isWireGuard`); in the address bar the mark
  "WG <profile> | " is bold and at full strength (`HighlightedDomainUrl`, which knows the mark
  by its text, `KAKO_WG_MARK`). The captive-portal check is off
  (`network.captive-portal-service.enabled`): it contacted firefox-portal-detection.com at
  every start, outside any tab.
- **The connectivity check is off too (161.0+011).** `network.connectivity-service.enabled`:
  Gecko's second user of that host (`NetworkConnectivityService`), which fetched
  firefox-portal-detection.com/success.txt and looked up example.org and cloudflare-dns.com
  directly — in kojiki's trace twice within a second of a WireGuard tab's load. Both prefs must
  be off for that host to stay silent.
- **The profile is picked from kojiki's list (161.0+010).** `KakoWgTabs.listProfiles` sends
  `com.celzero.bravedns.intent.action.KOJIKI_WG_PROFILES` to the same receiver and reads the
  reply's `profiles` (a JSON array of `id`, `name`, `on`, `proxy`, …; only profiles on whose app
  list Kako stands). No answer within 2.5 s — an older kojiki — falls back on the typed name.
  The id is stored beside the name and the name follows a renaming.
- **Search suggestions of a WireGuard tab go through its tunnel (161.0+010).** The suggestion
  providers get `KakoWgTabs.clientForSelectedTab(...)`, a fetch client that gives a request the
  context of the selected tab when that is a WireGuard tab. A new provider that fetches while
  the user types must be given the same client, not `components.core.client`.
- **A tunnel per tab (161.0.1+003).** Several profiles side by side were always possible in the
  engine — the proxy is looked up per session context. What was added is the choice:
  `KakoWgPicker` shows kojiki's list (the default of the UI settings first). A **long press on
  the "+"** of a WireGuard page picks the profile for that one tab (`KakoWgTabs.setNextProfile`,
  taken once by the controller); a tap opens on the default. For an open tab, a **tap on the
  "WG <profile> | " mark** in the address bar (`KakoWgMarkTap` in `HighlightedDomainUrl`, which
  takes only a tap that lands on the mark) and the row **"WireGuard tunnel"** of the main menu
  (`KakoWgMenuItem`) open the same choice, with "No tunnel" as its last row.
- **Moving a tab replaces it** (`KakoWgTabs.move`; 白い熊, 2026-12-06). A session context cannot
  be changed once the tab exists, and it is also the cookie jar. The new tab is bound to the
  new profile, takes the old one's place and loads the same address; the old one is closed.
  Nothing a page stored travels between tunnels, so a site cannot tie two exits together.
  Leaving every tunnel asks once; entering one, or changing from one to another, does not.
- **The tab's history travels, its principals do not (161.0.1+004).** The new tab is restored
  from the old one's session state — back and forward history, scroll position, form contents —
  after `KakoWgTabs.carriedState` has taken every serialized principal out of it
  (`principalToInherit_base64` above all, also the partitioned one, `policyContainer`, `csp`,
  and any triggering principal that is not the system's). A principal carries the context it
  was made in: an about:blank restored with the old one would fetch outside the new tunnel.
  Never carry a state across contexts unstripped.
- **From kojiki 0.5.8+065 a profile's local proxy has its own list of apps that may use it**
  (白い熊, 2026-12-07; "Allow an app" on the profile's "Local proxy" row). The profile list and
  the proxy answer follow that list; the profile's app list plays no part. Requests, replies and
  the error `not-on-list` are unchanged. Before that build: the browser stood on each profile's
  app list with its switch OFF (Kōjiki chat, 2026-12-06): on the roster, not bound. Bound to a profile, the whole app — ordinary tabs
  included — goes through it. Two profiles with the same key at the same hub cannot be used
  side by side. Several proxies at once is read off kojiki's code, not yet measured.
- **A window a page opens stays in its opener's context** (`GeckoEngineSession.onNewSession`,
  `WindowFeature`); links opened from the context menu already did (upstream).
- **To see what Gecko itself resolves and connects to on the phone**: `adb shell am set-debug-app
  --persistent shiroikuma.kako`, push a `/data/local/tmp/shiroikuma.kako-geckoview-config.yaml`
  with `env: MOZ_LOG` (`timestamp,sync,nsHostResolver:5,nsSocketTransport:4,proxy:4`) and
  `MOZ_LOG_FILE` under `/sdcard/Android/data/shiroikuma.kako/files/`, restart the app; undo with
  `am clear-debug-app`, remove both files, restart. Works on the release build.
- **What an extension does over a WireGuard tab stays in its tunnel (161.0.1+015, asked for by
  the Kako media chat, 2026-12-07).** Upstream gives an extension's popup, a tab it opens
  (`tabs.create`) and a download it asks for no session context, so over a WireGuard tab they
  went out directly. `ForkExtensionHooks` (engine-gecko) asks the app for the selected tab's
  context (`KakoExtensions`, set in `FenixApplication`), and `GeckoEngine.onToggleActionPopup`
  and `GeckoWebExtension`'s tab delegate make their sessions with it and with the tab's privacy.
  A `target="_blank"` link of a popup loads inside the popup (`AddonPopupBaseFragment`), so it
  is covered by the popup's context. Cost: the popup page's own `localStorage`/IndexedDB is
  separate per tunnel. A new upstream place that makes a `GeckoEngineSession` for an extension
  needs the same.
- **Every tab tells an extension its tunnel**: `tabs.Tab.kakoWg`, the profile name or `""`
  (`ext-android.js`, not gated by the "tabs" permission). `cookieStoreId` is left alone — other
  add-ons hand it to the cookies API.
- **The extensions' downloads API is served (161.0.1+015).** Upstream registers no
  `WebExtension.DownloadDelegate`, and GeckoView parks every `downloads.download` call without
  an answer. The fork registers one beside the tab delegate; it hands a GET of an http(s)
  address to the app's download service (`DownloadAction.AddDownloadAction`, with the selected
  tab's context when that is a WireGuard tab) and refuses anything else with an error. Of the
  request's headers only Referer and User-Agent travel; `downloads.onChanged` is never fired.
  From 161.0.1+020 the app says so itself, with a toast when the download begins and one when
  it ends (`KakoExtensions.announce`): the service's notification is silent, and the dialog of
  an ordinary download belongs to the tab that started it.
  From +021 it goes to the directory of the browser's download settings
  (`DownloadFileUtils.currentDownloadLocation`, as `DownloadsFeature` sets it); before, to
  the public Downloads directory whatever was set.
- **kojiki is asked by the profile's id, not its name (161.0.1+016; Kōjiki chat, 2026-12-07).**
  A name is not unique in kojiki: an import brought profiles of the same names a second time,
  the lookup by name took one the browser was not allowed on, and every ask was answered
  `not-on-list`. `KakoWgTabs.learnIds` keeps name → id from every profile list (ids and names
  only, in `shared_prefs/kako_wg_tabs`), `askAll` fetches the list first, and `ask` sends the id
  in `wg` when one is known. **The tab itself is still keyed on the name** — its session
  context, and with it its cookie jar, is `kako-wg:<name>` — so two allowed profiles of one
  name cannot be told apart yet; keying the context on the id would move every open
  WireGuard tab to a new jar and is 白い熊's to decide.
- **Groups, and profiles turned on when a tab asks (161.0.1+017; Kōjiki chat, 2026-12-08, for
  kojiki 0.5.8+086).** 白い熊 keeps most of some ninety profiles off and has them in groups on
  kojiki's WireGuard page. The profile list carries `path` (the group names, outermost first)
  and `place` (the position in the whole tree; a group stands at its smallest). `KakoWgPicker`
  is a drill-down over them: a search field over every profile and group name, a path line of
  pills to step back, at the top level the default and the profiles used last
  (`KakoWgTabs.recent`, names only), and "No tunnel" under the box. It serves the tab manager's
  "+", the tab's mark and menu row, the UI settings' default, and the last pill of the home
  page's profile row — which shows the default, the recent ones and the chosen one only.
- **`wake=1` is sent only for a tab that is about to use the profile**: `open`, `prepare`,
  `move`, and every WireGuard tab that begins to load (`KakoWgTabs.watchLoads`, at most once in
  20 s per profile). Never from `askAll`, `setProfile` or the profile list — or a look at the
  app would turn on every profile ever used. A `failed: …` answer is shown as a toast.
- **A page waits for a woken profile (161.0.1+018).** Every answer handed to the engine carries
  `at` (so that each one changes the preference and is observed) and `woke` (it answered a
  `wake=1` ask). In `KakoWgProxy.sys.mjs` a top-level document of a profile with no such answer
  in the last 5 minutes waits up to 6 s for the next one, whatever port is known — kojiki turns
  a profile it woke off after 10 idle minutes, and that port is then dead. Subresources never
  wait. On +017 the app reloaded the tab after the failed load instead, and an error page
  flashed. A page whose load the app does not see as a tab's (an extension's popup) gets no
  such ask and waits the 6 s out.
- The contract and kojiki's side belong to the Kōjiki chat.

## What the app-data backup covers (and the trap in it)

`KakoExim.Cat` is the whole contract — **seventeen** categories, archive format
**3** (155.0.1+021, 2026-09-09). It was eight and format 1 that morning, twelve
and format 2 by the afternoon, and a restore onto a fresh phone still came up
with default settings, the wrong search engine and no extensions.

**Every one of those failures was a store nobody had looked in.** The rule that
keeps coming back: *a Fenix preference key that names something is not where that
something is stored* (`pref_key_search_engine` exists and is always empty;
`app_settings.json` used to carry `pref_key_open_tabs_count = 6` over a profile
with no tabs in it). Before trusting a category, export one and read the JSON.

Where the settings actually live, all of it now exported:

- **Fenix has TWO preferences files.** `Settings` reads `fenix_preferences`, but
  only `AccessibilityFragment` points `preferenceManager` at it — every other
  settings screen leaves the AndroidX default, so each switch also persists to
  `<package>_preferences`, and a few settings (external download manager,
  automatic download clean-up, what's-new) live *only* there. Measured on 白い熊's
  phone 2026-09-09: `fenix_preferences` 82 keys, `shiroikuma.kako_preferences`
  **112** — and only the first was ever backed up. `Cat.APP_SETTINGS` now sweeps
  **every** file in `shared_prefs/` bar a deny-list, so a file upstream adds next
  cycle travels without anyone noticing it exists.
- **Three kinds of file must never be swept.** `*_kp_pre_m` / `*_kp_post_m` hold
  the key to the logins and autofill databases (plaintext on release), and
  `loginsCrypto` / `autofillCrypto` hold the `canaryPhrase` encrypted under it.
  The entries themselves travel in `Cat.LOGINS`/`Cat.CARDS` and are re-encrypted
  under the new phone's key; a restored canary then fails to decrypt and
  application-services treats the whole store as unreadable. `kako_automation`
  holds this app's automation token — restoring another phone's breaks the
  pairing 応用管理 has, and exporting it puts the token in the archive. And any
  migration stamp (`pref_search_migrated`, `logins_undecryptable_cleaned`) tells
  the new phone that work it has never done is already done.
- **A custom search engine is a file, not a preference** —
  `filesDir/search-engines/<base64 id>.xml`. Restoring
  `mozac_feature_search_metadata` alone writes the *id* of an engine the new
  phone has never heard of, and the middleware silently falls back to Google.
- **`about:config` is Gecko's, in `prefs.js` inside the salted profile
  directory.** Export parses it; import cannot write it (Gecko owns the file, and
  on a phone that has never been opened the profile does not exist yet), so it
  stages the prefs and `FenixApplication` hands them to the engine on the next
  start through `setBrowserPref`, which the dispatcher queues until Gecko is up.
  `prefs.js` is mostly *not* settings: of 52 user-branch prefs on 白い熊's phone,
  four were his (`intl.accept_languages`, `intl.locale.requested`,
  `browser.translations.neverTranslateLanguages`, one ETP flag) and the rest were
  GPU caches, blocklist stamps and per-extension migration flags. The deny-list in
  `KakoGeckoPrefs` is what separates them, and it drops names that state a *time*
  or a *schema* — never a fragment like "cache", which would take
  `browser.cache.disk.enable` with it.
- **Pinned shortcuts, site permissions, the never-save-a-password list and tab
  collections are four Room databases.** Site permissions are read and written
  through `OnDiskSitePermissionsStorage`, never `geckoSitePermissionsStorage` —
  the latter's `all()` waits on the runtime, and a backup runs headlessly in a
  service where Gecko may never start.

**An import must flush every preferences file, not the ones it remembers.**
`edit {}` is `apply()`; 応用管理 force-stops the app the instant the import replies
OK, and `SIGKILL` drains no queued write. `KakoExim.flushPrefs` enumerates
`shared_prefs/` and `commit()`s each. The search-engine choice was lost exactly
this way on every restore before +021.

**An export must wait for the engine before listing extensions.**
`store.state.extensions` is filled a few hundred milliseconds after the process
starts, so a headless export sampled it empty — and an empty list is not a failed
backup, it is a successful backup of no extensions. `KakoAddons.installedJson`
awaits `WebExtensionSupport.awaitInitialization()` now, as `restore` already did.

## The backup carries the extensions' own data

**This app is the only thing that reads this app's data, and that is the design,
not a limitation** (白い熊, 2026-09-09). 応用管理 does not need to reach inside
`/data/data/shiroikuma.kako` and is not supposed to — the app-supplied data door
exists precisely so that kako reads its own internal data and hands it over. Do
not read the "Permission denied" from a shell `du` as a problem to solve; nothing
about a backup gets better by giving the caller more access.

Which means every shortfall in a backup is **ours**, and there is nowhere else to
look. On 2026-09-09 `KakoExim` exported 229.5 kB of a **2.78 GB** profile: the
backup finished in 6.8 s and reported success, because the exporter had never been
told the extension storage existed. (Measured with `dumpsys diskstats`: main phone
2.78 GB of app data, the phone restored onto 0.09 GB. The 116-byte `data0.tar.zst`
in 応用管理's log is `/Android/data/shiroikuma.kako`, which this app leaves empty —
it is not where anything lives.)

Nearly all of the missing bulk is extension storage, which Gecko keeps in the
profile under quota-manager origin directories:

| Path under the profile | What | Category |
|---|---|---|
| `storage/default/moz-extension+++<uuid>^userContextId=4294967295/` | `storage.local` — each add-on's own options | `EXT_SETTINGS` |
| `browser-extension-data/<id>/` | the pre-IndexedDB JSON backend, same thing | `EXT_SETTINGS` |
| `storage/default/moz-extension+++<uuid>/` | everything in `indexedDB` — **the bulk**, one 1.94 GiB yomitan `.sqlite` | `EXT_DATABASES` |

Split into two categories on 白い熊's instruction (2026-09-09) so a routine backup
can leave the gigabytes out; both default on.

**Both live under `default`, and `^userContextId` is the ONLY thing separating
them.** `ExtensionStorageIDB` opens `storage.local` with an ordinary storage
principal — `storage/permanent` is empty on this phone — isolated into the
reserved context `WEBEXT_STORAGE_USER_CONTEXT_ID` = `-1 >>> 0` = 4294967295
(`ExtensionStorageIDB.sys.mjs:25`). Splitting on the persistence directory, as the
first cut did, put every add-on's settings into the gigabytes category, so
unticking the dictionaries would have silently dropped the settings too. `-shm`
files are skipped (scratch, rebuilt from the `-wal`); `-wal` files travel.

**The `moz-extension` UUID map is load-bearing, and it must reach `prefs.js`
BEFORE the engine starts.** Those directory names are per install — Gecko mints a
fresh UUID per extension per profile and records the map in
`extensions.webextensions.uuids`. Restore the directories without it and they
belong to nobody. `Cat.EXT_SETTINGS` carries that pref even though
`KakoGeckoPrefs` refuses it as an `about:config` value, and the
`ExtensionStorageIDB.migrated.*` flags with it.

**Seeding the UUID map before the add-ons exist is what works** (155.0.1+033,
verified on 白い熊's phone 2026-09-10). A restore stages the XPIs, the storage and
the map and installs nothing; at the next start, engine still down and add-ons
still absent, `KakoExtData.applyPending` moves the storage in and seeds `prefs.js`;
Gecko then adopts those UUIDs as `KakoAddons.installPending` installs each add-on.
Proof: after `pm clear` + restore, **all 13 map entries on the target matched the
source phone byte for byte**, built-in add-ons included, and yomitan came up as
`6e7f7466-…` — the origin its restored dictionaries occupy.

*Beware the inverse reading of that evidence.* Identical built-in UUIDs look like
"the profile was never wiped" and mean the opposite: a wiped profile takes the
archive's whole map. On a profile that was NOT wiped the guard skips every id, so
the built-ins would still carry locally minted values. This session got that
backwards and told 白い熊 his test had not tested anything.

**An add-on's UUID cannot be changed out from under Gecko once it is installed —
this is not a timing problem** (白い熊, 2026-09-10). Both earlier attempts failed,
in opposite ways:

- 155.0.1+029 applied the map through `setBrowserPref` *after* the add-ons were
  installed. Queued write, so Gecko had already registered them under UUIDs of its
  own and rewrote the map from memory at shutdown. The dictionaries stayed under
  the archive's UUID, referred to by nothing.
- 155.0.1+030 won that race by writing `prefs.js` before the engine existed — and
  that was **worse**. The five add-ons whose UUID was forced to the archive's value
  stayed installed and enabled but served none of their own resources: `loadIcon`
  returned null for every one and the toolbar drew placeholder puzzle pieces. The
  two add-ons that kept Gecko's own UUID were untouched, which is what identified
  the cause. Icons had been fine on that phone under +029.

Which is why the guard in `seedPendingUuids` is absolute: an id with an XPI
already in `<profile>/extensions/` is never seeded, at any moment. On a phone that
already has the add-ons their UUIDs stand and the storage does not travel — the
honest outcome, and the only one that cannot break a working browser.

**Answer a `WebExtensionPromptRequest` exactly once, by identity.** The store
re-emits while a prompt is pending because the consume is an async dispatch, so a
plain `collect` confirms the same request twice, and a GeckoResult completed twice
throws `IllegalStateException: result is already complete` on the main thread — the
browser dies. Invisible while installs ran in the headless import service; moving
them to startup, into a process with tabs loading, crashed on the first add-on.

**Do NOT apply it through `setBrowserPref`.** That write is queued, so it lands
after Gecko has started the add-ons under UUIDs of its own, and Gecko then
rewrites the map from memory at shutdown — erasing ours, permanently, because the
staged copy was consumed on that one attempt. Measured on the restored phone
(2026-09-09): yomitan's 1.94 GiB of dictionaries sat under
`moz-extension+++6e7f7466-…` while yomitan ran as `moz-extension+++d2acdd46-…`,
both origin directories side by side, the data owned by a UUID nothing referred
to. Restarting could not heal it. It is now **merged** into whatever map Gecko
holds (built-in add-ons keep their device-local UUIDs) and written straight into
`prefs.js` from `KakoExtData.applyPending`, which runs before `setupEarlyMain()`
— the one moment editing that file is correct, and earlier than any queued write
can land. Retried on every start until it sticks, because the add-ons are
installed during the import but Gecko flushes `prefs.js` on its own schedule and
the caller's force-stop is a SIGKILL.

**Not by renaming the origin directories to Gecko's new UUIDs** — which looks
tidier and is not: each carries a `.metadata-v2` naming the origin it belongs to,
and a directory whose name and metadata disagree is worse than one Gecko simply
cannot find.

**Nothing may be written into a profile Gecko is using** — these are live SQLite
databases. An import unpacks to `filesDir/kako_pending_extdata/` and
`KakoExtData.applyPending` moves the tree into the profile from
`FenixApplication.onCreate` **before `setupEarlyMain()`**, which is the line that
creates the engine. The move is a rename inside `filesDir`, so it needs no second
copy of 2.7 GB. No profile yet (installed, never opened) → the staging is left for
the next start.

**The import streams; it must never hold the archive.** `KakoExim.import` takes an
`InputStream` and makes ONE pass: small entries into a map, bulk entries straight
to staging. The old `ByteArray` + spool-file path, and its 512 MB
`MAX_IMPORT_BYTES` cap, are gone — both were an instant OOM at this size. There is
therefore no pre-pass to ask what the archive contains (a pipe cannot be rewound),
so the reply counts what was *restored* rather than what the archive claimed.
`IMPORT_TIMEOUT_MS` is 45 min: 2.7 GB is minutes of pure I/O, and a restore that
works but is declared timed out is the worst of both.

**Never call `ZipOutputStream.setLevel` mid-archive.** The first cut stored the
bulk entries uncompressed, on the theory that IndexedDB compresses its own
records. Both halves were wrong. The data deflates **6:1** (1.94 GiB of yomitan
dictionaries → a 337 MB archive), and `ZipOutputStream` shares one `Deflater`
across the whole archive, so changing its level between entries makes the next
`deflate()` call `deflateParams` and flush into the bitstream. Sizes and CRCs stay
correct, so the central directory looks perfect and `ZipFile` is happy; only a
reader that inflates sees it — `ZipException: invalid block type`. That is
`KakoExim.import`'s own reader, so the archive could not have been restored.

**Verify an archive with BOTH readers, and make them agree.** Three checks, three
disjoint blind spots (learned the hard way alongside the 辞書 chat, 2026-09-09,
whose mirror-image bug was in the per-entry data descriptors):

| check | sees | blind to |
|---|---|---|
| `cen_off + cen_size == EOCD` | central directory placement | descriptors, deflate streams |
| `ZipFile` | central directory, EOCD/ZIP64 arithmetic | descriptors, deflate streams |
| `ZipInputStream`, every entry read to EOF | local headers, descriptors, **that bytes inflate** | central directory |

The gate: run both readers on-device and require the same entry count and byte
total. There is no harness for this in the tree; the throwaway is a 40-line
`AndroidZipTest.java` → `d8` → `adb shell CLASSPATH=classes.dex app_process /`.
A desktop reader cannot stand in for either — OpenJDK 21, `unzip`, Python
`zipfile` and 7z all accept archives Android's native `ZipFile.open` rejects.

**The add-ons themselves travel, not just their names.** The archive used to
record only *which* extensions were installed and re-download each from AMO at
restore time, so a restore needed the network, needed AMO to answer, needed every
add-on to still be listed, and could only ever return whatever version AMO offers
today. When any of that failed the add-ons simply did not come back — 白い熊,
2026-09-09, "Plugins not restored", after a restore whose Extensions category ran
for 16 seconds. `Cat.EXTENSIONS` now carries each XPI from
`<profile>/extensions/` and installs from the staged file, with AMO as the
fallback for older archives. The XPIs stage to `kako_pending_addons/`, NOT into
the profile: an XPI dropped into `<profile>/extensions/` is invisible to Gecko,
which knows only what its own extension database says.

**`dumpsys diskstats` "App Data Sizes" is CACHED — do not diagnose with it.** It
reported 0.11 GB for a profile that had just taken a 2 GB restore, which sent a
whole round of diagnosis in the wrong direction (2026-09-09). Use free space
instead: `stat -f -c %f /data` before and after, times the 4096-byte block. That
restore showed **2.92 GB consumed** and settled the question in one command.

**Progress during the unpacking pass reports position 1, not the entry's
category.** The import streams once and applies afterwards, so reporting whatever
entry is going past announced "19 of 19" nine seconds in and then began again at
3. 応用管理 noticed and said so in its log: *"the app started its count again —
pass 1 over the same data"*. The label says what is happening; the number stays
where the work has not started.

**Every bulk entry is named for the category that owns it** — `extension_databases/…`,
not `extdb/…`. A consumer totting up a category's size by entry name otherwise
finds only the `<id>.json` side-car, and 応用管理 duly reported "Extension
databases — **40 bytes**" over 1.89 GiB of dictionaries that were all present in
the archive (白い熊, 2026-09-09). Every byte was there and the report was still
wrong; an archive should not need outside knowledge to say what is in it. The
prefixes are derived from `Cat.id` so they cannot drift, and the import still
accepts the old `extdb/` and `extstore/` names so that archives written by
155.0.1+023 and +024 restore in full.

**A category that takes minutes must keep talking.** 応用管理 abandons an app silent
for ten minutes, and the per-category progress the rest of the export leans on
cannot help inside one category — `EXT_DATA_PROGRESS_BYTES` (32 MB) is how often
export and import repeat their position.

**Why the Android ZIP64 bug that broke shiroikuma-jisho cannot reach us**
(jisho chat, 2026-09-09): Android's `ZipFile.open` is native and follows the ZIP64
locator only when the ordinary EOCD holds `0xFFFFFFFF` sentinels, so a writer that
emits the trailer without the sentinels produces an archive desktop readers accept
and the phone rejects. Two reasons we are clear: `KakoExim.kt` is the *only*
archive writer in this tree (no native writer, no desktop-side exporter) and
`java.util.zip.ZipOutputStream` derives `hasZip64` from the same values it clamps;
and we read with `ZipInputStream`, which walks local file headers and never reads
the central directory at all. Worth re-checking after any change to either:
`cen_off + cen_size` must equal the EOCD offset.

Four things still do not survive a round trip:

- **Visit timestamps.** `HistoryStorage` has no timestamped write, so restored
  history is dated to the restore. URLs and titles travel; frecency rebuilds.
- **Per-tab engine state.** Scroll position, form contents and per-tab session
  history are Gecko's opaque blob; restored tabs come back unloaded.
- **Tracking-protection and cookie-banner exceptions.** `add()` on
  `TrackingProtectionExceptionStorage` takes an `EngineSession`, not a URL —
  there is no way to restore one without loading the site.
- **An extension's own configuration** (`storage.local` — uBlock's filter lists,
  say). GeckoView exposes no export for it; the add-ons come back, their settings
  do not.

**The archive contains the Firefox Account session** (白い熊's explicit decision,
2026-09-09, after being told what it means): the refresh token is in
`account.json`, in a plain ZIP unless 応用管理's encryption is on. Anything that can
read a backup can sign in as him. Never write one to shared storage as scratch.

## The Android version code is a plain number

`FORK_VERSION_CODE` in `gradle.properties`, raised by one with every build by
`tools/kako/bump-build.sh` and read by `mobile/android/fenix/app/build.gradle`; never
computed. Upstream's code counts the hours of the build id, which a gradle-only build does
not renew: 161.0+011 and 161.0.1+001 both carried `2016200514`, and anything that compares
codes saw no update. From 161.0.1+002 to +025 the code was computed from the version
(`2020000000 + …`); the plain number continues from there.

## The home page (Android, 161.0.1+005, 2026-12-07)

- **The shortcuts are one row that scrolls sideways** (`ShortcutsRow` in
  `home/topsites/ui/Shortcuts.kt`); `TopSites` sets its collapsed count to "all", so upstream's
  expand control never shows. Upstream's grid stays for the shortcuts library.
- **A history section sits under them, above "Jump back in"** (`fenix/kako/KakoHomeHistory.kt`):
  the latest visits, newest first, each address once, about one screen height of rows, read
  again at every resume. "Open all" adds each as an ordinary tab that is not loaded until it is
  looked at. A row opens through the bookmarks interactor, so it behaves as a home bookmark does.

- **The kind of tab is chosen at the top of the home page (161.0.1+006)**: `KakoHomeTargetBar`
  in `fenix/kako/KakoHomeTarget.kt` — Private, Private WG, Normal, WG, in the tab manager's
  order, Normal at every start; under a WG kind, one pill per profile of kojiki's list, the
  default chosen. Shortcuts, bookmarks, history rows and "Open all" open in that kind
  (`KakoHomeTarget.open` / `openAll`); with Normal chosen upstream's own handlers do it.
- **Bookmarks are one row under the shortcuts** (`KakoHomeBookmarks`), and the row is one
  bookmark directory (161.0.1+007): "Home page" under the mobile bookmarks, found by the id in
  `shared_prefs/kako_home`, else by its name, and created at the first addition. The last tile
  moves a bookmark into it; a long press moves one left or right, takes it off the row (back
  to the mobile bookmarks) or deletes it. Upstream's row of bookmark cards is no longer shown.
  History rows are title over address, as on the history screen.
- **Both fork sections have a switch in the home page settings (161.0.1+008)**:
  `showKakoHomeBookmarks` and `showKakoHomeHistory`, on by default, titled with upstream's
  "Bookmarks" and "History". Upstream's own bookmarks switch is hidden there, as its row is.
- **The page stays in view while its address bar is edited (161.0.1+009)**: the home fragment's
  `AwesomeBarComposable` is made with `kakoPageStaysInView`, draws nothing and fetches no
  suggestion; it hands the typed text to `KakoHomeSearch.query`, by which the history section
  (the latest 5000 visits, still newest first) and the bookmarks row filter themselves. A touch
  on the page hides the keyboard and no longer ends the search — ending it would take the filter
  away under the finger. The address bar of an open tab keeps upstream's suggestions.
- **While the address bar is edited the page also shows the latest searches (161.0.1+011)**
  (`KakoHomeSearches`, read from the history metadata as upstream's provider does; a row runs the
  search with the default engine in the chosen kind of tab), and the shortcuts row filters by the
  typed text as the bookmarks row does.
- **An address typed on the home page opens in the chosen kind of tab too (161.0.1+012).** The
  choice is held in `KakoHomeTargets.current`, and `BrowserToolbarSearchMiddleware.openSearchOrUrl`
  hands the text to it while the home page is the destination. On +006 … +011 only the page's own
  rows obeyed the pills: with "Private WG" chosen, a typed address opened an ordinary tab outside
  every tunnel (白い熊, 2026-12-07). Any new way of opening a page from the home page must ask the
  target first — through `KakoHomeTargets.openFromHome`, which typing, the QR scanner and "load
  from clipboard" all call (161.0.1+013).
- **The private-mode discs (161.0.1+013)**: the badge on the tabs icon and the icon of the private
  home page are a ring in the role `private_icon`, filled with `background`, the mask in the
  ring's colour — set through upstream's five colour names in Fenix's `colors.xml`; the 72 dp
  drawing got a stroke. Before, ring, fill and mask shared one colour and showed as a plain dot.
  The mark of an extension allowed in private browsing, beside its name in the list of
  extensions (`ic_add_on_private_browsing_label`), is drawn the same way from 161.0.1+019; it
  had been missed, and upstream's filled disc with a white mask showed as a yellow dot.
- **The "+" of each of the four pages of tabs in the tab manager opens the home page with
  that page's kind chosen (161.0.1+024; 白い熊, 2026-12-08)** — `openHomeFor` in
  `TabManagerController`, `KakoHomeTargets.show`. Before, the "+" of a WireGuard page opened an
  empty tab in the browser, and the "+" of the private page upstream's private home page,
  which has no such choice. The home page is the ordinary one, in the normal browsing mode;
  a private tab opened from it switches the mode. The choice made by `show` holds for 3 s,
  because a change of the browsing mode builds the screen again and each building would
  otherwise put the choice back to an ordinary tab. With "homepage as a new tab" on, the
  earlier ways stay.
- **The ordinary home page begins with the pills (162.0+006; 白い熊, 2026-12-12).**
  `HomepageHeader` draws nothing there: no wordmark and no private-browsing button (the private
  home page keeps its button, its way back). The gaps between the sections are 8 dp. While a
  typed text filters the page, a row of shortcuts or bookmarks with no match is not there at
  all — header and "show all" included — the two "add" tiles are hidden, and so is the
  trackers card. A new section of the page must leave itself out the same way when it has no
  match.

## The filter look (Android, 162.0+008, 2026-12-19)

The black-yellow skill's "Filters — one look for every list that is narrowed", on Downloads,
Bookmarks and Saved passwords (白い熊, 2026-12-19, after a picture of each).

- **One component, `fenix/kako/KakoFilters.kt`**: `KakoFilterHead` (search field with the
  count, share bar, filter row) goes under a screen's top bar; `KakoFilterFoldUnder` is the
  first item of the screen's list, so it scrolls away with it. It filters nothing: a screen
  hands over its groups (`KakoFilterGroup`, one chosen chip each) and is told what was chosen.
  Each screen's groups are in a file of its own beside the screen (`KakoDownloadFilters.kt`,
  `KakoBookmarksFilters.kt`, `KakoLoginsFilters.kt`).
- **A part without a meaning is not handed over**: no 族 (no screen lists apps); a share bar
  on Downloads only (the type of file is the one exclusive state); Bookmarks and passwords
  show the found count alone and have the one group "Sort by".
- **Upstream's own controls are taken out, not restyled**: the round search buttons, the
  search bars that replaced a top bar, the sort buttons, the row of filled chips on
  Downloads. Their sort menus stay in the code, never opened, so that an adoption conflicts
  as little as possible. A new upstream control that searches, filters or sorts one of these
  lists must go the same way.
- **Bookmarks search** begins when the field gets its first character (`SearchClicked`, then
  `SearchQueryChanged`) and ends when it is emptied (`SearchDismissed`).
- **Downloads "Sort by" is the fork's** (`KakoDownloadSort`, `DownloadUIState.kakoSort`,
  `FileItem.createdTime` / `sizeBytes`): newest keeps upstream's time headings, the other
  orders have none.
- **What the look remembers** — fold state, size, order, pins, the downloads' order — is in
  the theme's preferences file under `kako_filters_<screen>_…` (`KakoFilterStore`), so it
  travels in the export. The roles and widths are the section "Filters" of `gen_roles.py`
  and `KakoDimen`.
- **A chip's click comes before its drag listener in the modifier chain** (`touch` in
  `ChipBody`): the other way round a held press that is let go also counts as a tap. The
  glow is drawn before the clip of the touch area, or the clip cuts it off.
- Not done: reordering the group lines (no screen has two movable groups), and reordering
  chips while the panel is in its large size. The directory picker of the bookmarks
  (`SelectFolderScreen`) keeps upstream's sort menu.

## The filter look (desktop, 162.0+009, 2026-12-20)

The same rule on Passwords (`about:logins`), the history sidebar, History in Firefox View and
`about:config` (白い熊, 2026-12-20, after one picture; not the Library window).

- **One element, `<kako-filters>`** (`browser/components/kako/content/kako-filters.mjs` and
  `.css`, at `chrome://browser/content/kako/`). It filters nothing: a screen hands over
  `found`, `total`, its groups and the group the share bar is drawn from, and listens to
  `kako-filter-query` and `kako-filter-choose`. A button of the screen's own goes into its
  slot `beside`.
- **Upstream's controls stay in the document, not shown, and the element drives them**: the
  passwords' `<login-filter>` and sort menu (`login-list.css` hides them), Firefox View's
  radio buttons, the sort rows of the sidebar's "…" menu (hidden in `connectedCallback`).
  In `about:config` the element's field becomes `gSearchInput`; "State" and "Type" are
  `gKakoState` / `gKakoType`, read by `PrefRow.matchesModifiedFilter`.
- **`about:config` is toolkit's page, the element is the browser's.** The page therefore asks
  `customElements.get("kako-filters")` and keeps upstream's field and checkbox where the
  element is not defined. Android is not touched by any of this: its `about:config` is a page
  of its own (`mobile/android`), and toolkit's is not in the APK (checked in 162.0+009).
- **The fork's own USER sheet wins over the element's sheet** (`!important` in a user sheet
  beats the author's). So a chip is a `<button>` coloured through `--kako-pill-frame`,
  `--kako-pill-ink`, `--kako-pill-width` and `--kako-pill-weight`; the share bar's segments
  and the clearing ✕ are `<span role="button">`, because a button is always drawn as a pill;
  and the field's `<input>` has no `type` attribute, because every input that names one gets
  a frame.
- **What it remembers** is a preference `kako.filters.<screen>.<open|wide|pins|order.<group>>`;
  in `about:logins`, which may not read preferences, the page's own storage. Not in the UI
  page's export, and there is no "Reset filter order" on the desktop yet.
- **A content page sees the element through Xray wrappers**: a test of `about:logins` reads
  its shadow root, never its JavaScript properties.
- The test is `tools/kako/tests/test_kako_filters.py` (four screens, with sample entries in
  the test's own profile); `KAKO_SHOTS=<directory>` makes it save a screenshot of each.
- Not done: the panel does not scroll away with the list; dragging was not tested (the test
  clicks); `about:config` does not recount when a preference changes under an unchanged filter.

## The tab strip has two lines (Android, 162.0+001, 2026-12-09)

- **Ordinary tabs are the first line, private tabs a second line under it**, shown while there
  are private tabs (白い熊, 2026-12-09). Upstream showed the kind of the selected tab only.
  `TabStripState.tabs` holds the ordinary tabs whatever the browsing mode, `privateTabs` the
  private ones; `TabStripLine` in `TabStrip.kt` draws one line, the private one behind a mask.
- **The strip's height is asked of `tabStripHeightPx(context)`**, never of
  `R.dimen.tab_strip_height`: it adds the second line while private tabs exist.
  `BaseBrowserFragment` runs `reinitializeEngineView()` when that line comes or goes — only
  while the fragment is attached: closing the last private tab leaves the screen too, and
  162.0+001 crashed on `requireContext` there. A new
  upstream place that makes room for the strip must ask the function too.
- **The "+" of a line opens the home page with that line's kind chosen**
  (`KakoHomeTargets.showFor`), as the "+" of a page of the tab manager does.
- **The last tab of a line is "the last tab" only when it is the selected one** (or none is
  shown as selected, on the home page); otherwise the other line's tab stays in view and it is
  an ordinary close.
- **Closing the last private tab returns the browser to normal browsing** — an observer of the
  browser store in `HomeActivity.onCreate` — so the home page shown next is the ordinary one,
  not upstream's private home page. Only the closing counts: private browsing entered with no
  private tab open (upstream's mask button on the home page) stays.
- `TabStripStateTest` still states upstream's one line; it is not run by the build and was not
  rewritten.

## The held press (Android, 161.0.1+023, 2026-12-08)

A page can cancel the long press of a finger (`contextmenu`), and the browser's menu with
"Open image in new tab" then never opens; the desktop has Shift + right click for that. On
Android **a finger kept down 0.7 s beyond the long press, without moving, opens the browser's
context menu all the same** (白い熊, 2026-12-08).

- Three places, because none of them knows enough alone. Content
  (`ContentDelegateChild.sys.mjs`) knows what is under the finger, but once a page cancels the
  long press it is sent a `touchcancel` and sees nothing after it — so it sends the menu's
  data at once, marked `kakoHeld`. `GeckoSession.java` hands such a menu to
  `KakoHeldPress.gate` instead of showing it. `NestedGeckoView` sets the gate: it sees every
  `MotionEvent` and shows the menu only if the finger is still down, unmoved, 700 ms later.
- `#sendContextMenu` in the actor is upstream's body of the `contextmenu` case, taken out so
  that both ways share it. An adoption that rewrites that case brings a conflict there; keep
  upstream's new body inside `#sendContextMenu`.
- The menu opens only where upstream's does: on a link, an image, a video or an audio element.
  A picture under a transparent overlay, or drawn as a background, is not found — that would
  be a look through the overlays, not built.
- **Not two fingers.** 161.0.1+022 used a two-finger press; EMUI takes that gesture itself
  (HiTouch, its screen recognition) and three fingers are its screenshot. Check the phone's
  system gestures before giving the browser one.

## A picture in its own tab (Android, 161.0.1+025, 2026-12-08)

Measured with the engine's network log on 白い熊's phone, on a site whose server answers a
picture only when the referrer is the site itself:

- **"Open image in new tab" adds the tab without loading it**; it loads when first shown.
  Loaded in the background the picture came through the tunnel (304, from the cache) and the
  page still showed a dot on black until a reload — a display fault, not a network one.
  The cause in the engine was not found; the tab having no size while it loads is the guess.
- **The first load of a tab added without loading names its opening tab as the referrer**
  (`LinkingMiddleware.link`, upstream only when `includeParent` is set).
- **"Save image" from a picture's own tab names the opening tab as the referrer**
  (`ContextMenuUseCases.InjectDownloadUseCase`); upstream names the tab's own address, which
  that server answered with 403. With the opening tab closed, upstream's value stays.
- **One log file per process**: `MOZ_LOG_FILE` ends in `-%PID`. With one name every new
  content process truncates the file the others write.

## The words on the screen (Android, trial, 162.0.2+003, 2026-12-27)

`KakoAutomationProvider.call("screen_state")`, for 自由作業盤: the visible words of the selected
tab as `[text, left, top, right, bottom, block]` in screen pixels, with address and title. A
private tab answers `private` alone. The way there: `GeckoEngineSession.getScreenState` →
`SessionPageExtractor.getScreenState` → `GeckoViewPageExtractor` → the actor `KakoScreenState`
(`mobile/shared/actors/KakoScreenState{Parent,Child}.sys.mjs`).

- **An actor of ours needs both sides and `safeForUntrustedWebProcess: true`** in
  `geckoview.js`. A module's `getActor` gives the parent side (+001 had none), and without the
  flag every web page refuses the actor (+002).
- **Gecko's error text is in `EventDispatcher.QueryException.data`**, not in the message.
- **Run the actor before a build**: `tools/kako/tests/test_kako_screen_state.py` loads the two
  files and their registration from the source tree into the desktop browser. The Kotlin and
  Java side and the place of the window on the phone are not covered by it.
- Only the top document is read, not iframes.
- **What is shown is cut out twice (162.0.2+004).** The actor takes the visual viewport, never
  `innerWidth`/`innerHeight`: a page laid out wider than the screen has a larger layout viewport,
  which begins above and left of what is shown. The app (`KakoScreenView`) then takes off the
  bars, measured from the children of `browserLayout` as they stand at that moment, and returns
  the rest as `view`. A word counts when its centre is inside.
- **The page is that of the activity on the screen**: a custom tab is not `selectedTab`. With no
  page on the screen (home page, settings) the answer is `ERROR:no page on the screen`.
- **Never `toScreenRect` (162.0.2+005).** Its pixels are physical, but it adds the place of the
  surface on the screen as GeckoView last reported it, which happens at a touch or a layout.
  After the finger is lifted Fenix slides the bars on by itself, to the nearer of shown and
  hidden, and the surface with them: on +004 every word was 119 px too low until the next touch.
  The actor therefore gives places on the surface (`toTopLevelWidgetRect`), and
  `KakoScreenView` adds where the surface really is.
- The numbers behind the places (`debug` in both answers) were for the trial and are gone since
  162.0.2+010.

## The marked sentence stays in view (engine, both products, 162.0.2+006, 2026-12-27)

Upstream scrolls to the text of a text directive (`#:~:text=`) while the page loads and never
again; scroll anchoring then holds the first content at the top of the screen, not the sentence,
so a slot filled between the two pushes the sentence out of view.

- **`PresShell::KeepTextDirectiveInView`** centres the text again after every completed reflow,
  right after the adjustments of scroll anchoring, before anything is painted. It does not use
  scroll anchoring itself, which a page (`overflow-anchor: none`) or its own heuristic can
  switch off. The scroll has the origin `Relative`: that never overrides a finger already moving
  the page in the compositor.
- **What ends it**: a touch, click, wheel or key (`PresShell::HandleEvent`), a scroll from the
  compositor, or `layout.text_directive.hold_ms` (15000) after the load; 0 gives upstream's
  behaviour back. A scroll by the page itself ends it too, but before the end of the load only
  suspends it. `ScrollContainerFrame::ScrollToImpl` reports the scrolls.
- **`PresShell::ScrollToAnchor` no longer scrolls once the hold is over**: upstream pulled the
  page back at the end of the load even when the user had scrolled.
- The place is computed from the layout scroll position, never from `GetVisualViewportOffset`:
  a relative scroll does not renew that one until the compositor answers.
- Test: `tools/kako/tests/test_kako_text_directive.py`, once as on the desktop and once with
  Android's viewport handling. After an adoption also run the web-platform tests
  `scroll-to-text-fragment` and `css/css-scroll-anchoring`.

## The whole page as a picture, and its words (Android, trial, 162.0.2+007 and +008, 2026-12-28)

`KakoAutomationProvider.call("page_picture")`, for 自由作業盤: the page on the screen as one JPEG in
the caller's descriptor. In: `fd`, `from` (first row, for a page longer than one file),
`load_lazy`, `words_fd` (optional). Out: `words`, `view`, `width`, `height`, `next` (first row still missing, 0 at the end), `url`,
`title`, `private`, `lazy_missing`, `changed`. The call blocks, up to 65 s.

- **`KakoPagePicture.sys.mjs`** asks `drawSnapshot` for strips of 1024 rows with
  `resetScrollPosition`: the page is not scrolled and gets no event, and a fixed bar is drawn
  once, at the top.
- **One engine change**: upstream's reset leaves `position:sticky` where it stuck, over the text
  at the reading place; `nsLayoutUtils::PaintFrame` now moves those too, and back
  (`ScrollContainerFrame::PlaceScrolledFrameTemporarily`).
- **The words are measured in the same state**: `enterPageTop` / `leavePageTop` of
  `nsIDOMWindowUtils` put the page at its top for one task, in a `finally` clause. Measured where
  the page stands, a fixed or sticky bar and what it covers would not match the picture.
- **What is seen is the engine's visibility hit test** (`nodesFromRect` with `aOnlyVisible`), which
  names the text node itself: it knows clipping, opacity and see-through links over a card. It does
  not take a frame or a video for opaque; the actor does. Not every word is tested, only the ends of
  a line and one about every 150 px. Over 8 s there are no words, never a part of them.
- Not read: words in frames, in shadow trees, and text that comes from the style sheet.
- **The strips are joined as JPEG data, not encoded again**: Gecko's encoder writes baseline JPEG
  with fixed Huffman tables and no subsampling from quality 90, so restart markers suffice.
  `splitJpeg` throws if an adoption changes that. A JPEG ends at 65500 rows, hence `from`.
- **Strips begin at a CSS row that falls on a whole device pixel**, overlapping the one before,
  or seams show at a scale such as 2.6.
- **Images that wait for scrolling** are missing unless `load_lazy`: `loading=lazy` and the usual
  `data-src` attributes. Backgrounds and other scripts' ways are neither loaded nor counted.
- A page that scrolls inside an element of its own gives only what that element shows.
- Test: `tools/kako/tests/test_kako_page_picture.py`; with `KAKO_PAGE`, `KAKO_SHOTS` and
  `--allow-nonlocal-connections` it draws a real page.

## A zoom per site (Android, 162.0.2+011, 2026-12-30)

Real page zoom with reflow, `BrowsingContext.fullZoom`, as on the desktop (白い熊, 2026-12-30).

- **The app keeps the values, the engine applies them.** `KakoSiteZoom.kt`: percent per exact host
  in `shared_prefs/kako_site_zoom`, which the backup sweeps up by itself; 100 % has no entry. All of
  them go to the engine as one preference on the DEFAULT branch, `kako.zoom.sites`.
  `KakoSiteZoom.sys.mjs` gives a tab its zoom from `GeckoViewNavigation.onLocationChange`, and every
  open tab when the preference changes. An adoption that loses that call shows as a zoom that works
  when set and is gone on the next page.
- **A private tab uses the stored values; what is changed in one stays in memory** and goes with the
  last private tab.
- **100 % always**: the PDF viewer, a picture or video in a tab of its own, everything not http(s).
- **The global font size is a full zoom too** (`LookAndFeel::SystemZoomSettings`), so the two
  multiply. The percent shown is the site's own part.
- **The host is compared as the engine writes it** (ASCII, lower case); the app's addresses are
  written for reading, hence `KakoSiteZoom.hostOf`.
- **GeckoView's windows are of the type `navigator:geckoview`** (`geckoview.xhtml`). +011 asked for
  `navigation:geckoview`, found none, and no open page changed before it was loaded again; the
  test wrote the same wrong name and passed. It reads the type from the source file now.
- **Any whole percent, 30 to 400 (162.0.2+013; 白い熊, 2026-12-30)**: `KakoZoomRuler` is dragged
  under a fixed mark, 6 dp for 1 %, and stands still for 3 % of travel at 100. The buttons move by
  1 % and repeat while held. During a drag the page is laid out anew every 160 ms at most; when the
  value rests (a button: 0.8 s after the last touch) the tab is reloaded, by 白い熊's wish.
- **`KakoZoomBar`** is a dialog window that lets touches through to the page; it ends with the tab,
  with a site that has no zoom, and with any other screen of the app. Menu row
  `KakoZoomMenuItemProvider`; list in the UI settings, section "Tabs". Not in a custom tab's menu.
- A page with a fixed-width viewport tag does not reflow, it is only magnified.
- Test: `tools/kako/tests/test_kako_site_zoom.py` (engine side only). Upstream's wish for the same
  is bug 1547181; when it lands, take upstream's and drop this.

## Download file names (Android, 162.0.2+012, 2026-12-30)

`nsExternalHelperAppService::SanitizeFileName` uses the desktop's list of forbidden characters on
Android too: upstream's Android list also replaces `;,+=[]` with `_`. Both ways of saving go through
it (a link's `download` attribute, and the extensions' `downloads.download`). The shared define
`OS_FILE_ILLEGAL_CHARACTERS` in `nsCRTGlue.h` is left alone: quota storage names its directories
with it.

## Bottom sheets and EMUI's dialog observer (Android, 162.0+004, 2026-12-11)

- **EMUI's `android.app.Dialog` is not stock**: it registers a `ContentObserver` of
  `Settings.Global` in `onAttachedToWindow` and removes it in `onDetachedFromWindow`. Material's
  `BottomSheetDialog` overrides `onDetachedFromWindow` without calling the method it overrides,
  so every bottom sheet stayed registered after it closed and kept its activity in memory
  (白い熊, 2026-12-11: six `HomeActivity` where one was open, three of them held by the main menu).
- **The call is added to the class when the app is packaged**: `KakoBottomSheetDetachFix` in
  `mobile/android/fenix/app/build.gradle`, a class-visitor on Material's class. The build fails
  when the method is no longer there. Check on a built APK: the dialog's `onDetachedFromWindow`
  (find the obfuscated name in `mapping.txt`) must contain an `invoke-super`. A dialog class of
  our own that overrides `onDetachedFromWindow` must call super for the same reason.
- **A heap graph of the release build needs no debuggable build.** The app is profileable, so
  the phone's tracing service takes one: `adb shell perfetto --txt -c - -o
  /data/misc/perfetto-traces/<name>.pftrace` with the data source `android.java_hprof` and
  `process_cmdline: "shiroikuma.kako"`; read it with `trace_processor` (tables
  `heap_graph_object`, `heap_graph_reference`), following references from the roots and
  leaving out `Reference.referent`. `am dumpheap` is refused. The trace holds page addresses:
  remove it from the phone afterwards.
- **A recreated activity keeps its window and its decor view** (a change of the browsing mode
  recreates `HomeActivity`). Whatever is hung on the decor view per activity — a listener on its
  `ViewTreeObserver` above all — piles up, one per recreation, and must hold no activity.
  `KakoHints.watch` did both until 162.0+005: it now watches a decor view once and holds the
  application context.
- **One earlier activity stays held by EMUI itself** and is not ours to free: the decor view's
  `PressGestureDetector.mContextActivity` names the activity the window was first made for.
  So "Activities: 2" after a change of the browsing mode is expected; a number that grows is not.
- "Activities" in `dumpsys meminfo` above the number of activity records is the sign.

## The file dialog (Android, 162.0.2+014, 2026-12-31)

The black-yellow skill's "File dialog — one for every disk operation" (白い熊, 2026-12-31). Every
picker of files and directories in the app is our own dialog.

- **One activity, `KakoFileDialogActivity`**, translucent and not exported, draws `KakoFileDialog`
  and answers in the form Android's picker does, with `file:` addresses in place of `content:`.
  The answer names our own component: an intent without one counts as leaving the app, and Android
  then throws `FileUriExposedException`.
- **The way in is `KakoFilePick`.** In Fenix a call site wraps its contract in `KakoFileContract`;
  android-components hand their intent to `ForkFilePicker` (support-ktx). **Without the access to
  all files Android's picker opens as before**; the UI page, section "File dialog", shows the state
  of the access. After an adoption look for new `OpenDocument`, `OpenDocumentTree`,
  `CreateDocument`, `GetContent` and `PickVisualMedia`, and wrap them.
- **The access is asked for at every start by hand while it is missing (162.0.2+017)**: `KakoFileAccess`,
  called from `HomeActivity`. It waits for the first-run pages and any other window, and never comes
  over a link or share from another app.
- **A chosen directory may therefore be a plain path** where upstream expects a tree address:
  downloads (`DownloadLocationManager`, `DefaultDownloadFileWriter`, `DefaultDownloadFileUtils`),
  the export directory (`KakoExim.exportDir`, `createIn`) and a page's directory upload
  (`GeckoSession.FilePrompt.confirm` → `IntentUtils.traverseDirectory`) each have a branch for it.
- **A page's file field that may also use the camera** first asks which: upstream offered the camera
  and the recorder in Android's chooser. The capture is started with `FORWARD_RESULT`.
- The files `KakoFile*.kt` and `KakoTag*.kt` are ported from 白い熊 走査 (`sk/SkFile*.kt`); the rules
  for names and tags come from 書類管理 and are changed there, not here. The filters are
  `KakoFilters`, whose groups can now have several chips on (`several`).
- Not covered: files of cloud providers (they have no path), and the desktop product, whose file
  dialogs are GTK's.

## The share dialog (Android, 162.0.2+015, 2026-12-31)

The skill's "Share dialog — our own, in every app that shares".

- **`KakoShareDialog` has two hosts**: `ShareFragment` for a page and for tabs, and
  `KakoShareActivity` for what android-components share (`ForkShare`, support-ktx: a link, selected
  text, a picture, a downloaded file, a crash). `isSystemShareSheetSupported` is always false, so
  that Android 14 and later take the same way.
- **What upstream offered beside the apps are pills in the list** (`KakoShareOwn`): copy, the
  devices of the account, PDF, print. They are moved and hidden like the rest.
- **Direct targets take files**: a text goes as a small file from `cacheDir/kako_share`, an address
  as an HTML page that leads to it. Order, hidden pills and targets are in the theme's preferences
  (`kako_share_…`) and travel in the backup.
- `ShareFragment` dismisses itself in `onPause`; while a direct target is being picked in another
  app it does not (`picking`).
- **Every pill has an editor (162.0.2+016)**: `KakoShareEditor`, by "Edit…" in the menu of a held
  pill; name, icon (a glyph, any app's icon or any picture, kept as a PNG of 96 px), colour, colour of
  frame and text. `KakoSharePill.kt` draws a pill with its edits;
  its 25 glyph keys are shared by all sister apps. The edits (`kako_share_edits`) go by the pill's key;
  `KakoShareLinks.save` writes targets, order and edits at once, since another destination is another
  key. The browser's own pills are edited too: their icon is a glyph, so a colour tints it.
- **There is one colour picker, `KakoColorPicker`** (Compose; preview, swatches, RGB sliders, hex). The
  UI page, made of Views, opens it through `KakoColorPickerDialog`, which hangs an empty `ComposeView`
  into the activity while the dialog is open.
- **A direct target gets a text or an address as it is** where the window for `SEND_TO_DESTINATION`
  carries the meta-data `shiroikuma.share.TEXT` (a chat of Jami); else as a file, as before. A
  protected contact opens the editor first, and nothing of it is kept before "Add".

## Git conventions

- All fork work on `custom`; `release` stays a byte-identical upstream mirror.
- No `Co-Authored-By` / "Generated with Claude Code" trailers in commits or PRs.
- Commit messages: imperative subject, body explains the why.
