<div align="center">

<img src="tools/kako/icon/icon-final-round.svg" width="120" alt="白い熊 火狐 icon" />

# 白い熊 火狐

**Firefox in pure black & yellow — on the phone and on the desktop — with extension freedom on the release channel.**

A fork of [Mozilla Firefox](https://github.com/mozilla-firefox/firefox) (release channel) with **major additions**: custom AMO extension collections unlocked on release, add-ons installable straight from a file, a fully settable black/yellow UI with external fonts, pinned extension buttons that carry the extension's own options on a two-row toolbar, one-tap sync from that toolbar, whole-profile export & import — scriptable from outside the app, and handed to a companion app through a verified data door — about:config, a line-traced fox, **not one tracker in the APK**, and a **GNU/Linux desktop build** in the same palette.

Installs **side-by-side** with stock Firefox/Beta/Nightly: app id `shiroikuma.kako` on Android, package `shiroikuma-kako` with its own `~/.mozilla/kako` profile on the desktop.

**📥 Latest release: [`162.0.2+018`](https://github.com/ShiroiKuma0/shiroikuma-kako/releases/latest)** — [all releases & downloads »](https://github.com/ShiroiKuma0/shiroikuma-kako/releases)

</div>

---

## 🕵 Zero trackers

Stock Firefox for Android ships three, and a scan of the APK names them: **Adjust**
(install-attribution analytics), **Sentry** (crash reporting) and **Mozilla Telemetry**
(Glean). This build contains **none**.

They are removed at source, not switched off. Adjust and Sentry are deleted outright —
dependencies, tokens, the manifest receiver, the services behind them. Glean goes further
than the app: 34 telemetry-only files deleted, the call sites cleared out of another 111,
the metrics generator removed so its 120 generated files and megabyte of Kotlin are never
produced, and the SDK itself absent from the APK. The Data Choices screen loses the three
switches that fed it, since they would now control nothing.

**Since `155.0.1+019`, nothing reports a crash either.** Earlier builds claimed a clean
scan on the strength of a dex grep for Glean — which answers one of those 588 signatures,
not all of them — and a tracker scanner had been reading two more all along, both of them
android-components' crash uploaders: `SendCrashReportService` and
`SendCrashTelemetryService`. Both are gone, with the code paths that started them, so the
browser no longer sends anything to Mozilla on its own. Crash *handling* stays exactly
where it was: crashes are still caught, still recorded locally, and still announced, and
the prompt's Report button still works if you deliberately tap it.

Getting Glean out completely meant giving up the prebuilt engine: Mozilla's published
application-services binaries carry it, and nothing on the app side can reach inside them.
So Android now builds Gecko and application-services from source, and this is the only
part of the fork that costs real build time — about sixteen minutes.

---

## 🛡 WireGuard tabs

On Android, a tab can be bound to one WireGuard profile of 白い熊 考直 (kojiki) while the
tabs beside it go their ordinary way. The tab manager has a page **WG** right of Normal
and **Private WG** right of Private; the profile is picked once, from kojiki's own list.
Every request of such a tab — the page, its icons, its downloads, the search suggestions
typed in it — goes through that profile's tunnel, and **fails closed**: when the profile
is down, nothing of the tab leaves the phone. The tunnel's password is never written to
disk. HTTPS-Only Mode is the default, and the browser's own portal and connectivity
checks are switched off.

Several profiles work side by side: a long press on the "+" picks the tunnel for one tab,
and a tap on the "WG <profile>" mark of an open tab moves it to another tunnel or out of
all of them — as a new tab with the same history and none of the old one's cookies.

---

## 🏠 A home page for opening things

The home page starts with a selector for the **kind of tab** — Private, Private WG,
Normal, WG, and the WireGuard profile — and everything opened from the page obeys it,
a typed address included. Under it: the shortcuts as **one row**, the bookmarks of one
directory as **one row** that is arranged in place, and the **history** itself, newest
first, with "Open all". Tap into the address bar and the page stays: what is typed
filters the history, the bookmarks and the shortcuts, and nothing is sent anywhere
until Enter.

---

## 🔎 A zoom for each site

Firefox on the desktop remembers how large you like a site; on Android it cannot. Here it
does. **Site zoom** in the main menu opens a small bar over the page, with a ruler
to drag to any whole percent from 30 to 400, and −, + and Reset beside it. The page follows
as you drag. It is laid out anew at the chosen size rather than merely magnified, the browser keeps it
for that site, and every other site stays as it is. The UI settings list all sites that have
a zoom of their own, and the backup carries them.

---

## 📂 One file dialog, one share dialog

On Android, a file is picked in the browser's **own dialog**, whoever asks: a web page's
upload field, the download directory, an extension, a font, a backup. It has five looks,
sorting, the directories used last, and a search by name, tag or regular expression. It
needs the access to all files; without that, Android's picker opens as before.

Sharing has a dialog of its own too. Every app is a pill that can be dragged into place,
hidden, or given another name, icon and colour. **Direct targets** go straight to a paired
device or one Jami chat, without a stop in between. Copy, print, "Save as PDF" and the
devices of your account sit in the same list.

---

## 🧩 Extension freedom on the release channel
Stock Fenix locks custom AMO add-on collections behind Nightly. This fork opens those channel gates on release: point the browser at any AMO collection and install everything in it — collection extensions are AMO-signed, so release signing enforcement never objects. `about:config` and the full secret-settings menu (five taps on the About logo) are unlocked too.

Extensions here also **run on Mozilla's own sites**. Stock Firefox fences every extension off eleven hosts at once — AMO, its CDN, the discovery pane, SUMO, and the Firefox Accounts and Sync servers — and grants no exception, not even to an add-on you installed yourself, so a userstyle or userscript simply stops working the moment you land on one. A switch on both products, on by default, takes the fence down: your extensions behave on `addons.mozilla.org` exactly as they do everywhere else. Two separate mechanisms guard those hosts and both come down together — the domain list, and the hardcoded check that singles out AMO — the second at the price of hiding `mozAddonManager` there, so AMO's install button falls back to a plain download and the ordinary install prompt. Turning the switch off restores both.

Extensions also install **straight from a file, in one click**. A collection can only hold add-ons published and reviewed on AMO, which locks out anything personal; the add-ons screen here takes an `.xpi` off the device instead, so an extension signed for self-distribution — private, unlisted, unreviewed — installs on the phone like any other. Both products put it on the extensions page itself, behind a folder-with-plus button — left of the cog on the desktop, left of the overflow on the phone — rather than three clicks down a menu. The desktop build goes further and requires no signature at all — signature enforcement is off in the build *and* in the fork's branding defaults — so a modified add-on can be tested unsigned and only signed when it ships. Such an xpi still has to declare its own add-on id, there being no certificate to take one from. On the desktop the same command sits on the **right-click menu of the extensions toolbar button**, so an `.xpi` can be installed without going to the add-ons page at all.

The add-ons list is arranged for this way of working: add-ons installed from a file are listed **first**, ahead of everything the collection brought in, and each one shows its **installed version** under its name — on both products — so the build you just sideloaded is legible without opening anything. And since the desktop build requires no signature, it no longer warns that your own add-ons “could not be verified”.

---

## 🖥 The same browser on the desktop
A GNU/Linux `amd64` build, packaged as a `.deb` and wearing the same pure black and `#FFFF00`. Chrome, popups, sidebar and the New Tab page are themed by a built-in theme, in-content dialogs and preferences by a globally registered stylesheet, and the window itself is traced with a yellow frame that dims when it loses focus — 白い熊 火狐 draws its own titlebar, so no window manager will do it for you. Add-on signature enforcement is switched off in the build, which is what makes a self-modified extension installable without a round trip through AMO. It installs alongside stock Firefox with its own package name, its own `/opt` prefix and its own profile, and shares this repository, this version number and this icon with the phone.

Since `160.0.1+003` none of those colours is fixed. The desktop has its own table of **148 colour roles**, each a preference, each settable on a **白い熊 火狐 UI** page that opens with a long press on the menu button (☰), from the app menu, or from a pill at the top of Settings. Since `161.0+003` every menu row carries an icon coloured by what the row does, checkable rows are outlined switches, the page exports and imports its own state, and Developer Tools and the PDF viewer's toolbar take their colours from roles too. Push buttons are outlined pills — the one that commits is thick and bold, a deleting one red, none filled; toggles are an outlined track with a solid dot; menu rows and the app menu are full-width pills with a clear line between groups. The package carries **English and Japanese** and follows the system's language, and every string the fork adds exists in both.

---

## 🖤💛 The 白い熊 火狐 UI
Pure black `#000000` and pure yellow `#FFFF00` are only the defaults. Every colour the browser shows under the theme is a **role** of its own — 121 of them on Android, in fifteen sections: the label, frame and ground of a button, a dialog's title and text, a switch's outline and dot on and off, each kind of menu icon, list dividers, the toolbar, the tabs, the system bars — and each is a swatch on a dedicated settings page, in the section of the thing it colours, with a reset of its own.

The page (pinned at the top of Settings, or long-press the menu button) is a folding accordion. On top, a pill to the browser's own settings and a wrapping index of chips, one per section, each with its section's icon in one of seven colours that say what kind of thing the section is; tap a chip to jump, long-press to drag it, and the sections follow. **App language** is the first of them. Fonts (external ttf/otf import, weight, 70–160 % scale), border widths in half-dp steps and the two-row toolbar live in the sections they belong to.

The same rule shapes the whole app. **Every button is an outlined pill, never filled** — 3 dp and bold for the main action of a block, 1.25 dp otherwise, red for one that deletes. **Switches** are an outlined track with a solid dot. **Menus** — dropdowns, toolbar popups, the long-press menu and the main menu — draw each action as a full-width pill with its icon coloured by what the row does: green connects and reloads, heavy blue writes, light blue is about an account, orange copies and shares, rose blocks, red deletes. Upstream's own screens are not edited for any of this: their layouts name roles, and the stored colours are laid over them when the app runs.

All of it is in **English and Japanese**.

---

## 💾 Export & import the whole profile
Pick a backup directory once; the page then shows the newest export in it every time you open it. One panel exports — or restores — the browser by category, **nineteen of them**: the 白い熊 UI theme, imported fonts, Firefox's own settings, bookmarks, saved passwords, credit cards and addresses, open tabs, browsing history, the search engine you chose and your Firefox Account sign-in — and, since `155.0.1+036`, **`about:config` preferences, custom search engines, pinned shortcuts, site permissions, the never-save-a-password list, tab collections, and the extensions themselves with everything stored inside them**.

The point of that list is that almost none of it lives where you would guess. Fenix keeps its settings in **two** preference files, not one — 82 keys in the file a backup used to read, 112 in the one it did not. A custom search engine is an XML file, not a preference. `about:config` is Gecko's own `prefs.js`. Pinned shortcuts, site permissions, the never-save list and collections are four separate databases. The settings category now sweeps every preferences file the app has, so the one upstream adds next cycle travels without anyone noticing it exists — while the key to your password database, this app's automation token and one-shot migration stamps are held back, because restoring those breaks the phone they land on.

**Your extensions come back as extensions, not as a shopping list.** The archive used to record which add-ons were installed and leave the restore to re-download each from AMO — needing the network, needing AMO to answer, needing every add-on to still be listed. The XPIs travel now, and the restore installs from the file: the exact builds that were backed up, offline. Their storage travels with them, split so a routine backup can skip the bulk — **extension settings** (each add-on's own options) and **extension databases** (everything in `indexedDB`, which for a dictionary add-on is gigabytes). Restored add-ons approve themselves silently, since you already granted those permissions on the phone the backup came from.

Making that work meant getting a detail exactly right: Gecko names each extension's storage after a `moz-extension` UUID it mints per profile, so restored data belongs to nobody unless the add-on comes up under the UUID it was backed up with — and that cannot be arranged afterwards without leaving the add-on installed, enabled and unable to serve a single one of its own files. So a restore stages everything and installs nothing; the UUIDs go into the profile with the engine down, and the add-ons are installed after, adopting them.

The archive is a ZIP of readable JSON — no databases, no opaque blobs — plus the extension files themselves, and it is read back as a stream, so a multi-gigabyte restore never has to fit in memory. Two limits are honest and inherent: **visit times do not survive** a round trip, because the history store offers no timestamped write, so a restored history is dated to the restore; and **per-tab engine state** — scroll offsets, form contents — is the engine's opaque blob, so tabs come back unloaded at the top of the page.

Credentials necessarily travel as plaintext inside the archive, which the panel says out loud — and that includes the account's refresh token, so anything that can read a backup can sign in as you. Treat the file like the passwords it holds, and encrypt it wherever it is stored.

## 🤖 Backups that another app can trigger
The same export answers a broadcast, so an automation app can back the browser up headlessly — no Activity, no tapping — and be told the exact path, byte count and category count of the ZIP it just wrote, with live progress reported as real counts (`区分 3/8 — Fonts`) rather than a percentage. The enumeration it answers says which items start ticked, so the caller's picker opens on the browser's own answer instead of guessing one. A running export can be **stopped from outside**: the cancel unwinds it at the next category boundary and takes the half-written archive with it, leaving the backup directory exactly as it was found. The whole surface sits under one switch inside Export / Import, and an authorization token is available for callers that want one — off by default, because a pasted secret cannot survive the wipe this feature exists to recover from.

---

## 🚪 A data door for a clean phone
Beyond writing a ZIP to a directory, the browser will hand its whole backup **straight to a companion app through a file descriptor** — and take one back the same way, which is what makes restoring onto a wiped phone possible at all. A descriptor rather than a path is the point: a backup being assembled is renamed on commit, and it is encrypted and checksummed per file its owner knows about, so a file dropped into that directory by someone else would be moved out from under them, unencrypted and unverified. Because the caller chooses where the data lands, it is identified before a byte moves — an exact package name, the uid the kernel reports, and a pinned signing certificate, all three. Restoring is reachable **only** through that identified door, never through the open broadcast surface. The work runs in a foreground service with real progress and a working cancel, an incoming archive is spooled under a size cap rather than held in memory, and every restored preference is written to disk before success is reported.

A restore now also **says so while it runs**. Until `155.0.1+020` the import side sent no progress at all and answered only when it was finished, which made a slow restore indistinguishable from a dead one — and one step of it was genuinely slow, because it decided which extensions to reinstall from a browser-store list the engine had not filled in yet and so refetched every one of them from AMO over the copy already on disk. It waits for that list now, every network step is bounded, and the whole import carries a deadline that answers even when the work behind it will not.

---

## 📌 Pinned extensions & the two-row toolbar
Any extension with a browser action can be pinned to the toolbar from its settings screen, desktop-style — with its real multicolor icon, an icon-size slider, long-press reordering, and a drag-to-reorder dialog. A toggleable two-row layout keeps navigation and the address pill on top and moves new tab, pinned extensions, manage-extensions, tab counter, the account button and the menu to their own row beneath.

---

## ⚙ An extension's own options, on its button
On the PC, right-clicking an extension's toolbar button offers whatever that extension puts there — Stylus alone offers "Toggle current tab", "Turn all styles off", "Manage" and "Reload". On Android none of it was reachable, because the API behind it does not exist there: `browser.menus` is implemented for the desktop only, and GeckoView's scaffolding for it has answered "Not implemented" since 2019. This fork ships the missing half, so extensions can register those options on the phone at last — and a long press on a pinned button now shows the fork's own move-and-remove entries, a yellow rule, and below it everything the extension itself offers. Checkboxes, radio entries and separators render, and a nested entry is indented rather than lost.

The main menu's extensions list works the same way. A tap does what the extension wants, and a **long-press always opens the popup page the extension's manifest declares**. So an extension that takes the tap for itself still has a reachable menu. 白い熊 Stylus does exactly that: a tap toggles every style, and a long-press opens its menu. An extension can check `browser.runtime.getBrowserInfo()` for `fork: "shiroikuma-kako"` to tell this browser from stock Firefox.

---

## 🔄 Sync now, one tap away
Your Mozilla-account avatar sits on the toolbar, left of the menu, and a tap on it syncs — where stock buries the same action three taps deep in the menu. The button is also the receipt: it wears a sync glyph while the run is in flight, then flashes a checkmark and a snackbar when it lands, or a warning when it fails. Only syncs you started this way announce themselves; the ones the browser runs on its own stay quiet. Long-press the same button for the account itself — settings when signed in, re-authentication for a session that broke, sign-in when signed out — so the button is never a dead end. The picture itself is fetched patiently: a cold start without network no longer leaves a faceless person glyph in its place for the day, because the browser keeps trying until it lands, and Account settings has a button to download it fresh — the way to pick up a picture you have just changed.

---

## 📄 Local HTML files open in the browser
Tap a saved page in a file manager and 白い熊 火狐 is in the "open with" list — and actually renders it. Stock Fenix claims `text/html` only for `http(s)` URLs, and its engine reads `content://` for PDFs and nothing else, so a local `.html` file finds no handler at all. Both gates are opened here. The document still reaches the engine through the `content://` URI the file manager granted, so a caller has to hold the file rather than merely name a path.

---

## 🦊 The line-traced fox
The icon is the Nightly fox redrawn as yellow line art on black, from one master SVG in `tools/kako/icon/` — rendered into Android's adaptive and legacy mipmaps, and into the desktop branding and hicolor icon set. The two geometries differ on purpose: Android masks and crops adaptive icons, so the phone keeps its safe-zone padding, while the desktop icon is full-bleed and transparent so the panel shows through exactly as it does for stock.

---

## Built on Mozilla Firefox
A fork of [mozilla-firefox/firefox](https://github.com/mozilla-firefox/firefox) tracking the **release** channel tag-to-tag (app id `shiroikuma.kako`, so it coexists with the official builds). All credit to Mozilla for the browser itself; the code remains under the [Mozilla Public License 2.0](LICENSE).

Branch model: `release` is a byte-identical upstream mirror, set to the adopted `FIREFOX_*_RELEASE` tag; **`custom`** carries every fork commit, rebased onto that tag. The fork's changelog is [`CHANGELOG-shiroikuma.md`](CHANGELOG-shiroikuma.md).

## Building

Both products build from this one tree; the mozconfig picks which, and each keeps its own objdir.

### Desktop (GNU/Linux amd64 → `.deb`)

A full build, not an artifact one. `mach bootstrap` cannot help here — on Linux it installs almost nothing and every real toolchain comes from a taskcluster index lookup that will not resolve from a release-tag checkout carrying its own commits — so it builds against the distro toolchain:

```bash
sudo apt install clang-20 libclang-20-dev lld-20 libstdc++-14-dev \
  libdbus-glib-1-dev libx11-xcb-dev libfontconfig1-dev libfreetype6-dev \
  wasi-libc libclang-rt-20-dev-wasm32 libc++-20-dev-wasm32 libc++abi-20-dev-wasm32
cargo install cbindgen

export MOZCONFIG=$PWD/tools/kako/mozconfig-desktop
git clone --depth 1 https://github.com/mozilla-l10n/firefox-l10n.git ~/.mozbuild/l10n-central
./mach build && ./mach package-multi-locale --locales en-US ja
tools/kako/deb/build-deb.sh          # → ~/tmp/shiroikuma-kako_<version>_amd64.deb
```

`libstdc++-14-dev` is not a typo: clang-20 selects the highest GCC it finds, so without it every C++ header lookup fails even though g++ 13 is the system compiler. The four wasm packages exist solely to keep RLBox sandboxing of graphite/ogg/hunspell/expat enabled.

### Android (arm64-v8a → `.apk`)

A full build, like the desktop one. It has to be: getting Glean out of the APK completely means building application-services in-tree, and that needs Gecko from source rather than the prebuilt engine. About sixteen minutes.

```bash
git clone --branch custom git@github.com:ShiroiKuma0/shiroikuma-kako.git
cd shiroikuma-kako
./mach python python/mozboot/mozboot/android.py --ndk-only --no-interactive       # NDK r30
./mach python python/mozboot/mozboot/android.py --artifact-mode --no-interactive  # SDK

export MOZCONFIG=$PWD/tools/kako/mozconfig-android-src
./mach build
./mach gradle fenix:assembleRelease
# APK: objdir-kako-src/gradle/build/mobile/android/fenix/app/outputs/apk/release/fenix-arm64-v8a-release.apk
# then zipalign + apksigner with your own keystore
```

Up to 157 a separate step had to keep Gecko's allocator out of `libmegazord.so`, or the app force-closed the moment `places.sqlite` was opened. From 160 on upstream has removed the cause (bug 2035575) and links the library against `mozglue` again on purpose; nothing extra is needed.

`tools/kako/mozconfig` still builds the old artifact configuration — faster, but the prebuilt application-services binaries carry Glean, so that APK is not tracker-free.
