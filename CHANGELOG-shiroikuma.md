# Changelog — 白い熊 火狐 (`shiroikuma.kako`)

Everything built on top of stock Firefox (release channel) — the Android browser
(Fenix) and, since 153.0.4+019, the GNU/Linux desktop build. Tags are
`<upstream-base>+<build>`; the fork commits live on `custom`, rebased onto each
adopted `FIREFOX_*_RELEASE` tag, and one tag covers both products. Newest on top; each
release has the fork’s changes under “白い熊 火狐” and, where it adopts a new Firefox
version, what upstream brings under “Upstream Firefox”.

## Unreleased

### 白い熊 火狐

- **Violet is out of the swatches of the share pill editor** (Android); eight stay. A pill that has it keeps it.
- **A mail with a fixed receiver can go to a direct target too**, when it carries a file or a text: the
  file with its own type, else the text, never the address.

## 162.0.2+017 — 2026-12-31

### 白い熊 火狐

- **The browser asks for the access to all files at its start** (Android) as long as it is not granted;
  “Not now” holds until the next start. A link opened from another app is not interrupted.
- **A pill of the share dialog held with a completely still finger opens its menu too.**

Android only; the desktop package of 162.0.2+010 is the current one.

### Upstream Firefox

Still Firefox 162.0.2; what it brings is under 162.0.2+000 below. Mozilla's notes:
<https://www.mozilla.org/en-US/firefox/android/162.0.2/releasenotes/>.

## 162.0.2+016 — 2026-12-31

### 白い熊 火狐

- **Every pill of the share dialog can be edited** (Android): held and let go, “Edit…” changes its
  name, its icon and its colour; frame and text take the colour where wanted. The icon is one of 25,
  the icon of any app (“App icon…”) or any picture (“Picture…”).
  “Reset” goes back to the original. It works for apps, direct targets and the browser's own entries.
- **The colour picker has sliders** for red, green and blue and a live preview, in the editor and in the
  UI settings; there also one for the opacity.
- **Jami chats as direct targets**: “Add…” lets a chat be chosen, and a page goes to it as a plain
  link. A direct target shows the picture of the contact, and “Send to” picks another destination. For a
  protected contact the editor opens first; nothing of it is kept before “Add”.

Android only; the desktop package of 162.0.2+010 is the current one.

### Upstream Firefox

Still Firefox 162.0.2; what it brings is under 162.0.2+000 below. Mozilla's notes:
<https://www.mozilla.org/en-US/firefox/android/162.0.2/releasenotes/>.

## 162.0.2+015 — 2026-12-31

### 白い熊 火狐

- **Our own share dialog** (Android) in place of Firefox's and the system's: every app is a pill with
  its icon. A pill held and moved keeps its place; held and let go, it shows a menu (top, bottom,
  reset the order, hide). “Add…” brings in direct targets of other apps, such as a paired device,
  and hidden entries. Copy, the devices of the account, “Save as PDF” and “Print” are pills too.

Android only; the desktop package of 162.0.2+010 is the current one.

### Upstream Firefox

Still Firefox 162.0.2; what it brings is under 162.0.2+000 below. Mozilla's notes:
<https://www.mozilla.org/en-US/firefox/android/162.0.2/releasenotes/>.

## 162.0.2+014 — 2026-12-31

### 白い熊 火狐

- **One file dialog for everything** (Android) in place of Android's picker: a web page's file and
  directory fields, the download directory, extensions from a file, fonts, bookmarks, pictures for
  search and QR codes, the export and import of the settings. It has five looks, sorting, the
  directories used last, and a search by name, tags or regular expression with filters. It needs the
  access to all files; without it Android's picker opens as before.
- **The UI settings have a section “File dialog”**: the access, the tag list, and the colours.

Android only; the desktop package of 162.0.2+010 is the current one.

### Upstream Firefox

Still Firefox 162.0.2; what it brings is under 162.0.2+000 below. Mozilla's notes:
<https://www.mozilla.org/en-US/firefox/android/162.0.2/releasenotes/>.

## 162.0.2+013 — 2026-12-30

### 白い熊 火狐

- **Site zoom: any whole percent** (Android), from 30 to 400. The bar has a ruler that is dragged
  sideways under a fixed mark, with a light catch at 100 %. “−” and “+” change the zoom by 1 %, and
  go on while they are held.
- **The open page takes the new zoom at once.** In 162.0.2+011 it kept the old one until
  it was loaded again. When the value comes to rest the page is also loaded again by itself.
- **Download file names keep “;”, “,”, “+”, “=”, “[” and “]”** (Android), as on the desktop. Each
  of them was replaced with “_”. What the desktop forbids stays forbidden.

Android only; the desktop package of 162.0.2+010 is the current one.

### Upstream Firefox

Still Firefox 162.0.2; what it brings is under 162.0.2+000 below. Mozilla's notes:
<https://www.mozilla.org/en-US/firefox/android/162.0.2/releasenotes/>.

## 162.0.2+011 — 2026-12-30

### 白い熊 火狐

- **A zoom per site** (Android), as the desktop has it: the page is laid out anew at the chosen
  size, the browser remembers it for that site, and all other sites stay as they are. “Site zoom”
  in the main menu shows the present value and opens a bar with −, + and Reset, under which the
  page can be scrolled. The UI settings list every site with a zoom of its own, under “Tabs”. The
  backup carries the values. A private tab uses them, and what is changed in one is forgotten with
  the last private tab. Deleting “Site permissions” deletes them.

Android only; the desktop package of 162.0.2+010 is the current one.

### Upstream Firefox

Still Firefox 162.0.2; what it brings is under 162.0.2+000 below. Mozilla's notes:
<https://www.mozilla.org/en-US/firefox/android/162.0.2/releasenotes/>.

## 162.0.2+010 — 2026-12-30

### 白い熊 火狐

- **Automation: `screen_state`** (Android, trial): 自由作業盤 can ask for the visible words of the
  page with their places on the screen, its address and its title, to go with a screenshot. A
  private tab answers only that it is private.
- **A sentence marked by a link (`#:~:text=`) stays in view** while the page is still growing
  (both products): a late advertisement above it no longer pushes it off the screen. The first
  touch, scroll, click or key ends this, as do 15 seconds after the end of the load. A scroll
  made while the page still loads is no longer undone at the end of the load.
- **Automation: `page_picture`** (Android, trial): 自由作業盤 can ask for the whole page as one
  JPEG, drawn by the browser itself without scrolling, and for the words in it with their places.
  A private tab answers only that it is private.
- **No dot on the menu button after a download** (Android). The “Downloads” row inside the menu
  still shows it until the downloads are opened.

### Upstream Firefox

Still Firefox 162.0.2; what it brings is under 162.0.2+000 below. Mozilla's notes:
<https://www.mozilla.org/en-US/firefox/162.0.2/releasenotes/>.

## 162.0.2+000 — 2026-12-23

### 白い熊 火狐

Both products, rebased onto Firefox 162.0.2; every change of 162.0.1 carried over unchanged.

- **Malayalam is back in the short list of "App language"**: upstream's new translations bring
  it to 81 %, over the four-fifths line it fell under at 162.0.
- **Secret settings: "Enable QWAC UI" is shown on release** (Android), like the other
  channel-gated switches, so the certificate details upstream now turns on through Nimbus can
  be switched off.

### Upstream Firefox 162.0.2 (`FIREFOX_162_0_1_RELEASE`..`FIREFOX_162_0_2_RELEASE`, 13 commits)

See also Mozilla's notes: <https://www.mozilla.org/en-US/firefox/162.0.2/releasenotes/> and
<https://www.mozilla.org/en-US/firefox/android/162.0.2/releasenotes/>.

- **webRequest** no longer reads the bodies of streaming requests (bug 2106544); on the release
  channel fetch upload streaming is switched off as well, so a page's streamed upload may fail.
- **WebRTC** parses SDP fingerprint hash types case-insensitively (bug 2106541).
- **Scrolling**: updates of the root scroll container are sent in the fallback case (bug 2104051).
- **View transitions**: paint unsuppression no longer replaces the previous page before an inbound
  transition has painted (bug 2103570).
- **Bidi**: preformatted text continued under another inline is resolved correctly (bug 2104849).
- **SVG**: text with a non-solid stroke is no longer painted with WebRender (bug 2103866).
- **Audio**: cubeb is updated (bug 2099037).
- **Internal**: the Glean timers that upstream moved to a monotonic clock (bugs 2103545, 2103570,
  1851430) are not taken; the telemetry they time is removed from this fork.
- Remote-settings, merino and security-state data are refreshed; no code change.

### Upstream Firefox 162.0.1 (`FIREFOX_162_0_RELEASE`..`FIREFOX_162_0_1_RELEASE`, 47 commits)

See also Mozilla's notes: <https://www.mozilla.org/en-US/firefox/162.0.1/releasenotes/> and
<https://www.mozilla.org/en-US/firefox/android/162.0.1/releasenotes/>.

- **Screen sharing** (desktop): browser tabs are offered to a page's `getDisplayMedia` only
  when tab sharing is on (bug 2081915).
- **GeckoView's fetch client** reads a large response with flow control instead of all at
  once (bug 2086339).
- **Certificate details in the trust panel** (Android): a "Secure connection" link opens the
  site's certificate, with the EU trust mark for a qualified certificate (QWAC); now on by
  default (bugs 2095532, 2082528, 2082529).
- **Sync pairing card** in onboarding (Android) enabled in every build (bug 2102408).
- **Onboarding** no longer crashes when a page is added to the pager (bug 2101198).
- **Listen to page** (Android): its media service no longer comes back after the app was
  killed (bug 2086186).
- **Security keys**: CTAP1 fallback on CTAP2 `GetInfo` errors, which fixes MitID (bug 2093140).
- **Media sessions** fall back to a guessed position when a page clears its position state
  (bug 2099154).
- **Startup** (desktop): the startup cache is no longer written as low-priority I/O
  (bug 2095840).
- **WebRTC**: webrtc-sdp is the main SDP parser; the old `setParameters` behaviour is
  unshipped (bugs 2103028, 2099965).
- **Containers**: a callback is released when the store is made during shutdown (bug 2103812).
- **New Tab** (desktop): the search bar follows the Recent Searches setting (bug 2100613).
- **AI window / Smart Page** (desktop): images in tables, timelines and text blocks; a spinner
  for the Auto model.
- Translations imported from beta, localisation and remote-settings data refreshed; build and
  test tooling (mach without orjson, WPT and Marionette screenshots).

## 162.0+009 — 2026-12-20

### 白い熊 火狐

Both products. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+009_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_162.0+009_amd64.deb` for GNU/Linux (amd64).

- **Desktop: the filter look on four lists** — Passwords, the history sidebar, History in
  Firefox View, and `about:config`.
  - **The search field carries the count** at its right: the number found, and the total
    after a slash where the list is narrowed and the total is known ("3 / 6058"). A small ✕
    beside it empties the field and puts every filter back.
  - **The row under the field** shows what is on, as chips with a thick, glowing frame and
    a ✕; while nothing is on it shows the pinned chips, thin. The round button at its right
    folds a panel out under the row and carries the number of filters that are on. The
    panel stays as it was left, also after a restart.
  - **Passwords**: the orders of the "Sort by" menu are chips; the menu and the count beside
    it are gone.
  - **History sidebar**: the five orders are chips; the "…" menu keeps "Clear history".
  - **Firefox View, History**: the field takes the full width; the two radio buttons are
    chips.
  - **`about:config`**: the checkbox "Show only modified preferences" is the group "State"
    (all, modified). New is the group "Type" (Boolean, number, string), which upstream
    cannot narrow by, with a thin bar under the field that shows the share of each type; a
    click on a segment shows that type only, and again all. Every chip carries its count.
  - **A chip dragged onto another of its line takes that place**; dragged up into the row
    it is pinned there, dragged out of the row down into the panel it is taken off. When a
    line does not fit, a pill "All" shows every chip.
  - **Colours are roles**, in a new section "Filters" of the UI page.
- Android: nothing changed since 162.0+008; the APK carries the number so that both
  products stand on one.

## 162.0+008 — 2026-12-19

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+008_arm64-v8a.apk` for Android (arm64).

- **One look for every list that is narrowed** — the filter look of the black-yellow theme,
  on Downloads, Bookmarks and Saved passwords.
  - **The search field is always in view**, under the top bar, with the number of items
    found at its right. The round search button at the bottom right is gone on all three
    screens, and so are the sort buttons of the top bars.
  - **Downloads** shows the found count and the total ("6 / 7"), and under the field a thin
    bar with one segment per type of file, each as wide as its share. A tap on a segment
    shows that type only; a tap on it again shows all. Held, a segment says its name and
    count. Upstream's row of filled chips is replaced.
  - **The filter row** shows what is on, as chips with a thick frame and a ✕; while nothing
    is on it shows the pinned filters as thin chips. The round button at its right folds a
    panel open under the row, with one line per group — "Type" with counts, "Sort by" — and
    carries the number of filters that are on. A small ✕ beside the count clears them all.
  - **Downloads can be sorted**: newest first (as before, under the time headings), by name,
    or by size. The choice is kept.
  - **Bookmarks and Saved passwords** have the one group "Sort by", with the orders their
    menus had.
  - **The panel stays open until it is folded**, also after the app was closed, and scrolls
    away with the list. Filtering is live; there is no "Apply".
  - **A chip held and carried moves** within its line; carried up into the row it is pinned
    there, carried down out of the row it is taken off. Held and let go, it says what it
    does. "Reset filter order" is in the UI settings under "Maintenance".
  - **Colours and measures are roles**, in a new section "Filters" of the UI settings.

## 162.0+007 — 2026-12-14

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+007_arm64-v8a.apk` for Android (arm64).

- **The pill of a snackbar is a low one.** The action of a message at the bottom of the
  screen — "Undo" after a tab is closed — was as tall as a pill elsewhere and reached from
  the upper edge of the message's frame to the lower one. It now stands clear of the frame.
  The area that takes the touch is as large as before.

## 162.0+006 — 2026-12-12

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+006_arm64-v8a.apk` for Android (arm64).

- **The home page begins with the pills that choose the kind of tab.** The line with the
  app's name and the private-browsing button at the top right are gone from the ordinary
  home page, and so is the wide space above and below the pills and between the sections.
- **While an address is typed, a row with no match is not shown at all.** The shortcuts
  row and the bookmarks row disappear together with their header and "Show all" when
  nothing in them matches the text; the two "add" tiles and the count of blocked trackers
  are hidden while typing. The matching history is therefore right under the pills, above
  the keyboard.

## 162.0+005 — 2026-12-11

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+005_arm64-v8a.apk` for Android (arm64).

- **A change of the browsing mode no longer leaves the earlier screen in memory.** The
  screen is built again when the browser goes from normal to private browsing or back,
  and the new one takes over the old one's window. The fork's watcher of long-press hints
  was added to that window once more each time, each copy holding the screen it came
  from — and after every layout pass the views were walked once per copy. The window is
  now watched once.
- Contains the change of 162.0+004, which was not released by itself: closed bottom
  sheets no longer stay in memory.

## 162.0+004 — 2026-12-11

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+004_arm64-v8a.apk` for Android (arm64).

- **Closed bottom sheets no longer stay in memory.** On EMUI every bottom sheet ever
  opened — the main menu above all — stayed registered with the system after it closed
  and kept the screen it was opened on alive; a process monitor showed the browser as
  "leaking screens" (six where one was open, after a day). EMUI's dialog registers an
  observer of the system settings when its window is attached and removes it when the
  window is detached, and Material's bottom-sheet dialog never passed the detaching on.
  The missing call is added to that class when the app is packaged.

## 162.0+003 — 2026-12-10

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+003_arm64-v8a.apk` for Android (arm64).

- **"Open link in private tab" keeps the WireGuard tunnel.** From a WireGuard tab, private
  or not, the new private tab is bound to the same profile. Before, it was an ordinary
  private tab outside every tunnel — and in a private tab that entry is the only way to
  open a link in a new tab.

## 162.0+002 — 2026-12-09

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+002_arm64-v8a.apk` for Android (arm64).

- **Closing the last private tab no longer closes the browser.** 162.0+001 crashed there:
  the page was told to make room for the vanished second line of the tab strip after its
  screen had already been left.

## 162.0+001 — 2026-12-09

### 白い熊 火狐

Android only. Upstream Firefox 162.0, unchanged: see Mozilla's release notes.

**Download:** `shiroikuma-kako_162.0+001_arm64-v8a.apk` for Android (arm64).

- **The tab strip has two lines.** The ordinary tabs are always the first line; the private
  tabs are a second line under it, marked with the mask, for as long as there are any.
  Before, the strip showed only the kind of the selected tab. The "+" of each line opens the
  home page with that line's kind of tab chosen.
- **Closing the last private tab opens the ordinary home page**, not upstream's private
  home page: the browser returns to normal browsing when no private tab is left.

## 162.0+000 — 2026-12-09

### 白い熊 火狐

The fork moves to Firefox 162.0. Upstream replaced the whole main menu, so the fork's
menu was carried over into the new one; everything else of the fork travels unchanged.
Both products are built from one commit and carry the same number.

**Downloads:** `shiroikuma-kako_162.0+000_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_162.0+000_amd64.deb` for GNU/Linux desktop (amd64).

- **The main menu, rebuilt on upstream's new menu.** Every row is again a full-width
  outlined pill with its icon coloured by what it does and a › where it opens something;
  switch rows stay plain with the outlined switch; the library entries (History,
  Bookmarks, Downloads, Passwords) are rows, not a grid; the default-browser card is
  traced like the rows.
- **The "WireGuard tunnel" row is back in the main menu**, under "Desktop site": it names
  the tab's tunnel and opens the choice of another one, or of none.
- **A long press on an extension's row in the menu opens the popup its manifest
  declares**, as before.
- **The full version is the menu's last line** again.
- **The custom-tab menu offers the external app** that can open the page, when there is
  one.
- **Three more secret settings are shown on the release channel**: the credit-card
  security code, tab groups in the menu, and the menu customisation screen.
- **The telemetry upstream added in 162 is removed** like the rest (Glean's new metrics
  index, the Listen to Page, menu customisation, PDF signature, VPN, Play Integrity and
  sync-pairing records).
- **The app-data backup carries a card's security code** now that the browser keeps one;
  older archives restore without it.
- **Malayalam leaves the short list of the "App language" picker**: upstream's
  translation fell to 78 %, under the four-fifths line.

### Upstream Firefox 162.0

Firefox 162.0, released 2026-12-08 (`FIREFOX_161_0_1_RELEASE..FIREFOX_162_0_RELEASE`,
4 900 commits). Mozilla's notes:
<https://www.firefox.com/en-US/firefox/android/162.0/releasenotes/> and
<https://www.firefox.com/en-US/firefox/162.0/releasenotes/>.

Android:

- Stronger fingerprinting protection in Standard Enhanced Tracking Protection.
- Links can be saved straight into a tab group: long-press a link, "Open in tab group".
- The credit-card security code (CVV) is saved and filled in, and an update of it is offered.
- Picture-in-picture: a video in a window of its own (secret setting).
- A customisable main menu: sections can be reordered, hidden and previewed (secret setting).
- The Trust Panel shows certificate details, and the EU trust mark for QWAC sites.
- An OLED ("Darkest") theme across the app.
- Mozilla's VPN behaves better while connecting and after an error.
- Fixed: the app did not follow the device's light or dark setting while open; the
  description of an image inside a link was not shown on a long press; several crashes
  (lone surrogates in tabs, history and logins; the download service; image loading).
- Built with JDK 25; R8 obfuscation is on.

Desktop:

- Import from the Arc browser; the `--start-maximized` command-line option; copying the
  page's address can strip tracking parameters; windows restored to their places on
  GNOME 51 and later.
- The old Privacy, Search, Sync and Applications settings panes are gone; only the
  redesigned ones remain.

Both:

- Web platform: streaming fetch uploads, declarative push, several import maps per page,
  `background-clip: border-area`, the regex escapes `\A`, `\z`, `\Z`.
- Security fixes (mfsa2026-136).

## 161.0.1+026 — 2026-12-08

### 白い熊 火狐

A housekeeping release on Firefox 161.0.1: the browser behaves as in 161.0.1+025, and
what changed is how builds are numbered and how the repository is kept. Both products are
built from one commit and carry the same number.

**Downloads:** `shiroikuma-kako_161.0.1+026_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0.1+026_amd64.deb` for GNU/Linux desktop (amd64).

- **The Android version code is a plain number** that rises by one with every build
  (`FORK_VERSION_CODE` in `gradle.properties`, `2020001026` for this build), no longer
  computed from the version. It continues from 161.0.1+025's `2020001025`, so the phone
  sees this build, and every later one, as an update.
- **The build counter starts again at +000 on a new Firefox version**, by itself:
  `tools/kako/bump-build.sh` compares the base version with the one the counter counts on
  (`BUILD_NUMBER_BASE`). Before, it was reset by hand and the first build was +001.
- **The changelog is `CHANGELOG-shiroikuma.md`**, with the fork's changes and upstream's
  in separate parts of each release; nothing of the earlier entries was dropped.
- **Repository only:** the local Claude Code skills, ours and upstream's 28, are gone, and
  so is the tracked `.claude/settings.json`; the `release` branch stands on the adopted tag
  `FIREFOX_161_0_1_RELEASE`, and upstream's other branches are no longer copied to this
  repository.

## 161.0.1+025 — 2026-12-08

### 白い熊 火狐

On Android, **the browser's context menu opens on a held press where a page blocks the
long press**, **the "+" of the tab manager opens the home page with that page's kind of
tab chosen**, and a picture opened in its own tab loads and saves properly. The desktop
product is unchanged apart from its version; both are built from one commit and carry
the same number. Built on Firefox 161.0.1. It includes 161.0.1+019 to +024, which were
not released.

**Downloads:** `shiroikuma-kako_161.0.1+025_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0.1+025_amd64.deb` for GNU/Linux desktop (amd64).

#### Android — the held press

- **A finger kept down 0.7 seconds beyond the long press, without moving, opens the
  browser's context menu** on a page that cancels the long press — the menu with "Open
  image in new tab" and "Save image". It is what Shift + right click is on the desktop.
- On a page that does not cancel the long press nothing changes.
- The menu opens where it always did: on a link, a picture, a video or an audio
  element. A picture under a transparent overlay, or drawn as a background, is not found.

#### Android — the tab manager and the home page

- **The "+" of each of the four pages of tabs opens the home page with that page's kind
  chosen at its top**: Private, Private WG, Normal or WG. What is then opened from the
  home page — a shortcut, a bookmark, a history row, a typed address — is a tab of that
  kind. Before, the "+" of a WireGuard page opened an empty tab, and the "+" of the
  private page a home page without the choice.
- On a WireGuard page the profile chosen is the default of the UI settings, or the one
  picked by a long press on the "+".
- With "homepage as a new tab" switched on, the earlier behaviour stays.

#### Android — a picture in its own tab

- **"Open image in new tab" loads the picture when its tab is first shown.** Loaded in
  the background it showed as a dot on a black page until a reload.
- **"Save image" from a picture's own tab names the tab it was opened from as the
  referrer.** It named the picture's own address, which a server that answers only
  requests from its own site refused; the save failed.

#### Android — extensions

- **A download an extension asks for is announced**: a toast when it begins and one when
  it has ended, failed or been cancelled. Before, nothing showed that it had started.
- **It goes to the directory of the browser's download settings**, no longer to the
  public Downloads directory whatever was set.
- **The mark of an extension allowed in private browsing**, beside its name in the list
  of extensions, is a ring with the mask inside it, as the other private-mode marks are.
  It showed as a plain yellow dot.

## 161.0.1+018 — 2026-12-08

### 白い熊 火狐

On Android, **the tunnel of a WireGuard tab is picked from the tree of groups of 白い熊 考直
(kojiki)**, and **a profile that is off is turned on when a tab asks for it**. The desktop
product is unchanged apart from its version; both are built from one commit and carry
the same number. Built on Firefox 161.0.1. It includes 161.0.1+017, which was not
released. For the groups and the turning on, kojiki 0.5.8+086 or later is needed; with
an older kojiki the profiles are one flat list and nothing is turned on.

**Downloads:** `shiroikuma-kako_161.0.1+018_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0.1+018_amd64.deb` for GNU/Linux desktop (amd64).

#### Android — WireGuard tabs

- **The picker is a drill-down.** A group of kojiki's WireGuard page is a row with the
  number of its profiles and a ›; groups and profiles stand in the order they have on
  that page. A path line of pills on top steps back up, and the picker opens in the
  group of the tab's present profile.
- **Search.** A field on top looks through every profile name and every group name; a
  profile found says in which groups it stands, a group found is stepped into.
- **Recently used.** At the top level the default profile and the six profiles used
  last stand above everything.
- **A profile that is off can be picked**, and is shown as off. "No tunnel" stands
  under the list, always in view.
- **One picker everywhere**: the "+" of the two WireGuard pages of the tab manager, the
  mark of a WireGuard tab in the address bar, the row "WireGuard tunnel" of the main
  menu, and the default profile in the UI settings.
- **The home page's row of profiles is short.** It shows the default, the profiles used
  last and the chosen one — no longer one pill per profile — and its last pill,
  "Other…", opens the picker.
- **A profile is turned on when a tab asks.** The browser asks kojiki to turn the
  profile on when a WireGuard tab is opened, when a tab is moved into a tunnel, and
  whenever a WireGuard tab begins to load — at most once in 20 seconds per profile.
  It does not ask so at a start of the app, at a return to it, for the choice of the
  default or for the picker's list, so a look at the app turns nothing on. When kojiki
  cannot turn the profile on, its reason is shown.
- **A page waits for its tunnel.** kojiki turns a profile it turned on off again when
  it is idle. The load of a page in a tab whose profile was not asked for in the last
  5 minutes is therefore held back, for at most 6 seconds, until kojiki has answered —
  typically a fraction of a second. The parts of a page never wait. A tab still never
  gets a direct connection.

#### Not yet confirmed on a device

- All of the above. On the phone it was built for, kojiki listed no profile for the
  browser at the time, so the picker showed only its note about that.
- Everything listed under 161.0.1+016 and 161.0.1+015.

## 161.0.1+016 — 2026-12-07

### 白い熊 火狐

On Android, **a WireGuard tab asks 白い熊 考直 (kojiki) for its tunnel by the profile's id**,
no longer by its name. The desktop product is unchanged apart from its version; both
are built from one commit and carry the same number. Built on Firefox 161.0.1.

**Downloads:** `shiroikuma-kako_161.0.1+016_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0.1+016_amd64.deb` for GNU/Linux desktop (amd64).

#### Android — WireGuard tabs

- **Asked by id.** A profile's name is not unique in kojiki: after an import had brought
  profiles of the same names a second time, kojiki's lookup by name took one the
  browser is not allowed on, and every WireGuard tab was refused. The browser now
  keeps the id of each allowed profile from kojiki's profile list and names the id
  when it asks for a proxy.
- **The list comes first.** At every start and every return to the app the profile
  list is fetched before the proxies are asked for, so the ids are current; with no
  answer within 2.5 s — an older kojiki — the names are asked for as before.
- A name typed by hand, or one the list does not hold, is still asked by name.
- Of two allowed profiles with one name, the one whose proxy is up is taken, then the
  one switched on, then the first. A tab's session context, and with it its cookie
  jar, is still named after the profile's name, so two such profiles cannot be used
  side by side.

#### Not yet confirmed on a device

- This change, and everything listed under 161.0.1+015.

## 161.0.1+015 — 2026-12-07

### 白い熊 火狐

On Android, **what an extension does over a WireGuard tab stays in that tab's tunnel**,
and the extensions' **downloads API is answered**. The desktop product is unchanged
apart from its version; both are built from one commit and carry the same number.
Built on Firefox 161.0.1.

**Downloads:** `shiroikuma-kako_161.0.1+015_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0.1+015_amd64.deb` for GNU/Linux desktop (amd64).

#### Android — extensions and WireGuard tabs

- **An extension's popup loads in the tunnel of the tab it is opened over.** Stock
  Firefox gives the popup no session context, so over a WireGuard tab everything the
  popup page loaded itself — a picture, a fetch — went out directly, beside the tunnel
  and with another cookie jar. It now takes the selected tab's context and privacy
  when that tab has a tunnel. A link of the popup that opens a new window loads inside
  the popup and is covered with it.
- **A tab an extension opens over a WireGuard tab is a WireGuard tab** of the same
  profile and privacy, listed on its page of the tab manager and marked as one.
- **Every tab tells an extension its tunnel**: `tabs.Tab.kakoWg`, the profile name on
  a WireGuard tab and the empty string on any other, without the "tabs" permission.
  An add-on can thereby refuse a direct load of its own. `cookieStoreId` is unchanged.
- The cost: a popup page's own `localStorage` and IndexedDB are separate per tunnel.
  `storage.local` and messaging are not affected.

#### Android — the extensions' downloads API

- **`downloads.download` is answered.** Stock Firefox for Android registers no download
  delegate, and every call waited forever without a result or an error. A GET of an
  http or https address is now handed to the browser's own download service and the
  call resolves; anything else is refused with an error.
- Over a WireGuard tab the download goes through that tab's tunnel, and never directly.
- Limits: of the request's headers only Referer and User-Agent travel; only the last
  part of `filename` is used; `downloads.onChanged` is not fired, so the resolved call
  means "started". Progress shows in the download notification.

#### Not yet confirmed on a device

- Everything above: the build is new and was published untested. In particular,
  whether every extension popup behaves inside a tunnel's context.

## 161.0.1+014 — 2026-12-07

### 白い熊 火狐

On Android, a **WireGuard tunnel per tab** and a **home page rebuilt around opening
things**: a selector for the kind of tab, the shortcuts and bookmarks as one row each,
and the history itself, filtered by what is typed. Builds +003 to +013 were steps
towards this one and were not published. The desktop product is unchanged apart from
its version; both are built from one commit and carry the same number.

**Downloads:** `shiroikuma-kako_161.0.1+014_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0.1+014_amd64.deb` for GNU/Linux desktop (amd64).

#### Android — a WireGuard tunnel per tab

- **Several profiles side by side.** A long press on the "+" of a WireGuard page of the
  tab manager picks the profile for that one tab from kojiki's list; a tap opens on the
  default profile.
- **An open tab can change its tunnel.** A tap on the "WG <profile> | " mark in the
  address bar, or the row "WireGuard tunnel" of the main menu, offers the same list,
  with "No tunnel" as its last row. Leaving every tunnel asks once.
- **Moving a tab replaces it.** The new tab is bound to the new profile, takes the old
  one's place and loads the same address; nothing a page stored travels between
  tunnels, so a site cannot tie two exits together.
- **The tab's history travels, its principals do not.** Back and forward history,
  scroll position and form contents are restored into the new tab after every
  serialized principal has been taken out of the session state — a principal carries
  the context it was made in.
- **Follows kojiki 0.5.8+065**: a profile's local proxy has its own list of apps that
  may use it. The two texts that explain a missing profile say so.

#### Android — the home page

- **The kind of tab is chosen at the top**: pills for Private, Private WG, Normal and
  WG, in the tab manager's order, Normal at every start; under a WireGuard kind, one
  pill per profile. Everything opened from the page opens in that kind — its rows, an
  address or a search typed into its address bar, a scanned QR code, an address loaded
  from the clipboard.
- **The shortcuts are one row** that scrolls sideways, in place of a grid that had to
  be expanded.
- **Bookmarks are one row under them**, and the row is one bookmark directory, "Home
  page" under the mobile bookmarks. The last tile moves a bookmark into it; a long
  press moves one to the start, left, right or the end, takes it off the row or deletes
  it. Being an ordinary directory, it can also be arranged in the bookmarks screen or
  from the desktop through the account.
- **A history section**: the latest visits, newest first, each address once, title over
  address, about one screen height of them, with "Open all".
- **The page stays in view while its address bar is edited.** Upstream's suggestion
  list is no longer laid over it and nothing is fetched while typing. The history (the
  latest 5000 visits), the bookmarks row and the shortcuts row show what matches the
  typed words; the latest searches appear as a section of their own.
- **A switch each** for the bookmarks row and the history section, in the home page
  settings.

#### Android — the 白い熊 火狐 UI

- **Switches of the settings screens** are drawn by drawables of the fork's own that
  take no tint: as tinted shapes they showed as filled pills without a dot.
- **The private-mode discs** — the badge on the tabs icon and the icon of the private
  home page — are a ring with a black fill and the mask in the ring's colour, named by
  colour roles. They showed as plain dots.

#### Not yet confirmed on a device

The switches, the private-mode discs and the QR scanner's obedience to the selector
were built after the last look at a screen. Moving a tab between two tunnels with its
history is built as described and not yet exercised with two live profiles.

## 161.0.1+002 — 2026-12-06

### 白い熊 火狐

Firefox **161.0.1** adopted for both products, and an Android version code that rises
with every build. Build +001 was the adoption itself and was not published: its version
code was the same as that of 161.0+011. Both products are built from one commit and
carry the same number.

**Downloads:** `shiroikuma-kako_161.0.1+002_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0.1+002_amd64.deb` for GNU/Linux desktop (amd64).

#### Both products — Firefox 161.0.1

- **Rebased onto `FIREFOX_161_0_1_RELEASE`.** Upstream's point release brings, among
  others: a Content Security Policy fix (`upgrade-insecure-requests` of one policy is
  now considered when another decides about `http:` addresses), zstd 1.6.0, the revert
  of a Wayland buffer change that caused visual faults under KDE, two crash fixes in
  the DOM and in graphics recording, and refreshed translations.
- **Nothing of the fork was lost in it.** The one conflict was upstream's change to the
  Adjust service, which the fork deletes; it stays deleted. The dex of the APK holds no
  Glean, Adjust, Sentry or crash-upload class, as before.

#### Android — the version code follows the version

- **Every build is now an update to the one before.** Upstream derives the version code
  from the hour of the build id, which a build of the app alone does not renew. Builds
  made within one hour therefore carried the same code — 161.0+011 and 161.0.1+001 both
  `2016200514` — and an installer that compares codes saw "already installed" where the
  names differed.
- **The code is computed from the version and the build counter**:
  `2020000000 + (major − 161) × 100000 + minor × 10000 + patch × 1000 + counter`. This
  build is `2020001002`. It rises with every build and with every adopted upstream
  version, its floor lies above every code built before, and the build fails rather
  than produce a code when a part leaves its range.

### Upstream Firefox 161.0.1

Rebased onto `FIREFOX_161_0_1_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/161.0.1/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/161.0.1/releasenotes/> (Android).

## 161.0+011 — 2026-12-06

### 白い熊 火狐

**WireGuard tabs** for the Android browser, on Firefox **161.0**: a tab bound to one
WireGuard profile of 白い熊 考直 (kojiki), beside ordinary tabs, with HTTPS-Only Mode as
the default. Builds +005 to +010 were steps on the way, measured against kojiki's trace
on the phone, and were not published. Both products are built from one commit and carry
the same number.

**Downloads:** `shiroikuma-kako_161.0+011_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0+011_amd64.deb` for GNU/Linux desktop (amd64).

#### Android — WireGuard tabs

- **What it is.** kojiki routes per app, so without help the whole browser is on a
  WireGuard profile or off it. kojiki offers a CONNECT proxy on the loopback address for
  each profile, and tells the port and the credentials by broadcast to an app that stands
  on that profile's list. A WireGuard tab is a tab whose session context is
  `kako-wg:<profile>`; a channel filter in the engine sends every request of such a tab
  through that proxy, and leaves every other tab alone. It needs kojiki 0.5.8+064 or
  later for the profile list, 0.5.8+062 for the tabs themselves.
- **Fail closed.** A request of a WireGuard tab never gets a direct connection: it waits
  up to 8 seconds for kojiki's answer, and is pointed at a dead loopback port when there
  is none or the profile is down.
- **The password is never stored.** kojiki's answer is handed to the engine as a
  preference on the default branch, which is not written to `prefs.js`, so it reaches
  neither the disk nor a backup. kojiki is asked again at every start and every return to
  the app. Only the profile's name and id are kept.
- **Two pages more in the tab manager**, in this order: Private, **Private WG**, Normal,
  **WG**, tab groups, Synced. Each lists only its own tabs, its "+" opens a tab bound to
  the chosen profile, and "close all" closes what that page lists. The tab manager opens
  on the page of the selected tab, and undoing a closed WireGuard tab stays on its page.
- **The profile is picked from kojiki's list**: UI settings → Tabs → "WireGuard profile"
  shows the profiles on whose app list the browser stands, with their state. An older
  kojiki that does not answer falls back on typing the name. The name follows a renaming
  in kojiki.
- **Marked clearly.** The address bar shows a bold "WG <profile> | " in front of the
  address; the tab strip and the tab manager mark the tab with "WG".
- **Opened from outside** by an intent with the extra `shiroikuma.kako.extra.WG_PROFILE`.
- **Everything of the tab goes through its tunnel**, each found in kojiki's trace and
  closed:
  - the app's own fetches on behalf of a tab — icons, re-requested downloads, saves from
    the context menu, shared images — carry the tab's context;
  - the connection Gecko opened ahead of every top-level load, which had no session
    context and went out directly, is no longer made for such a tab;
  - search suggestions typed in a WireGuard tab are fetched through its profile;
  - a window opened by a page stays in its opener's context;
  - link prefetch lookups are off, and WebRTC in a proxied document stays behind the
    proxy.
- **One engine line** makes the proxy's credentials travel without a password prompt:
  the proxy authorization header is sent for a proxy of type `http` too.

#### Android — fewer connections of the browser's own

- **HTTPS-Only Mode is on unless switched off**, and a failed HTTPS attempt no longer
  exempts a site for a week.
- **The captive-portal check and the network connectivity check are off.** Both contacted
  `firefox-portal-detection.com` directly — at every start and at every change of network,
  outside any tab — and the second also looked up `example.org` and `cloudflare-dns.com`.
- The signed APK counts **zero** for Glean, Adjust, Sentry and both crash-upload services.

#### Desktop

- No change of its own. The deb is rebuilt so that both products stay at one version.

#### Known limits

- A download resumed after a restart of the app is not bound to its WireGuard tab's
  profile.
- With "homepage as a new tab" off, which is the default, the "+" of a WireGuard page
  opens an empty tab rather than the home screen.

## 161.0+004 — 2026-12-02

### 白い熊 火狐

A fix release on Firefox **161.0**: the Android browser no longer dies when the account
page is opened, and the signing commands no longer state a password. Both products are
built from one commit and carry the same number.

**Downloads:** `shiroikuma-kako_161.0+004_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0+004_amd64.deb` for GNU/Linux desktop (amd64).

#### Android

- **The account page opens again.** Tapping the account row of the main menu — the way
  to the sync settings and to the tabs of other devices — force-closed 161.0+003 with
  "Required value was null". Firefox 161 split the account page into two layouts, and
  the one in use unless upstream's new account UI is switched on did not have the fork's
  "download avatar" row, which the page requires whichever layout it shows. The row is
  now declared in both.

#### Desktop

- No change of its own. The deb is rebuilt so that both products stay at one version.

#### Signing

- **The keystore's password is no longer written in the repository.** It was changed on
  2026-11-30 and is now read from a file outside the tree (`--ks-pass file:…`); the build
  skill and `CLAUDE.md` say where, and never the value. The key and the certificate are
  unchanged — this build's certificate was compared with the one of an installed
  161.0+003 — so it installs as an update over every earlier build.
- `apksigner` is given `--ks-pass` alone: with `--key-pass` pointing at the same one-line
  file it looks for the key password on a second line and stops.

## 161.0+003 — 2026-11-29

### 白い熊 火狐

An adoption, a second pass over the whole look, and a new language picker, on Firefox
**161.0**. Both products are built from one commit: the Android APK and the GNU/Linux
deb. Builds +001 and +002 were steps on the way and were not published.

**Downloads:** `shiroikuma-kako_161.0+003_arm64-v8a.apk` for Android (arm64),
`shiroikuma-kako_161.0+003_amd64.deb` for GNU/Linux desktop (amd64).

Neither product has been checked on a device or a display yet: the Android app was
compared in the code, the desktop was read and driven headless.

#### Firefox 161.0

- **Upstream.** The fork's 141 commits are rebased from `FIREFOX_160_0_1_RELEASE` onto
  `FIREFOX_161_0_RELEASE`.
- **A new tracker, removed.** Upstream added an "installation" ping: a worker that keeps
  an install counter in Google's Block Store, where it survives an uninstall, and submits
  it through Glean. The service, the worker and their tests are deleted, and Fenix no
  longer depends on the Block Store component, so neither it nor
  `play-services-auth-blockstore` reaches the APK.
- **Telemetry that came back is gone again**: the VPN menu and settings, the PDF
  signature dialog, the search widgets, the pairing link, listen-to-page, top sites. The
  signed APK counts **zero** for Glean, Adjust, Sentry, both crash-upload services and
  the Block Store.
- **The homepage stays on the theme's ground.** Upstream deleted the class that reset
  the window background, where the fork had kept it black, and draws its gradient in the
  wallpaper layer instead; the fork's guard moved there.
- **Smaller.** A palette colour upstream removed (`formDefault`) is no longer set;
  upstream's new "remove add-on" dialog goes through the fork's dialog style; the
  "shortcut limit reached" dialog and the homepage pill button are gone upstream, and the
  fork's styling of them with them.

#### App language: a new dialog and a short list, on both products

- **The dialog.** The title with a globe; 日本語, then English, as two full-width pills
  that never scroll — the current one thick, the other thin; under them one framed box
  that scrolls by itself, with "System default" first and every other language by its
  own name, as plain rows with hairlines and the current one in a thick pill; Cancel.
  Every pill and row carries a selection mark, a **flag**, the name in its own language
  with the country beneath, and the tag in a column at the right.
- **The list is short.** Android offered all 123 languages the build ships. It now lists
  日本語, English and the languages that have four fifths or more of upstream's 1858
  strings, one row per language instead of one per regional variant: 63 in all. Dropped
  as variants: en-GB, en-CA, es, es-AR, es-CL, es-MX and pt-BR (Portuguese is
  Portugal's); Chinese keeps simplified and traditional. Firefox's own Settings →
  Language shows the same list. The translations stay in the package, and a language
  chosen earlier that is no longer listed stays in force and is shown as the current row.
- **Written once.** `tools/kako/gen_languages.py` holds the table, measures each language
  against upstream's strings itself, and refuses to write when the two disagree.
- **Flags** are bundled images from Noto Color Emoji, 46 and a globe, never emoji text.
  A language declared without a country shows its likely country's flag, country line
  and tag (`cs` reads `cs-CZ`, "Česko"); Esperanto and Interlingua get the globe.
- **Desktop** has the same dialog. Its package carries Japanese and English, so the box
  holds "System default" alone.

#### Android: the theme, applied in full again

- **121 colour roles** (were 118). New: ground, frame and text of the long-press hint.
- **Toasts are ours.** They were drawn by the system. A drop-in for `Toast.makeText`
  hands every toast to the fork, which gives it a framed panel in the toast roles while
  the app is in front. All 23 files that raise a toast use it;
  `tools/kako/apply_toasts.py` redoes that after an adoption.
- **The long-press hint is ours** (Android 11 and later). The platform's tooltip takes
  its colours from attributes no theme reaches; the hint is taken off every view that
  carries one and shown as a small panel in its own roles. A view with a long-press
  action of its own shows no hint.
- **Nine swatches that coloured nothing now colour something**: tab titles and the tab
  close button, the address text, its hint and the loading bar, a sheet's handle, the
  top bar's back arrow, and headings. The floating buttons read their own roles.
- **Check boxes, radio buttons and sliders in Compose screens** read their roles instead
  of the Material scheme.
- **Dialogs that lost the theme get it back.** Ten dialogs name one of upstream's full
  themes, which put upstream's colours on top of ours — collections, shortcuts, share,
  the QR code, tab groups, sign-out and others. The overlay is laid back over them as
  their first view is created.
- **No menu row without an icon.** A row whose name tells no icon gets a plain mark.
- **Details.** The view snackbar has its frame; row icons follow a font change and sit
  beside the first line of a label that wraps, headings included; the seven section-icon
  colours have a sub-heading of their own.

#### Desktop: the theme, applied in full again

- **148 colour roles in 19 sections** (were 129 in 17).
- **Every menu row has an icon.** Upstream draws one on 6 of the 122 rows of the page
  menu and 10 of the 78 of the app menu. Every action row of a context menu, a menubar
  popup and a panel now has one, in one column, coloured by what the row does.
- **Checkable menu rows are switches**: a plain row with the outlined switch, drawn by
  the fork instead of GTK; a radio row is a ring. A row that opens a page or a dialog
  ends in ›, not only one that opens a submenu.
- **More buttons are pills**: address-bar result buttons, text-only buttons, the box
  links of Settings, input buttons and the file chooser button. A dialog whose default
  is Cancel shows one thick pill, not two, and a stock confirmation that deletes
  confirms with the red pill.
- **Export / Import** on the UI page: the master switch, every stored colour, section
  order and fold state, as one JSON file.
- **A colour picker of our own** replaces GTK's colour chooser on every swatch.
- **Developer Tools and the PDF viewer's toolbar** take their colours from roles, in a
  section of their own. The reader view's page keeps its reading colours.
- **A long press on the menu button (☰) opens the 白い熊 火狐 UI page.** A normal click
  opens the menu when the button is released.
- **Fixed: the fork's styles could reach web content.** The sheets matched every
  `about:` document, which includes the blank frames web pages create; they leave those
  out now.
- **Not themed:** GTK's file picker and the system print dialog. In the Developer Tools
  only the standalone push button is a pill.

#### Japanese

- Every string added has its Japanese in the same change. Android: 132 and 136 keys in
  the two string files, equal in both languages. Desktop: 236 Fluent ids in each
  language, the same set.

### Upstream Firefox 161.0

Rebased onto `FIREFOX_161_0_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/161.0/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/161.0/releasenotes/> (Android).

## 160.0.1+004 — 2026-11-24

### 白い熊 火狐

An adoption and a rebuild of the look, on Firefox **160.0.1** — three upstream cycles
after 157.0. Both products are built from one commit: the Android APK and the GNU/Linux
deb. Builds +001 to +003 were steps on the way and were not published.

#### Firefox 160.0.1

- **Upstream.** The fork's 135 commits are rebased from `FIREFOX_157_0_RELEASE` onto
  `FIREFOX_160_0_1_RELEASE`.
- **Telemetry that came back is gone again.** Three cycles added Glean call sites in
  files the fork had never patched: listen-to-page, the privacy report notification, tab
  groups, the reload cover, power saving mode, collections migration, the VPN menu item,
  Lens, the search widgets, the onboarding completion migration, the address bar, and two
  in the vendored application-services Nimbus. The signed APK counts **zero** for Glean,
  Adjust, Sentry and both crash-upload services.
- **The megazord links `mozglue` again — on purpose.** Up to 157 `libmegazord.so` had to
  be kept free of Gecko's allocator, or the app force-closed when `places.sqlite` was
  opened. Upstream has since removed the cause (bug 2035575) and requires the link in its
  own build check. The fork's old "must not list `libmozglue.so`" check is retired.
- **Toolchain.** 160 builds only with NDK r30 and cmdline-tools 23.0.
- **The fork's own code on new APIs.** The backup reads and writes credit card numbers
  through the storage's new plain-text interface (the archive format is unchanged); site
  permissions are read with the scope the storage now asks for; the long-press that opens
  an extension's manifest popup works on upstream's rewritten extensions menu.
- **Dropped as redundant.** Upstream fixed the lost signed-in state after a failed
  profile fetch itself, so the fork's patch for it is gone.

#### Android: every colour a role, every button a pill

- **118 colour roles in 15 sections** replace the 18 shared colours. Each kind of thing
  has its own: a button's label, frame and ground; the main button; a deleting button; a
  dialog's ground, frame, title and text; a switch's outline and dot, on and off; check
  boxes, radio buttons and sliders; menu ground, row frame, label, divider and seven icon
  colours; list text, dividers and cards; text fields; toolbar; tabs; system bars;
  toasts; and the entries of the colour scheme that upstream's screens read directly.
  Pure black and pure yellow are the defaults of the two primaries and are written once.
- **Settings screens follow the colours too.** Until now the View-based screens wore a
  fixed overlay that no setting could reach. Upstream's layouts stay untouched; the
  overlay names roles, and the stored colours are laid over them when the app runs
  (Android 11 and later; below it the defaults show).
- **Buttons** are outlined pills everywhere: 3 dp and bold for the main action of a
  block, 1.25 dp otherwise, red on frame and label for one that deletes. Nothing is
  filled, and no bare-text button is left — dialog buttons included.
- **Switches** are an outlined track with a solid dot, right and bright when on, left and
  dim when off. Check boxes and radio buttons stay marks.
- **Menus.** Dropdowns, toolbar popups, the long-press context menu and the main menu
  draw each action as a full-width pill with its icon inside, coloured by what the row
  does; a › where the row opens something; the outlined switch on toggle rows; a clear
  line between groups. In the main menu this replaces the grouped cards.
- **Dialogs** are framed and take their ground, title and text from their own roles.
- **Settings rows** get an icon, coloured by what the row does.

#### Android: the 白い熊 火狐 UI page rebuilt

- A thick pill on top opens the browser's own settings.
- **An index of chips**, one per section, each as wide as its label and carrying the
  section's icon. A tap unfolds the section and scrolls to it. A long-press drags the
  chip; the chips reorder under the finger and the sections follow.
- **Every section folds**, and all are folded on a fresh install. Order and fold state
  are remembered and travel in the export.
- **Section icons in seven colours by meaning** — yellow for the base, green for
  controls, light blue for words, heavy blue for the frame, orange for what reaches out,
  red for warning, rose for a brief flash — the same icon and colour on heading and chip.
- **App language** is the first section: one pill, "Language: …", opening a list with the
  system default first and every shipped language in its own language. It sets the same
  value as Firefox's own picker in Settings.
- Rows that do something are pills that hug their label, with the explanation beneath;
  rows with a switch, a swatch or a slider stay plain. Every row has an icon as tall as
  its label; explained rows have a bold label and a thin rule down the left.
- **Maintenance**: Reset section order, Reset all colours, Reset everything.

#### Desktop: roles, a UI page, Japanese

- **129 colour roles in 16 sections**, stored as preferences. They reach the toolbar,
  tabs, URL bar, panels, sidebar, dialogs, menus, in-content pages and New Tab. Web pages
  never see them. Two rules of the old dialog stylesheet that did reach web pages are
  scoped to the browser's own documents now.
- **Pills and switches** in the browser's own documents: push buttons outlined, the
  accepting one thick and bold, deleting ones red; toggles as the outlined switch; menu
  rows, the app menu and panel lists as full-width pills.
- **A 白い熊 火狐 UI page**, from the app menu or a pill at the top of Settings: the same
  chip index and folding sections as on Android, a swatch and a reset for every role,
  App language first, Reset section order and Reset all colours.
- **English and Japanese.** The package carries Mozilla's Japanese translation and follows
  the system's language.
- A master switch returns the browser to Firefox's own look.

#### Japanese

Every string the fork adds now exists in English and Japanese, on both products: 131
strings and 133 colour-role labels on Android, 177 on the desktop. On Android the fork's
strings had been marked untranslatable, most holding Japanese in the default file and
about a third English only.

#### Known limits

- Neither product's new look had been checked on a screen when this was published; the
  code was reviewed against the rules and the desktop exercised headless.
- A few menu rows on Android keep an empty icon column; desktop menu rows that have no
  icon upstream are not given one.
- Dialogs that re-apply upstream's own theme (share, create collection, QR code) keep
  upstream's colours.
- The desktop roles are preferences and are not part of an export.

#### Checked on the shipped files

On the signed APK: all five tracker signatures count **zero** in the dex, the packaged
`libmegazord.so` carries the 156+ UniFFI checksum symbol, and the English and Japanese
key sets are equal. On the deb: `res/multilocale.txt` lists `ja,en-US`; started headless
in a Japanese locale the application locale is `ja`, the fork's strings resolve in
Japanese in the browser window, and the UI page's first chip is “アプリの言語”. Both files
carry `160.0.1+004`.

### Upstream Firefox 160.0.1

Rebased onto `FIREFOX_160_0_1_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/160.0.1/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/160.0.1/releasenotes/> (Android).

## 157.0+004 — 2026-10-31

### 白い熊 火狐

A feature build on Firefox **157.0**, mainly for Android. The desktop deb is rebuilt
from the same commit so both products keep one version; the only change there is the
browser marker below.

#### A long-press in the menu opens an extension's popup

- **What changed.** In the main menu's extensions list, a tap on an extension still does
  what it always did. A **long-press** now opens the popup page the extension's manifest
  declares (`default_popup`), in the normal extension-popup view, with a haptic tick.
- **Why.** An extension can take over the tap: it clears its popup at runtime with
  `browserAction.setPopup({popup: ""})` and handles `onClicked` itself. 白い熊 Stylus
  2.4.10.97 does this, so a tap toggles every style off and on. Fenix offered nothing but
  the tap, so the menu of an extension like that could not be reached at all. The
  long-press always opens the popup from the manifest, even after `setPopup` has cleared
  it, so the menu stays one gesture away.
- **Any extension.** Nothing is tied to one add-on. The long-press grants the extension
  access to the current tab the same way a tap does, and it does not fire `onClicked`. An
  extension whose manifest has no popup gets exactly what a tap would do. So do a
  disabled or hidden action and a page action.
- **Why not `browserAction.openPopup()`.** It does not work in Fenix (bug 1817809) and
  needs a user gesture. Instead the long-press goes through GeckoView, android-components
  and the Fenix menu, and the page opens the same way a tap opens a popup.

#### Extensions can tell they run in 白い熊 火狐

`browser.runtime.getBrowserInfo()` now also returns `fork: "shiroikuma-kako"`, on both
products. Stock Firefox leaves the field undefined. An extension published for stock
Firefox too can check it, and take the tap for itself only where the long-press keeps its
menu reachable.

#### Checked on the shipped files

On the signed APK: all five tracker signatures (Glean, Adjust, Sentry and both lib-crash
upload services) count **zero** in the dex, and the packaged `libmegazord.so` does not
link `libmozglue.so`. The new code is in the dex, and the JavaScript side and the
`getBrowserInfo` marker are in the APK's `omni.ja`. Both files carry `157.0+004`.

#### Downloads

- `shiroikuma-kako_157.0+004_amd64.deb` — GNU/Linux desktop (amd64).
- `shiroikuma-kako_157.0+004_arm64-v8a.apk` — Android (arm64-v8a).

## 157.0+003 — 2026-10-19

### 白い熊 火狐

A fix build on Firefox **157.0**, for the desktop browser. The Android APK is rebuilt from
the same commit so that both products keep one version; its code is unchanged.

#### Tabs no longer crash on WebAssembly after a crash-reporter restart

- **The symptom.** After the desktop browser had crashed once and been brought back with
  the crash reporter's “Restart” button, map sites and other WebAssembly-heavy pages —
  mapy.com among them — died with “Gah. Your tab just crashed.” every time, and the crash
  reporter never offered a report for those tabs.
- **The cause.** On GNU/Linux the crash reporter is launched from inside the crash handler,
  where every signal is blocked, and that blocked set survives into the program it starts.
  Its “Restart” therefore handed the blocked set to the new browser and to every tab
  process. WebAssembly relies on catching SIGILL and SIGSEGV — its loops briefly pause that
  way whenever the engine needs them to — and a signal that is blocked when it is raised
  is not caught at all: the system kills the process outright, before any crash report
  can be written.
- **The fix.** Every 白い熊 火狐 process now starts by clearing any inherited blocked
  signals, whoever launched it. A browser started from the desktop menu already began
  that way, so nothing changes there.
- **Checked** by starting the browser with every signal blocked: under 157.0+002 the
  processes kept the blocked set; under 157.0+003 the parent and all eleven child
  processes start with none.

#### Checked on the shipped files

On the signed APK: all five tracker signatures (Glean, Adjust, Sentry and both lib-crash
upload services) count **zero** in the dex, and the packaged `libmegazord.so` does not
link `libmozglue.so`. Both files carry `157.0+003`.

#### Downloads

- `shiroikuma-kako_157.0+003_amd64.deb` — GNU/Linux desktop (amd64).
- `shiroikuma-kako_157.0+003_arm64-v8a.apk` — Android (arm64-v8a).

## 157.0+002 — 2026-10-03

### 白い熊 火狐

A fix build on Firefox **157.0**, for the account button on the Android toolbar. The
desktop deb is rebuilt from the same commit so that both products keep one version; its
code is unchanged.

#### Your avatar on the toolbar, reliably

- **The avatar is retried until it arrives.** The button fetched your Mozilla-account
  picture exactly once, when the account appeared at start-up. If the network was not up
  yet — a phone just woken, Wi-Fi still connecting — that one fetch failed and the button
  wore the generic person glyph for the rest of the session, while Sync itself carried on
  working. It now tries again after 10 s, 30 s, 1 min and 2 min, then every 5 min for as
  long as the picture is missing, and every finished sync — proof the network is back —
  tries at once.
- **Changing the toolbar icon size no longer loses it.** The picture was kept per display
  size, so moving the 白い熊 火狐 UI icon-size slider looked up a size nobody had fetched and
  fell back to the glyph until the next restart. One copy is now kept per picture, at the
  slider's largest size, and every size is scaled from it.
- **New: “アバター画像をダウンロード” in Account settings**, under “Sync now”. It
  downloads the picture from the server, skipping the HTTP cache — so a picture you have
  just changed on your account is picked up — and reports whether it worked. The row
  wears the picture once it is in, and the toolbar button switches to it straight away.

#### Checked on the shipped files

On the signed APK: all five tracker signatures (Glean, Adjust, Sentry and both lib-crash
upload services) count **zero** in the dex, and the packaged `libmegazord.so` does not
link `libmozglue.so`. The deb is built from the same commit and carries `157.0+002`.

## 157.0+001 — 2026-10-03

### 白い熊 火狐

The base moves to Firefox **157.0** (`FIREFOX_157_0_RELEASE`), a major release: 3,393
upstream commits, Kotlin 2.4.20, a merge-day clobber and a reworked Nimbus manifest. Both
products are rebuilt from clean object directories and carry the same version. All 127
fork commits replay; seven needed hand resolution, and none of the fork's features had to
give way.

#### Where 157 met the fork

- **The menu's default-browser banner moved into android-components.** Fenix's own
  `MenuBanner` became a thin wrapper around a shared composable, which would have taken
  the fork's traced outline with it. The shared banner gains an optional `border`, and
  Fenix passes the 白い熊 menu-border colour into it — so the banner keeps its outline and
  stays settable from the 白い熊 火狐 UI page, without reviving the old Fenix-side copy.
- **The desktop privacy pane** gained a settings-redesign pref beside the fork's
  "let extensions run on Mozilla's own sites" switch; both are registered, since a missing
  registration aborts the whole pane.
- **Upstream changed Adjust's metrics service; the fork keeps it deleted.**
- **New telemetry in a dozen places** — IP protection, PDF signing, the tab manager, the
  search middleware, the debug drawer — met the Glean removal. Upstream's real code beside
  it is kept (PDF signature insertion via `addSignatureToPdf`, the new data-limit
  snackbar, the listen-to-page and IP-protection stores) and only the metric calls go.
  Two more calls arrived in files the fork had never touched, `SyncAuth.useEmailProblem`
  when reconnecting Sync from the share sheet and `AppTheme.oledThemeSelected` in the
  theme settings; both are stripped.
- **Startup moved from `GlobalScope` to an application scope.** The fork's deferred
  install of restored add-ons now launches on that scope like its neighbours.
- **application-services' error component** reorganised its build script; the in-tree,
  Glean-free app-services build is unchanged in effect.

#### Checked on the shipped files

On the signed APK: all five tracker signatures (Glean, Adjust, Sentry and both lib-crash
upload services) count **zero** in the dex. The packaged `libmegazord.so` links NSS plus
liblog/libm/libdl/libc and **no `libmozglue.so`**, and carries the 156+-only
`reset_last_sync` UniFFI checksum symbol, so the library matches the in-tree bindings
rather than a stale published one. The deb is built from the same commit and reports
Gecko 157.0.

### Upstream Firefox 157.0

#### What 157 brings

**Desktop.** Mozilla calls it the biggest visual refresh in years: modernised toolbars,
sidebar and menus on an updated design system, new built-in light and dark themes, and a
**compact mode** that tightens toolbar and tab spacing for small screens and split
layouts. The updated sidebar is now on for everyone (the old one can be restored in
settings), and the vertical-tabs sidebar comes back in fullscreen. Dialogs and form
controls follow the page's light or dark scheme. **Tab** from the page now lands straight
in the address-bar text field instead of on the search-engine button. Amazon leaves the
default search engines. The site-information panel warns when TLS keys are being
recorded. WebRTC gains hardware AV1 decoding and stops mis-rotating video from phones and
tablets; repeated playback-rate changes keep audio and video in sync. For the web
platform: `at-rule()` in `@supports` and `overscroll-behavior: chain`.

**Android.** Tapping the search field on the home screen offers **recent searches**.
Download entries can be **swiped away**. History is grouped by exact date. Mozilla's free
VPN reaches over 200 regions, and a crash when tapping its location row while the VPN was
unavailable is fixed.

Both carry Mozilla's security fixes for this cycle — see the advisory for Firefox 157.

## 156.0.1+001 — 2026-09-27

### 白い熊 火狐

The base moves to Firefox **156.0.1** (`FIREFOX_156_0_1_RELEASE`), a point release on the
156 branch. Both products are rebuilt on it and carry the same version. Thirty upstream
commits, over half of them translations; the fork's own change this cycle is the
retirement of a build step that had quietly stopped doing anything.

#### Upstream narrowed Sentry; the fork still has none

The one merge collision was Bug 2071475, *Disable secondary sentry data sources in
Fenix*, which reworks the very `SentryService` block this fork deletes outright. Upstream
tightening what a reporter sends changes nothing when the reporter is not in the APK, so
the deletion stands. Nothing else in 156.0.1 reaches it: `app/build.gradle` keeps only a
stale comment header, and the `crash-sentry` component is in no dependency graph the app
touches — Fenix asks for `:components:lib-crash` alone. All five tracker signatures still
count zero in the dex, and neither crash-upload service appears in the manifest.

#### The megazord staging step is retired

`tools/kako/stage-megazord.sh` had been documented as a mandatory step between
`./mach build` and the gradle assemble since the zero-trackers work in 155.0.1. It was
doing nothing. It wrote Mozilla's published megazord to
`dist/geckoview/lib/arm64-v8a/`, a path gradle does not read and which does not even
survive the gradle run; what ships comes from `dist/geckoview/appservices/lib/arm64-v8a/`,
which the in-tree build now produces **self-contained** — the library inside this
release's APK lists NSS plus liblog/libm/libdl/libc, and no `libmozglue.so`.

Which is the good outcome, because had the script's copy actually landed it would have
caused the failure it was written to prevent, from the opposite direction. The cached
artifact is `full-megazord-155.0`, and upstream renamed four UniFFI interfaces between
155.0.1 and 156.0.1 — `autofill`, `logins`, `tabs` and `webext-storage`, where
`set_last_sync` became `reset_last_sync`, `apply()` took a timestamp, and
`prepare_for_sync` became `set_clients`. UniFFI verifies a checksum symbol per method as
each namespace's bindings load, so a 155.0 library under 156.0.1 bindings would break
saved logins, autofill, synced tabs and extension storage on first use. The script's
guard only ever looked for a mozglue link, which cannot see a version skew at all.

The hazard it existed for is unchanged and still documented: a megazord linking mozglue
frees JNA's bionic allocations through mozjemalloc and segfaults in `arena_dalloc` the
moment `places.sqlite` opens, as 155.0.1+008, +011 and +014 did. It is now guarded by
inspecting the library that actually ships — `readelf -d` for the mozglue link, `nm -D`
for an in-tree symbol name — rather than by performing a copy and trusting it. If a
future upstream change puts mozglue back, the fix is to stage a published megazord of the
*matching* version, never an older one.

#### Verified, not scanned

The Android build was launched on the phone after 白い熊 installed it: zero crash
notifications after startup and again after a page load, the same pid across both
samples, GPU, crash-helper and **two tab content processes** alive, and nothing in a
logcat sweep for UniFFI, checksum, megazord, `UnsatisfiedLinkError`, `SIGSEGV`,
`arena_dalloc` or tombstones. The page load matters because it is what opens
`places.sqlite`, which is the path that force-closed three builds during the 155.0.1
cycle.

### Upstream Firefox 156.0.1

#### What the point release brings

Mostly repairs, and the kind that only show up when you hit them. **Alerts and confirms
raised from an extension's popup or sidebar appear again** instead of being swallowed —
the sort of bug that makes an add-on look broken rather than the browser. **Picking a
download location no longer crashes** when the system file picker is missing.
Onboarding's marketing card gets its link text back. A link's `:active` target is no
longer overridden on mousedown, so pressed links highlight the element you actually
pressed.

Accessibility gets a genuine round: **XUL tables expose their table properties on
macOS**, XUL elements with table roles go through `CachedTableAccessible`, IA2 text
interfaces are no longer claimed for plain XUL boxes, and a crash is gone where a
`PDocAccessible` arrived for a `WindowGlobal` that had already stopped being current.
Underneath, the quota manager now re-validates its `OriginInfo` after reacquiring a lock,
geolocation reuses a pending MLS fallback rather than starting a second one, and font
fallback clears its last entry properly when a face fits and then does not. macOS 27
gains its own feature check and stops shrinking-then-re-expanding a window on a
title-bar double click. Sardinian gets Wikipedia search. Translations are imported from
beta for both products.

No security advisory is named in this point release's commits — it is a fix-and-
translation roll-up, not a chemspill.

## 156.0+001 — 2026-09-16

### 白い熊 火狐

The base moves to Firefox **156.0** (`FIREFOX_156_0_RELEASE`), a major release on from
155.0.1. Both products are rebuilt on it and carry the same version. The fork adds
nothing of its own this time; what follows is what the new base brings, and what it cost
the patches sitting on top of it.

#### The share sheet is Android 14's, and this phone is not

Upstream's new native share menu replaced what had been a **channel** gate with a
**platform** one: `Build.VERSION.SDK_INT >= UPSIDE_DOWN_CAKE`. This fork's defining patch
opens Nightly-only *channel* gates on release — it has never forced a capability gate, and
forcing this one would put a switch in secret settings for an API the phone underneath it
does not have. So the gate stands as upstream wrote it. In the same screen,
`pref_key_tab_groups` is simply gone: tab groups shipped, so the flag the fork had flipped
went with them.

#### An upstream reformat, not a collision

156 reformatted Kotlin across Fenix and android-components — `x = Foo(` became
`x =\n    Foo(`, trailing commas came out — which meant nearly every fork patch landed on
text that had been rewritten around it. Roughly two hundred conflicts, and almost none of
them a real disagreement. Every one was resolved by keeping **upstream's new shape** and
re-applying the fork's change into it, rather than taking the fork's side wholesale: the
tree stays in upstream's style instead of dragging 155's formatting forward for good.
Worth stating plainly because it is invisible in the result — of the 546 files the fork
patched at 155, only two are no longer touched, both because upstream itself deleted the
telemetry the fork was there to remove.

#### Zero trackers, derived again rather than replayed

An upstream adoption brings all of it back, and 156 brought more than it took. The Adjust
sources returned, lib-crash's two upload services returned, Glean's call sites returned —
and on top of that **`PdfToolsIntegration` and `LensSearchActivity` are new files in 156
that record from their first line**, while `HomeActivity`, `TabStrip`, the deep-link
processor, the home tracking-protection pill, the tab manager, the IP-protection locations
screen and the history-metadata controller each grew call sites this fork had never seen.
All removed, along with the `*_TELEMETRY_SOURCE` constants left behind with nothing to
name. `SyncTelemetry` had reappeared in a second place in `FxaDeviceConstellation`, and the
nimbus messaging pair still imported a generated `GleanMetrics` that stops existing the
moment the Glean plugin leaves that module.

Two deep links — `protections_dashboard` and `privacy_report` — did nothing in 156 *but*
record, so they are now explicit no-ops: the links stay recognised and silently succeed
instead of falling through to nothing.

**Verified on the built APK, not in the source.** All five tracker signatures — Glean,
Adjust, Sentry, and lib-crash's `SendCrashReportService` and `SendCrashTelemetryService` —
count zero in the dex, and the manifest registers neither service. That distinction earned
itself: a source sweep looked clean, and the compiler then found eight telemetry call sites
still standing, because a grep only ever answers the signature it was given and these were
sites the fork had never had reason to grep for.

#### One real API change

`Client.bitmapForUrl` now takes `targetWidth` and `targetHeight` and decodes at that size.
The fork's account-avatar prefetch — the toolbar's one-tap sync button — passes the icon
size for both, which is better than it was: the decode no longer produces a full-size bitmap
only to scale it down afterwards.

Also collapsed on the way through: the fork's own Glean commit had been deleting the whole
`TabsTray(...)` composable — `TabsTray` is both a metrics category and the tab manager's
Compose function — with a later commit putting it back. Both halves are gone now, so the
tab manager cannot ship broken even for a single commit.

### Upstream Firefox 156.0

#### What the major release brings

On Android the headline is a **built-in VPN** — 50 GB of protected browsing a month, in
select countries on a progressive rollout — alongside **media notifications that can
actually seek**: skip forward and back, and scrub the timeline, without returning to the
tab. **Media playback keeps its place from the notification shade, which is where you use
it.** Android 14 and above also get the **native Android share menu**, carrying Firefox's
own entries (Send tab to device, QR scanning) into the system sheet. Two fixes worth
naming: picking a file from an Android file provider no longer crashes the browser, and
date pickers respect a minimum date when a maximum is set too.

On the desktop the **built-in PDF viewer starts up to 45% faster**, and large JPEGs scaled
to fit a page cost less memory and CPU. The fixes land in ordinary places: dragging an
image inside a rich-text editor no longer replaces your content with stray text, dragging
a bookmark folder no longer scatters what was inside it, the find bar comes back after
reversing panes in Split View, high-sample-rate FLAC inside MP4 plays (Bilibili and
friends), and Picture-in-Picture subtitles show when switched on after the window is
already open. Sites load again with DNS over HTTPS enabled against a resolver without
HTTPS support, and connectivity returns for anyone running the built-in VPN. Security
fixes on both products, as always.

## 155.0.1+036 — 2026-09-10

### 白い熊 火狐

The base stays at Firefox **155.0.1** (`FIREFOX_155_0_1_RELEASE`). One subject, taken
apart properly this time: **a backup that actually reproduces the browser on another
phone** — every setting, the extensions themselves, and the gigabytes of data inside
them. Archive format **3**, nineteen categories.

The previous release's backup was 229.5 kB of a 2.78 GB profile and finished in 6.8
seconds. Nothing about that was slow; it was empty.

#### Settings: the file nobody had looked in

**Fenix keeps its settings in two preference files, not one.** `Settings` reads
`fenix_preferences`, but only one settings screen in Fenix points `preferenceManager`
at it — every other screen leaves the AndroidX default in place, so each switch also
persists to `<package>_preferences`, and a handful of settings live *only* there
(external download manager, automatic download clean-up, the what's-new state).
Measured on the phone: **82 keys in the file that was backed up, 112 in the one that
was not.**

`Cat.APP_SETTINGS` now sweeps **every** file in `shared_prefs/` behind a deny-list,
so the file upstream adds next cycle travels without anyone noticing it exists. That
picked up the app language and the reader-view settings on the way past.

Three kinds of file are never swept, and the reasons are not cosmetic:

- `*_kp_pre_m` / `*_kp_post_m` hold the key to the logins and autofill databases
  (plaintext on the release channel), and `loginsCrypto` / `autofillCrypto` hold the
  canary encrypted under it. The entries themselves travel and are re-encrypted under
  the new phone's key; a restored canary then fails to decrypt and the whole store is
  treated as unreadable.
- `kako_automation` holds this app's automation token — restoring another phone's
  breaks the pairing 応用管理 already has, and exporting it puts the token in the
  archive.
- Migration stamps (`pref_search_migrated`, `logins_undecryptable_cleaned`) tell the
  new phone that work it has never done is already done.

#### Seven more categories

| Category | Where it actually lives |
| --- | --- |
| `about:config` preferences | Gecko's `prefs.js`, inside the salted profile directory |
| Custom search engines | `filesDir/search-engines/<base64 id>.xml` — files, not preferences |
| Pinned shortcuts | a Room database |
| Site permissions | a Room database (read through `OnDiskSitePermissionsStorage`, never the Gecko-backed one, whose `all()` waits on a runtime a headless backup may never start) |
| Never-save-a-password sites | a Room database |
| Tab collections | a Room database |
| Extension settings and databases | the Gecko profile — see below |

`prefs.js` is mostly *not* settings: of 52 user-branch preferences on the phone, four
were real choices and the rest were GPU capability caches, blocklist stamps and
per-extension migration flags. The deny-list drops names that state a *time* or a
*schema*, never a fragment like "cache", which would take `browser.cache.disk.enable`
with it.

#### The extensions, and the 2 GB inside them

The archive recorded *which* add-ons were installed and left the restore to
re-download each one from AMO — so it needed the network, needed AMO to answer,
needed every add-on to still be listed, and could only ever return whatever version
AMO offers today. **The XPIs themselves now travel**, and the restore installs from
the file: the exact builds that were backed up, with no network in the path.

Their storage travels too, split so a routine backup can leave the bulk out:

- **Extension settings** — each add-on's own options (`storage.local`).
- **Extension databases** — everything in `indexedDB`. On this phone that is one
  1.94 GiB SQLite file of yomitan dictionaries.

Both live under `storage/default`, and `^userContextId=4294967295` is the only thing
separating them — `storage.local` is opened with an ordinary storage principal,
merely isolated into a reserved user context.

**The `moz-extension` UUID is the whole problem.** Gecko mints one per add-on per
profile, and the storage directories are named with it, so restored storage belongs
to nobody unless the add-on comes up under the UUID it was backed up with. That
cannot be arranged after the fact: an add-on whose UUID is changed once Gecko has
installed and registered it stays listed and enabled while serving none of its own
resources.

So the install moves out of the import. A restore stages the XPIs, the storage and
the map and installs nothing; at the next start, engine still down and add-ons still
absent, the storage is moved into the profile and the archive's UUIDs are written
into `prefs.js`; Gecko then adopts them as it installs each add-on. Verified after a
clean restore: **all thirteen map entries matched the source phone byte for byte**,
built-in add-ons included.

An id that already has an XPI in the profile is never seeded, at any moment. On a
phone that already has the add-ons their UUIDs stand and the storage does not travel
— the honest outcome, and the only one that cannot break a working browser.

#### A restored add-on approves itself

Restoring used to queue Fenix's own dialogs in front of the browser, one pair per
add-on ("Add Text Reflow WE", then "Tranquility Reader was added"). Those permissions
were granted on the phone the backup came from and the archive records them, so the
restore now answers for its own add-ons and draws nothing. An add-on added by hand
prompts exactly as before.

It also no longer answers prompts that are not its own. The store's prompt flow
carries every prompt in the app, and confirming one raised by hand completed the
`GeckoResult` the user's own dialog was about to complete — `IllegalStateException:
result is already complete`, on the main thread, taking the browser with it.
`WebExtensionPromptFeature` is guarded as well, because "the two can no longer
collide" is a weaker promise than "a collision cannot crash".

#### The import stops holding the archive

It took a `ByteArray` and exploded every entry into a map, and the automation service
spooled the descriptor to a cache file first — fine for a bookmark tree, an instant
OOM at 2.7 GB, wanting another 2.7 GB of cache besides. Now it is one streaming pass:
small entries collected, bulk entries written straight to staging, the descriptor
itself as the input. The 512 MB archive cap is gone and the import deadline is 45
minutes, because gigabytes of IndexedDB are minutes of pure I/O and a restore that
works but is declared timed out is the worst of both.

Every bulk entry is named for the category that owns it, so a consumer totting up a
category's size finds the data rather than the index — 応用管理 reported "Extension
databases — 40 bytes" over 1.89 GiB that were all present, because the only entry
whose name mentioned that category was its 40-byte side-car.

#### Fixes

- **A restore no longer silently loses what it just unpacked.** The staging tree was
  deleted unconditionally while each move was caught separately, so any failure to
  write the destination threw away everything. It is deleted only when every file
  moved; a failure now costs disk and a retry on the next start.
- **The Gecko profile is found, not guessed.** It was "the newest subdirectory of
  `mozilla/`", which is `Crash Reports` or `Pending Pings` as easily as the profile.
- **An export waits for the engine before listing extensions.** A headless backup
  sampled the store before it was filled and recorded an empty list — which is not a
  failed backup but a successful backup of no extensions.
- **The search-engine choice survives the force-stop.** It was restored with
  `apply()` into a third preferences file that the import's flush did not name, and
  the caller's `SIGKILL` took it every time. Every preferences file is flushed now.
- **Never `setLevel` mid-archive.** Writing the bulk entries at a different
  compression level corrupted the deflate stream: sizes and CRCs stayed correct, so
  the central directory looked perfect and `ZipFile` was happy, but `ZipInputStream`
  — the import's own reader — answered `invalid block type`. The archive could not
  have been restored. Found because the 辞書 fork insisted on running both readers.

#### Packaging

- The desktop `.deb` and the Android APK ship at this same version, as always.

## 155.0.1+020 — 2026-09-09

### 白い熊 火狐

The base stays at Firefox **155.0.1** (`FIREFOX_155_0_1_RELEASE`). Two things, both
found by actually restoring a backup and watching what came back: **the app-data
backup now covers what it always claimed to**, and **the last two trackers are gone**.

#### The backup covers your session at last

`KakoExim` read exactly two preference files — the fork's own and Fenix's — and four
of the things you would most expect a browser backup to hold are in neither of them:

| What | Where it actually lives |
| --- | --- |
| Open tabs | the browser-state snapshot in the app's `files/` directory |
| Browsing history | places storage |
| The search engine you chose | `mozac_feature_search_metadata`, an android-components preference file of its own |
| Firefox Account sign-in | `fxaAppState` |

So none of them was ever exported — while `app_settings.json` carried
`pref_key_open_tabs_count = 6` and `pref_key_fxa_signed_in = true`. A restore put the
*labels* back over state the archive did not contain, which is exactly why a restore
looked like it had run and done nothing: same theme, same bookmarks, no tabs, signed
out, and the search engine back to Google when the choice had been DuckDuckGo all
along, sitting in a file nothing read.

Four categories are added and the archive format goes to **2**. A v1 archive still
imports — it simply carries none of the four — so `min_format_readable` stays 1.
Verified against a live export: five tabs with the selected one marked, 5,000 visits,
`ddg`/DuckDuckGo, and the account state.

Two limits are inherent rather than oversights, and both are documented at the call
sites:

- **Visit timestamps do not survive.** The history store has no timestamped write —
  `recordVisit` stamps now — so a restored history is dated to the restore. The URLs,
  titles and the fact of each visit travel, and frecency rebuilds from there.
- **Per-tab engine state does not travel.** Scroll offsets, form contents and per-tab
  session history are the engine's own opaque blob; it does not serialise to JSON and
  means nothing in another profile. Restored tabs come back unloaded.

The account category carries the **refresh token**. In an unencrypted backup that is a
plain ZIP anything can read and sign in with — a deliberate choice, made knowing that,
so encrypt where these are stored.

#### A restore that goes quiet now says why

The same investigation started from a companion app reporting `App-supplied data
restore failed: silent 10m · heard 0 progress, 0 replies`. The job was accepted and
the import genuinely ran; it was simply mute and, sometimes, very slow.

`KakoAddons.restore` decided which extensions were missing by reading the browser
store's extension map — which a headless import reaches *before* the engine has
published anything into it. Measured on the phone: the engine published the installed
set 280–760 ms after the service started, and the import had already decided. So it
treated all seven installed extensions as absent and re-fetched every one of them from
AMO, over the copy already on disk, on **every** import. Seven lookups at a 20-second
read timeout plus seven installs capped at two minutes each is up to sixteen minutes of
work, and the import broadcast no progress at all and replied only at the very end. On
a fast network it cost two seconds and nobody noticed.

- The extension list is now **waited for** rather than sampled, so installed add-ons
  are recognised instead of reinstalled over themselves.
- Every AMO step is bounded, and the extension restore carries a four-minute budget.
- The import **reports progress per category**, the way the export always did.
- The whole import carries a six-minute deadline that runs on the I/O dispatcher — the
  one timeout that cannot be taken down by the work it is timing — so a terminal answer
  goes out even when the step behind it never returns.

#### The last two trackers — gone (`155.0.1+019`)

`155.0.1+017` was published as tracker-free. It was not. A scanner had been reading two
components all along, both android-components crash uploaders:
`mozilla.components.lib.crash.service.SendCrashReportService` and
`SendCrashTelemetryService`. The claim survived because the only check ever run was a
dex grep for Glean — one Exodus signature out of 588, not a tracker check.

Both services are deleted, together with `CrashReporter.sendCrashReport`,
`sendCrashTelemetry`, their call sites and their manifest entries. Nothing reports to
Mozilla on its own any more; the crash prompt's Report button is the one remaining
route and takes a deliberate tap.

**Crash handling is deliberately untouched.** Crashes are still caught, still recorded
locally, and the crash notification still fires. Upstream showed that notification only
`if (services.isNotEmpty())` — "tell the user only when there is somewhere to upload
to" — and that gate went with the upload path rather than taking the notification with
it, because every build of this fork is verified by grepping the log for exactly that
notification. Removing it would have turned the check into one that always passes.

The verification recipe in `CLAUDE.md` is corrected to match: it now checks Glean,
Adjust, Sentry and both crash services, and says to confirm against the scanner rather
than trusting a grep.

#### Also in this release

- `155.0.1+018` carried the import fix on its own; `155.0.1+019` added the crash-service
  removal. `155.0.1+020` is the first to carry all of it, and is the build published here.
- The Android build instructions in `README.md` described the old artifact configuration.
  They now describe the source build the tracker-free APK actually requires, including the
  mandatory `tools/kako/stage-megazord.sh` step between `./mach build` and the Gradle
  assemble — skip it and the app force-closes the moment `places.sqlite` is opened.

## 155.0.1+017 — 2026-09-06

### 白い熊 火狐

The base stays at Firefox **155.0.1** (`FIREFOX_155_0_1_RELEASE`). This release is
about one thing: **the APK now contains no trackers at all.**

A scan of 155.0.1+001 named three — **Adjust** (install-attribution analytics),
**Sentry** (crash reporting) and **Mozilla Telemetry** (Glean). 155.0.1+017 is clean
against all **588 signatures** in the Exodus Privacy database, the list the tracker
scanners use. They are removed at source rather than disabled, and the last of them
cost the fork its prebuilt engine.

#### Adjust and Sentry — deleted

**Adjust** is gone entirely: the `libs.adjust` dependency, both `ADJUST_TOKEN` build
fields, the `com.adjust.preinstall.READ_PERMISSION` permission and the
`AdjustPreinstallReferrerReceiver` from the manifest, and the three sources behind
them — `AdjustMetricsService`, its SDK seam and the third-party-sharing controller
that named Google, Meta, TikTok, Reddit, X and Moloco as sharing partners.

**Sentry** likewise: `libs.sentry`, the `lib-crash-sentry` component, both
`SENTRY_TOKEN` fields and the `SentryService` branch of the crash reporter. Crash
reporting still works through Socorro, which is opt-in and asks first.

#### Glean — removed, not silenced

Disabling collection leaves the classes in the APK, so the code came out:

- **34 telemetry-only files deleted** — every `*TelemetryMiddleware`, the onboarding
  telemetry recorder, startup-type and cold-startup telemetry, `GleanHelper`,
  `GleanMetricsService`, `GleanUsageReporting`, `ActivationPing`, `StorageStatsMetrics`,
  `GleanCrashReporterService`, and the `about:glean` debug tools with their
  debug-drawer route.
- **Call sites cleared from 111 more**, including the whole telemetry core in
  `components/metrics` — `MetricController`, `MetricsService`, `Event`,
  `MetricsMiddleware`, `MetricsStorage`, the growth-data worker and the
  font-enumeration worker — and the five startup-reporting functions in
  `FenixApplication`.
- **The metrics generator is gone** from Fenix, the longfox module and the four
  android-components modules that ran it, so its 120 generated files and roughly a
  megabyte of Kotlin are never produced.
- **The Glean SDK is not in the APK.**

What survived `components/metrics` was never metrics — install-referrer and RTAMO
attribution, product detection, the crash breadcrumb recorder — and moved to
`components/attribution`.

#### The Data Choices screen

Three switches there fed the machinery that is now gone, so they are gone too:
*Send technical and interaction data*, the *daily usage ping* and *marketing data*.
**Studies** and **crash reports** remain, because they still do something. Settings
search no longer offers the removed sections.

#### Android builds from source now

Mozilla's published application-services binaries carry Glean, and nothing on the app
side can reach inside them: R8 pins ~6100 Glean classes through the JNA keep rules, so
cutting every call site changed the count by zero, and excluding the artifact killed
the app with `NoClassDefFoundError` from the prebuilt storage code. So Android compiles
Gecko and application-services from source — about sixteen minutes — with Glean stripped
from the vendored app-services too.

One trap is worth recording: Gecko links its own allocator into every shared library it
builds, so the in-tree `libmegazord.so` depends on `libmozglue.so`. But app-services is
driven from Kotlin over JNA, where memory comes from bionic, and freeing it through
mozjemalloc segfaults in `arena_dalloc` the moment `places.sqlite` is opened. The build
now stages Mozilla's self-contained megazord for the native half, and refuses any
megazord that links mozglue.

#### Also in this release

- Three paths from android-components into Glean removed: the ads-client telemetry sink,
  the remote-settings telemetry sink, and `RustComponentsInitializer.init()`, whose first
  act was `Glean.registerPings()`.
- Nimbus keeps configuring features; only its reporting is gone.
- JNA's desktop jar is excluded from packaging — without Glean pulling the JNA AAR,
  Gradle resolves the plain jar, whose AIX and Solaris native archives AGP cannot merge.

#### Desktop

The GNU/Linux build is rebuilt on the same commit and carries the same version. **Its
telemetry is untouched** — on desktop that is Gecko's FOG, compiled into `libxul` as C++
and Rust, which is a different mechanism from the Android Glean SDK and out of scope here.

## 155.0.1+001 — 2026-09-05

### 白い熊 火狐

The base moves to Firefox **155.0.1** (`FIREFOX_155_0_1_RELEASE`), the first point
release on the 155 branch. Both products are rebuilt on it and carry the same
version. The fork gains nothing of its own this time — what follows is what
upstream moved, what it cost the patches sitting on top of it, and the one place
the build fought back.

#### What it cost the fork

Nothing. All ninety-six fork commits replayed untouched — not one conflict.

Only one file is touched by both sides, and the two changes never meet. Upstream's
connected-devices fix edits the merge that builds the device list; the fork's
change to that same file is the render loop sixty lines above it, where the
account menu takes the app menu's inline branch so every device shows its open
tabs in place instead of behind a subpanel. Upstream's fix lands underneath
untouched, and the inline list simply stops naming the device you are holding —
which is what the fix was for.

The near miss worth naming is automation, because upstream has now built some.
Firefox 155.0.1 adds an `automationtest` intent extra that lets WebDriver skip
onboarding (bug 2064671), moving a hundred-odd lines out of the performance code
to do it. That arrives in `org.mozilla.fenix.automation`; the fork's sister-app
backup contract lives in `org.mozilla.fenix.kako` and references none of what
moved, so the two automation paths now sit side by side without touching. In the
same spirit, upstream moved the wordmark drawables into a density-independent
folder (bug 2066693) — the fork names them by resource id, which does not care
which folder they live in.

The clobber marker is unchanged between the two tags, so neither build directory
needed wiping, and the toolchain floor is the one 155.0 already set.

#### The build fought back once, and not over fork code

Worth recording because the error accuses the innocent. Upstream added a third
body line to the marketing onboarding card's Nimbus manifest (bug 2065552), and
its own mapper reads the field that manifest generates. But the Gradle task that
generates it declared itself up to date against a manifest that had just changed,
so the generated source kept its **previous** contents and the field never
existed — and the Android build died on an unresolved reference inside upstream's
own Kotlin, in a file this fork has never touched. Deleting the generated Nimbus
sources forces the task to run and the build goes straight through. The next
adoption whose upstream delta includes an `.fml.yaml` should expect it.

### Upstream Firefox 155.0.1

#### What the point release brings

Twenty-two upstream commits, and it is a quiet set: of the 189 files they touch
under `mobile/android`, 170 are translations.

Two land on the phone. A private-browsing session that ends while Android is
refusing to start foreground services no longer takes the browser down with it —
the notification service catches the refusal and stops cleanly instead of
throwing (bug 2065344). And on ARM, a NEON specialisation used when loading the
remainder of an RGB row is switched off after being found wrong (bug 2068308),
which is image decoding: a fast path that is subtly incorrect is worse than the
slow one it replaced.

Shared by both, and quietly the most useful: the cookie database's write-ahead
log is capped at **512 KiB instead of 2 MiB**, with two new prefs
(`network.cookie.db.maxWalBytes`, `network.cookie.db.journalOverheadBytes`)
governing when sqlite checkpoints it and how far past the cap it may drift (bug
2066155). A write-ahead log is not a cache you can ignore — it is read back at
startup, and a smaller one is a shorter wait before cookies are usable.

Going the other way, **Happy Eyeballs is pulled back to Nightly on both
products** (bug 2067488). Racing an IPv6 connection against an IPv4 one had been
on for desktop release builds; it is now Nightly-only everywhere, so the desktop
build loses it in this release. And a WebRender change from earlier in the cycle
— reordering backdrop-filter sub-graph content ahead of the tasks sampling it —
is **reverted for freezing the browser** (bug 2011747).

The rest is desktop repair. The sidebar comes back after a restart when 「Hide
tabs and sidebar」 is on, instead of staying hidden (bug 2065431); the FxA menu
stops listing the device you are reading it on among your connected devices (bug
2059763); the sign-in promo is no longer clipped on a short window (bug 2065727);
profile avatars in the app menu get their size right and drop to 16-pixel icons
(bugs 2067734, 2064729); the VPN location list refreshes after the default
browser changes (bug 2068547); and the Linux crash reporter goes back to
tolerating a failure to read floating-point registers rather than abandoning the
minidump (bug 2068333).

## 155.0+004 — 2026-09-04

### 白い熊 火狐

Still built on Firefox **155.0** (`FIREFOX_155_0_RELEASE`). Android only this
time — nothing under `browser/` changed, so the desktop build stays at
155.0+001. The whole of this release is the sister-app backup contract moving to
**v2**: the gate opens by default, and the browser gains a second, identified
way of handing its backup over.

#### The gate opens, and the token becomes optional

Automation is **on out of the box**, and the authorization token is **off** by
default. The token it replaces was a secret pasted from this app's settings into
a companion app's — which cannot survive a wipe, and restoring a wiped phone is
exactly what this now exists to serve. A gate that only works once the phone is
already set up is no gate for setting the phone up.

The switch stays, because being able to close the browser off is the point of
having one; it just no longer starts closed. Both checks moved into a single
place so "automation disabled" and "bad token" cannot drift apart — they debug
differently and must stay distinct. And a token sent to the browser while it is
not asking for one is now **ignored rather than refused**: tokens outlive the
settings they were pasted for, and rejecting them turns one switch being off
into half a batch mysteriously failing.

The Export / Import section grows a second row, 「Use authorization token?」, and
the token row itself is hidden unless that is on — a long secret sitting under an
off switch only invites pasting it somewhere it will do nothing.

#### A data door, for restoring onto a clean phone

New alongside the existing broadcast surface: a content provider that answers
**describe, export, import and cancel**, and moves the archive through a **file
descriptor the caller supplies** rather than a path.

The descriptor is the substance, not a detail. A backup being assembled is not a
stable directory — it is written to a temporary path and renamed on commit, and
it is encrypted and checksummed per file its owner knows about. A file this
browser dropped in by itself would be renamed out from under that process, would
sit unencrypted inside an otherwise encrypted backup, and would be unverified
rather than verified-and-failing. A descriptor also expires when it is closed,
which a path never does.

Because the caller now chooses where the data lands, **who** is calling is
checked before anything moves, three ways: an exact package name from a pinned
list, the uid the kernel reports for the caller, and a pinned signing
certificate. A package-name prefix would have been worse than the token it
replaces — a name is free for anyone to take while the real package is absent,
and a phone being restored is precisely a phone where things are not installed
yet.

**Restore is reachable only through that identified door.** It is deliberately
not a broadcast: the broadcast surface is exported without a permission, so an
import there would let any app on the phone overwrite this one's data.

Three manifest entries declare the contract version so a companion app can tell
whether the browser can be backed up **without waking it** — a frozen app cannot
be asked anything, and the answer has to exist for one that is currently
disabled.

#### Made to survive the way phones actually behave

The transfer runs in a foreground service rather than in the provider call or
the broadcast receiver: a binder call would freeze the caller for minutes, and a
receiver overrunning its window is killed mid-export, leaving a half-written
archive and a caller waiting on a dead process.

Three failures worth naming, because each is silent:

- The service now enters the foreground **before any path can return**. The
  platform has already been promised a foreground service by the time the
  service starts, and returning without one kills the process — so a companion
  app retrying with a stale job id could have taken the browser down with it.
- Every restored preference is **committed to disk before success is reported**.
  A companion app force-stops the browser the instant it hears success, and a
  preference write that was merely queued would be lost with the process — a
  restore reporting success over settings that never landed, discovered only
  when the browser is next opened.
- An incoming archive is **spooled to disk under a size cap** instead of being
  grown in memory, and the caller's file is closed on every path out, including
  the ones where the transfer never starts.

Live progress reports the category being written by name, so a companion app's
list highlights the right row instead of inferring one from a count.

#### One thing to know about what a backup contains

Unchanged in this release, and stated here because a backup is only as safe as
what you know about it: the archive carries **saved passwords, credit cards and
addresses**, and it is a plain ZIP of readable JSON — those three categories are
in it as ordinary text, exactly as the Export / Import panel has always warned.
All three are included **by default** and each can be switched off individually
before exporting. Browsing history, cookies, cache and open tabs are **not**
exported at all. Treat an export like the credentials it holds.

## 155.0+001 — 2026-09-03

### 白い熊 火狐

The base moves to Firefox **155.0** (`FIREFOX_155_0_RELEASE`) — a major release,
5392 upstream commits on from 154.0.1. Both products are rebuilt on it and carry
the same version. The fork adds nothing of its own this time; what follows is what
the new base brings, and what it cost the patches sitting on top of it.

#### What it cost the fork

Eighty-five of the ninety-two fork commits replayed untouched. Seven needed
resolving, all Android-side — and three of those seven are the same upstream change
landing on three different patches.

That change is the toolbar shortcut long-press above. Upstream added its two new
actions to the sealed class every toolbar event goes through, and threaded a
shortcut flag down the builder so whichever action sits in the shortcut slot gets
the new menu. The fork adds its own arms to that same class and that same
dispatch — one for tapping a pinned extension button, one for the long press on the
menu button that opens the 白い熊 火狐 UI page — and builds the trailing row itself
rather than taking upstream's. Every arm is kept, and the fork's own shortcut slot
now passes the new flag, so the shortcut **gains** upstream's long-press menu
instead of quietly losing it to a hand-built row.

Two more conflicts are upstream reshaping code the fork had reached into. The fix
for the VPN toggle's animation (bug 2041496) split the toolbar's per-action branch
into one composable per action type; the fork's single line there is what keeps a
multicolour extension icon from being flooded with the theme tint, and it moves
into the new button composable intact. And measuring a widget now takes the context
of the display it is drawn on rather than the application's (bug 1934909), turning
the toolbar-height property into a function; the fork's split of that height into a
base row plus the second row follows the new shape, so the find-in-page bar still
measures exactly one row while the two-row toolbar measures both.

Two upstream removals took fork code with them. The `pixelSizeFor` helpers moved
into android-components (bug 2062075), so the Fenix-side one no longer exists — the
fork imported it in two files that already receive the replacement, and both
imports simply come out. The Homepage Sports Widget is gone entirely (bug 2052838),
and it took the wordmark attribute the fork was theming with the 白い熊 火狐 logo;
that override has nothing left to point at, and the release resource link failed
until it was dropped.

Building 155 needs a merge-day clobber in both objdirs. The toolchain floor is
unchanged from 154, so unlike the last major bump nothing had to be installed
first.

### Upstream Firefox 155.0

#### What the major release brings

On Android, the headline is one the fork has a stake in: **a toolbar shortcut can
now be long-pressed to edit its setting directly** (bug 2051292), so the button in
the shortcut slot carries its own configuration instead of sending you to Settings
to find it. Tab groups are easier to ungroup and to share, shake-to-summarize gains
an adjustable sensitivity, and translation reaches Marathi and Urdu on both
products.

The Android repairs are worth naming for a browser used to run extensions. **A tab
opened by an extension during private browsing now loads privately**, instead of
quietly writing its site data into ordinary browsing. Autofill prompts close when
focus leaves the field. A long press selects text inside a button at last, which is
what makes a direct message on X or a YouTube comment copyable. And a live audio
stream — internet radio — keeps playing when the screen goes off.

On the desktop, the address bar now reports **how many trackers it has blocked**,
containers can be reordered in Settings, and Smart Window reaches every user in the
USA, Canada and France, with faster assistant answers carrying Exa web-search
citations and better-named tab groupings from Organize Tabs. Two fixes land
squarely on our own platform: text no longer disappears in Microsoft 365 Word
Online on Linux with certain keyboards, and Linux machines are no longer kept awake
after a browsing session. Alongside them, the toolbar and tab strip stop going
unresponsive mid-drag, arrow-key and Page Up/Down scrolling works again on pages
with embedded content, and the paste confirmation Google Docs did not need is gone.

Four deliberate behaviour changes: CSS is capped at 75 levels of nested blocks and
functions, captive-portal detection moves to `firefox-portal-detection.com`, a
`mailto:` link now needs an explicit action before it will launch a mail client,
and a PDF smaller than the paper can be enlarged past 100% when printing. For
developers, the Rules view gains a `prefers-reduced-motion` toggle, `Ctrl+Alt+B`
toggles every breakpoint at once, and the JSON viewer reads JSON Lines.

## 154.0.1+001 — 2026-08-26

### 白い熊 火狐

The base moves to Firefox **154.0.1** (`FIREFOX_154_0_1_RELEASE`), the first point
release on the 154 branch. Both products are rebuilt on it and carry the same
version. The fork itself gains nothing this time — what follows is what upstream
moved, and what that cost the patches sitting on top of it.

#### What it cost the fork

Eighty-nine of the ninety fork commits replayed untouched. The single conflict is
a collision of two additions at the same spot, and both survive it.

Upstream's local-network work puts its new pending-request flag and its permission
request at the very head of `GeckoViewStartup` — exactly where the fork adds the
cache drop that keeps its own WebExtension API surface visible to add-ons installed
before it, the piece that made `browser.menus` take effect on the phone last
release. The two are independent members of one class, so both stay, and each keeps
its own trigger: the fork's on profile startup, upstream's on the engine asking for
the permission.

One near-miss is worth naming for the same reason. Upstream debounced the IP
Protection menu toggle a few lines above the row where the fork replaces the stock
clip-and-fill with its own card treatment, so the two landed side by side without a
word from git.

Nothing else the fork stands on moved. The clobber marker is unchanged between the
two tags, so neither build directory needed wiping, and the toolchain floor is the
same one 154.0 raised — a point release, for once, costing exactly what a point
release should.

### Upstream Firefox 154.0.1

#### What the point release brings

Forty-three upstream commits, and the one that lands closest to home is on
Android: the browser now asks the system for the `ACCESS_LOCAL_NETWORK`
permission before opening a connection to a device on your own network, instead
of letting the attempt fail with nothing to explain it (bug 2061658). The
companion rule is relaxed in the same cycle, so a page served over plain HTTP may
still reach the local network for now rather than being refused outright (bug
2059274) — between them, a router's admin page or a box on `192.168.…` behaves
the way it did before local-network access was fenced off.

The rest is repair work, most of it shared by both products. A service worker
whose initialization failed is now neutralized rather than left half-built, and
the `file://` allowlist no longer steers worker process selection (bug 2064648);
sticky-positioned content gets its WebRender key computed correctly again (bug
2063312); bitmap-strike glyphs round their pen to the nearest pixel, which is what
emoji and colour fonts are drawn from (bug 2056856); SVG text stops accepting
generated content (bug 2065136); and NSS moves to 3.126.1 (bug 2063371).

Desktop-only, and worth knowing if you keep passwords in it: upstream backed the
Rust logins store out of the release channel and returned to the JSON one, then
fixed the restore so switching back does not lose what was saved (bugs 2063993,
2065593). Address autofill's all-regions rollout and its ML form-field detection
are both confined to pre-release channels now (bugs 2065145, 2063599), the VPN
toggle is debounced against a double tap (bug 2061846) and its allowed-region list
refreshed (bug 2065582), tab-group colours stop applying `light-dark()` twice (bug
2057443), and deleting every active tab no longer takes the inactive ones with it
(bug 2064507).

## 154.0+021 — 2026-08-20

### 白い熊 火狐

Both products still on the Firefox **154.0** base. Android gains a WebExtension
API it has never had, and the extension options that ride on it.

#### An extension's own options, on its toolbar button

Long-pressing a pinned extension offered only the fork's own management entries
— 左へ移動, 右へ移動, ツールバーから削除. On the PC the same button carries
whatever the extension itself hangs off a right-click: Stylus offers "Toggle
current tab", "Turn all styles off", "Manage", "Reload"; other add-ons offer
their own. None of it was reachable on the phone.

Now the long press shows both: the fork's entries, a full-strength yellow rule,
and below it everything the extension contributes. Separators, checkboxes and
radio entries render — a ticked one carries a checkmark — disabled entries stay
in place but do nothing, and a nested entry is indented rather than hidden
behind a submenu the popup does not have.

#### …which meant implementing `browser.menus` for Android

There was nothing to merge in, because the API behind those options does not
exist on Firefox for Android. `menus` (a.k.a. `contextMenus`) is implemented
only for the desktop; Android's extension API list is `browserAction`,
`browsingData`, `pageAction` and `tabs`. GeckoView has carried the Java
scaffolding for menus since 2019 — `WebExtension.Menu`,
`MenuContextFlags.BROWSER_ACTION` — but `getMenu()` returns null and the JS half
answers "Not implemented" (bug 1595822). An extension calling `browser.menus` on
Android simply found it undefined, so it registered nothing to show.

The fork now ships the missing half. The model layer follows the desktop
implementation closely — menu items, context matching, click info, persistence
through the same store — so behaviour matches Firefox for Desktop; what replaces
the desktop's XUL menu builder is a push to the browser over GeckoView's event
dispatcher. `menus.create`, `update`, `remove`, `removeAll`, `onClicked`,
`onShown`, `onHidden` and the deprecated `onclick` property all work. Items
registered for page, link, selection and tab contexts are accepted and stored as
before; they are simply never shown, the toolbar button being the only place
Android has to show them.

Two deliberate departures from the desktop: there is no six-item cap folding the
rest into a submenu, because a scrolling popup does not need one, and `onShown`
fires on opening but the popup is drawn from the last published state, so an
extension that builds its menu from that event is right from the second long
press onwards.

#### `__MSG_` placeholders no longer leak into those menus

The first build showed Stylus's entries as `__MSG_toggleCurrentTab__` where the
PC reads "Toggle current tab". Stylus titles them from its own manifest, and
`runtime.getManifest()` returns the *normalized* manifest — which on the desktop
means those strings have already been localized, because the `commands` schema
marks that field for it.

Android has no `commands` API at all, so nothing described that manifest key and
it fell through the manifest's catch-all for unrecognized properties, which
passes values along untouched. The raw placeholder became the menu title. Only
the four entries backed by a command were affected; the two without one resolved
through the extension's own translations, which is exactly what the screen
showed.

The fix ships the manifest half of the `commands` schema and nothing else, so
the key is described and localized while `browser.commands` stays absent exactly
as before — an extension that feature-detects it sees no change. This fixes any
add-on that titles its UI from its own manifest, not just Stylus.

#### Caches that would have hidden all of this

The engine keeps a startup cache holding the parsed extension API list and every
installed add-on's parsed manifest and permissions, and upstream drops it only
when the application version changes. That is sound for Firefox, where a new API
always arrives with a new version. It is not sound here: the Android build takes
a prebuilt engine, so its version stands still while the fork adds APIs on top of
it — and without dropping that cache, a newly added API stays invisible to every
extension installed before it, its permission still recorded as unknown.

The browser now drops that cache once whenever the fork's own extension API
surface changes, which is what makes both of the above take effect on add-ons
that were already installed rather than only on freshly installed ones.

## 154.0+019 — 2026-08-19

### 白い熊 火狐

Both products still on the Firefox **154.0** base. A pass over the add-ons UI on
both of them, the fork's frame carried onto the surfaces that were still missing
it, and two things upstream 154 had taken away put back.

#### The add-ons list shows what is installed, and puts your own work first

Every add-on 白い熊 installs by hand is unlisted and arrives as an `.xpi`, so a
file-installed add-on is one being worked on, while the AMO collection just
fills the list. Sorting by name alone buried the first among the second, and the
installed version — the thing you check after sideloading a new build — was
only visible after expanding the card on the desktop, or opening the add-on's
own screen on Android.

Both products now list add-ons installed from a file **first**, and write the
version on a line under the name.

"Installed from a file" is the same signal on both, and it is the add-on's own
`sourceURI`. The engine persists it, so it survives a restart, and GeckoView
exports it to Android as `downloadUrl` — so the desktop tests its scheme and
Android tests its prefix, and the two agree by construction. The install path
does not matter: file picker, drag and drop and temporary installs all leave a
`file:` URI behind, and all three are "from a file".

On the desktop the sort is the list's own comparator, the one live insertion
also uses, so an add-on installed while the page is open lands where a reload
would put it. The version line is hidden on the expanded card, where the details
already carry a Version row — the line exists to spare the click that opens it.
On Android the reordering is a stable partition, so within each group the
previous order is untouched, and an add-on that is not installed yet shows the
version the collection offers, which is the only one it has.

#### No more "could not be verified"

The desktop build turns add-on signature enforcement off, which is what lets a
self-modified extension be installed at all. The add-on then installs — and
`about:addons` put a warning bar on its card: "*<name> could not be verified for
use in 白い熊 火狐. Proceed with caution.*" That warning is meant for someone who
did not choose this. Here it fired on exactly the add-ons 白い熊 had built and
installed on purpose, on every one of them, permanently.

It is gone, through upstream's own escape hatch rather than a patch: the bar is
skipped when `extensions.ui.disableUnsignedWarnings` is set *and* the build is
not an official Mozilla one, and this fork is not. Nothing else changes — an
add-on that fails signature checks is still reported in `about:support` and in
the install prompt, it just stops being announced on the manage page forever.

#### Install an add-on from a file, straight off the toolbar (desktop)

The one-click install added in 154.0+010 lives on the add-ons page, which means
navigating to `about:addons` first. The toolbar button that manages extensions
is where the hand already is, so **right-clicking it** now offers "Install
Add-on From File…" as the first entry of its menu, with the same
folder-with-plus icon.

Only there: on any other toolbar item the entry, and the separator under it,
stay hidden, so no other context menu grows a line. The install itself is
upstream's, run from the chrome window — same entry points, same prompt, same
prefs — because the add-ons page's own picker is written against that page's
document and cannot be called from the toolbar.

#### The address bar is a rectangle again when you click it

The fork gives buttons, dropdowns and text fields a pill by setting one radius
token for the whole chrome. The address bar is not a button, but it derives its
own two radii from that token — so at pill radius it looked right while closed
and became an **oval** the moment it was clicked, because the results list drops
out of the same box and the radius then clamps to half of a 250px-tall element.
The page showed through at the four corners where the black fill was clipped
away.

Both radii are pinned back to the design system's own medium radius, so the open
bar is a rounded rectangle filled black to its edges. Buttons keep their pill.

#### Every pull-up and popup is framed (Android)

On a black theme, elevation says nothing: a surface that separates itself from
the page by a shadow arrives as text floating on nothing. Three families of
surface were still doing that.

**Bottom sheets.** The fork's dialog-framing hook already watched every fragment
manager and stamped the frame onto alert dialogs, and explicitly skipped the
sheets. It now frames both, and that one branch catches **every** pull-up in the
app, because they all turn out to be a dialog fragment carrying a
`BottomSheetDialog`: translations, the main menu, the trust panel, tab history,
protections, summarization, microsurvey, send-to-device, IP protection, terms of
use, review prompt, wallpaper onboarding, lens opt-out, uninstall survey, debug
info — and the mozilla-components prompt sheets for save login, save credit card,
save address, password generator and app-link redirect. The tab manager's sheets
are the one case that hook cannot see, being Compose sheets in an ordinary
fragment, and they take the same ring directly.

A sheet could not reuse the alert-dialog ring: that one is hung off the window
and would be frozen where the sheet was when it was stamped, and a sheet slides
in, is dragged, and settles at half or full height. The sheet ring is the sheet
view's own foreground instead, so it paints over the Compose surface that fills
most of these sheets and follows the view through every drag for free. Its
bottom edge is pushed outside the sheet and clipped, since a sheet sits on the
screen edge where a line is either invisible or a stray rule under the
navigation bar.

**Toolbar popups.** The long-press menu on a pinned extension button (move left,
move right, remove from toolbar) had no edge at all. The one popup every Compose
toolbar menu is built from now carries a ring, so the tab counter, the search
selector and the page-origin menu take it too.

**The add-on permission sheet**, and the "add-on installed" sheet that follows it
in the install flow, get a line along their top edge — placed outside the scroll
view, so it stays on the edge of the dialog instead of scrolling away with the
permission list. Their checkboxes — private browsing, technical data, the
user-scripts opt-in — are now enclosed in a pill, box and label together, the
same shape the desktop draws around the same controls.

Every one of these reads its colour from the theme attribute the surface's own
text already uses, so no hard-coded colour lands in android-components.

#### Synced tabs are readable at a glance again (desktop)

Firefox 153 rendered the account panel as one flat list — a device name, then
that device's tabs under it. Upstream 154 rewrote it to render the same panel
two different ways: the app menu keeps a section per device with its tabs
inline, while the **account button's** menu turns each device into a row with an
arrow that opens a subpanel. Reading one device's tabs cost a second click, and
coming back out a third before the next device.

The account menu takes the inline branch too. The renderer is upstream's own;
the only fork part is that the condition choosing between them is gone. With
every device expanded in place, the device cap and the "All Devices" button that
paged the overflow into yet another subpanel go with it.

## 154.0+014 — 2026-08-19

### 白い熊 火狐

Both products on the same Firefox **154.0** base. Extensions are let off the
sites Mozilla fences them away from, and both products finally say which build
of this fork you are actually running.

#### Extensions run on Mozilla's own sites

Stock Firefox blocks every extension on eleven of Mozilla's own hosts at once —
`addons.mozilla.org`, its CDN, the discovery pane, `support.mozilla.org`, and the
Firefox Accounts and Sync servers. It is a blanket ban: no extension is granted
an exception, not even one installed by hand, so a userstyle or a userscript
stops working the moment 白い熊 lands on any of them.

A switch now takes the fence down, on by default, on both products — desktop in
about:preferences under Privacy & Security, Android in Settings → Advanced, both
labelled "Run extensions on restricted sites".

The fence turned out to be **two** independent mechanisms, which is why the first
attempt at this looked like it worked and did not. One is the pref list
`extensions.webextensions.restrictedDomains`, read by `ExtensionPolicyService`.
The other is `AddonManagerWebAPI::IsValidSite`, consulted separately by
`WebExtensionPolicy::IsRestrictedURI`, with the AMO hostname compiled into the
engine — so emptying the list leaves the one host this fork exists to work with
still blocked. The second check is lifted through
`privacy.resistFingerprinting.block_mozAddonManager`, Tor Browser's pref for
hiding `mozAddonManager`, which makes `IsValidSite` return false as a side
effect. The cost is that AMO's "Add to Firefox" button falls back to a plain XPI
link and the normal install prompt; turning the setting off restores both prefs.

Doing this by pref rather than by patching the C++ is what lets Android have the
feature at all — the engine ships prebuilt in the GeckoView artifact, out of
reach of an artifact build. Fenix writes the same two prefs through
`Engine.setBrowserPref` instead. On the desktop `BrowserGlue` applies them at
startup and re-applies whenever the checkbox is flipped, which
`ExtensionPolicyService` picks up on the next navigation without a restart.

The upstream list itself is never copied: it is emptied on the USER branch and
left intact on the DEFAULT branch, so it stays upstream's to change on every
rebase, and switching the setting off clears the user value rather than writing
a stale duplicate back.

#### The full version, where you can see it

Gecko's version is the upstream base alone — `154.0` — which cannot tell two
builds of this fork apart, and it is the build counter that identifies what is
installed. The About dialog said `154.0`, the app menus said nothing, and
neither matched the APK or deb filename that produced them.

The real string now appears in three places: the desktop About dialog (in the
palette accent, since it is the one fact on that dialog worth checking), the
last line of the desktop app menu, and the last line of the Android menu. It
travels in a pref stamped by `tools/kako/bump-build.sh` at the moment that
script burns the counter — same script, same source of truth as
`gradle.properties`, so the two cannot drift. Android reads its own
`versionName` from the package manager rather than `BuildConfig`, whose value
the fork's per-output override never reaches.

#### The About dialog stops reporting a non-existent update

"白い熊 火狐 is being updated by another instance" is gone. This fork ships no
update server, so the line said nothing about a build installed by hand — it
merely reported that some other process held a lock that will never be used.

## 154.0+010 — 2026-08-19

### 白い熊 火狐

Both products on the same Firefox **154.0** base. The desktop gets a control set
that finally obeys the fork's own palette; both get an add-on installed from a
file in one click.

#### Install an add-on from a file in one click

Picking an `.xpi` cost three clicks on the desktop (cog, "Install Add-on From
File…", picker) and three taps on Android (overflow, entry, picker). Every
extension 白い熊 installs is unlisted and arrives as a file, so that path is the
common case rather than the exception. Both products now put it one click away,
immediately left of the control that used to hide it: a folder-with-plus button
left of the cog in the about:addons header, and the same mark left of the
overflow on the phone's extensions screen.

The desktop button calls the very function the menu item calls and honours the
same `xpinstall.enabled` gate, so nothing about the install path changes — only
how many clicks reach it. It borrows the menu item's own localized string for
its tooltip and accessible name rather than inventing a fork-only message. The
Android entry becomes an always-shown toolbar action, which is what places it
left of the overflow; its icon is tinted by hand, since a toolbar action arrives
in the drawable's own colour and would otherwise be invisible on a black bar.

The desktop icon set has a folder but nothing with a plus in it, so Android's
`mozac_ic_folder_add_24` is transcribed into a branding SVG — an Android vector
drawable's `pathData` is SVG path syntax already and its viewport maps straight
to a `viewBox` — and both products show the identical mark.

#### One grammar for every control on the desktop

The chrome was black and yellow, but the controls inside it were not: they drew
themselves through the platform theme, which ignores `background-color` and
`border` outright, so checkboxes were white squares, text fields slate grey with
white text, plain buttons grey system slabs. Every control family is now painted
by the fork, and all of them say the same two things: **at rest, a yellow ring at
45% alpha; engaged, full yellow.**

- **Checkboxes and radio buttons** carry the whole row — control and label — in a
  pill, so a decision still open reads as one at a glance. Ticked fills the box
  solid yellow with a black checkmark; a chosen radio fills the circle around a
  black centre. Partly-ticked "select all" boxes get a black dash, disabled ones
  dim, and doorhanger checkboxes stop dimming their own label.
- **Dropdowns and text fields** take the same pill: the dropdown brightens on
  hover or when its list opens, the field when it takes focus. Text selection
  inside them is yellow with black glyphs, placeholders are yellow at low alpha.
- **Buttons** are pills too, and the one that commits — a dialog's accept button,
  a primary — is filled solid yellow with black text, which is to a dialog what a
  ticked box is to a row.
- **Toggles** wear the dim ring and dim dot when off, the filled yellow track
  with a black dot when on.

#### Nothing keeps a colour from outside the palette

- **Message bars** — the "extension has been removed" bars on about:addons were
  solid information-blue slabs. Every severity is now black inside a yellow ring;
  the icon still says which kind of message it is.
- **Destructive buttons** were filled red to mark the weight of "Remove". With a
  single accent colour there is no second hue for danger, so the weight is kept
  and the hue dropped: a dark olive fill inside a full-yellow ring, heavier than
  a resting button and plainly not the solid yellow that commits.
- **Badges** lose their green: an ordinary badge is a dim-ringed pill, the "new"
  badge is filled solid yellow with black text.
- **Promo cards** lose their violet, and only the vibrant variant is touched —
  overriding the base tokens would flatten the two variants into one.
- **Scrollbars** were bright white bars down the side of every black panel, and
  now take a dim yellow thumb on a black track.
- **Sliders and progress bars** had the accent fill already but kept a
  grey-lavender groove and thumb.
- **Selected text** is yellow with black glyphs everywhere in the chrome and on
  about: pages, and **tooltips** — the last surface still painted by the
  operating system — are black inside a yellow ring.

Everything above rides on the stylesheet the fork already registers globally, so
it reaches chrome documents, panels, dialogs and about: pages alike. The rules
are scoped with `@-moz-document` on purpose: a user sheet applies to *every*
document, and unscoped they would restyle the controls of every website visited.
The address bar and the search bar are deliberately untouched, being matched by
element type rather than by a bare `input` selector.

## 154.0+002 — 2026-08-18

### 白い熊 火狐

A desktop-only release on the same Firefox **154.0** base. The Android build is
unchanged and stays at `154.0+001`; the APK attached here is that same one.

#### Unsigned extensions actually install now

Unsetting `MOZ_REQUIRE_SIGNING` in the mozconfig, which 154.0+001 shipped, turns
out to be half a change. It moves the decision from a compile-time constant to
the `xpinstall.signatures.required` preference — the add-on settings module reads
that preference precisely when the constant is off — but Firefox's own default
for it is `true`, so enforcement simply stayed on and the browser went on
refusing unsigned xpis exactly as stock does. The preference is now set to
`false` in the fork's branding defaults, which is what makes a self-modified
add-on installable without a round trip through AMO. The desktop counterpart of
the Nightly gates opened on Fenix is finally what it claimed to be.

The branding file wins over Firefox's own defaults on purpose, and by a rule
worth writing down: both the loose-directory loader and the one that reads
`omni.ja` sort the default-preference filenames and then walk them **backwards**,
so `firefox.js` is parsed before `firefox-branding.js` and the branding value is
the one left standing.

An unsigned xpi must still declare its own id in `manifest.json`
(`browser_specific_settings.gecko.id`): with no signature there is no certificate
common name to fall back to, and only a temporary install generates one.

## 154.0+001 — 2026-08-18

### 白い熊 火狐

The base moves to Firefox **154.0** (`FIREFOX_154_0_RELEASE`) — the first major
bump since 153, where the three releases before this one were point releases on
the same branch. Both products are rebuilt on it: the Android APK and the
`amd64` `.deb` carry the same version, as they will from now on.

#### The fork announces itself in full

The branding files still carried the bare "火狐" in the two short-name slots, and
Firefox reaches for those wherever space is tight — the about dialog, update
banners, the default-browser prompt. The fork was introducing itself under the
upstream nickname in exactly the places a user looks to find out which browser
this is. All the name slots now read 白い熊 火狐.

#### What the major bump moved under us

Sixty-one fork commits replayed onto the new tag; six needed re-shaping, because
upstream's redesign work landed on the same surfaces this fork rebuilds.

The summarize feature grew a toolbar button, adding its case exactly where the
fork adds the two of its own — the pinned-extension action and the long-press
that opens the 白い熊 UI page — so the three now sit side by side. Homepage
wallpapers extend edge-to-edge behind the chrome, which wraps the trailing
toolbar actions in a colour-scheme override; the fork's second toolbar row is
wrapped in it too, so both rows tint alike instead of the lower one drifting. The
tab strip gained its own customisable shortcut, replacing direct reads of the
simple-toolbar shortcut key with a strip-aware one that the fork's row builder
now reads through as well.

Three upstream removals took fork code with them. The menu dialog moved its store
construction out of the composable, so the custom tab's open-in-app dispatch
follows it. The Quick Settings sheet was deleted outright, and with it the fork's
yellow frame on its clear-site-data dialog — that dialog is a Compose one in the
trust panel now, which the fork's theming already covers. And the Acorn palette
dropped its two "on colour" slots, whose last upstream call sites hardcode white,
leaving the fork's two mappings nothing to tint.

One fork patch shrinks outright, which is the happier kind of churn. Custom tabs
and regular tabs are now unified behind a single session state, so the menu's
selected tab already *is* the custom tab it was opened on — and the fork's own
custom-tab URL resolution, written because that used not to hold, is redundant
and gone. The external-app entry it fed is untouched: a link followed from
another app still offers that app in the custom tab menu.

#### Both products, every adoption

Adopting an upstream version now means rebuilding **both** the APK and the deb,
written into the repository's own instructions rather than left to memory. The
build counter is burned once and reused, so a version number identifies one
commit of this tree regardless of which artifact it produced.

Recorded alongside it: `./mach build` exits successfully while refusing to build
on a merge-day clobber, so the log has to be read rather than the exit status;
upstream raises toolchain floors between majors, 154 wanting Android
cmdline-tools 21.0 over 20.0; and a rebase can replay without a single conflict
and still fail to compile, where fork code calls something upstream deleted.

### Upstream Firefox 154.0

Rebased onto `FIREFOX_154_0_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/154.0/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/154.0/releasenotes/> (Android).

## 153.0.4+019 — 2026-08-18

### 白い熊 火狐

The fork gains a second product. The base is unchanged at Firefox **153.0.4**
(`FIREFOX_153_0_4_RELEASE`), and this release carries both an Android APK and a
GNU/Linux `amd64` `.deb`.

#### A desktop browser, built from this same tree

Firefox desktop and Fenix share one upstream, one version literal and one set of
identity assets, so they now share this repository: `tools/kako/mozconfig-desktop`
selects `browser/` into its own objdir, and the two products never meet except in
the icon they are both drawn from. One `git fetch`, one rebase per upstream cycle,
one build counter, one release.

It is a full build rather than an artifact one, and it builds against the distro
toolchain. `mach bootstrap` is of no use here — on Linux it installs almost
nothing and every real toolchain comes from a taskcluster index lookup that will
not resolve from a release-tag checkout carrying its own commits — so bootstrap
is off and clang-20 is named explicitly. RLBox sandboxing of graphite, ogg,
hunspell and expat stays switched on rather than being disabled for convenience.

Add-on signature enforcement is off in the build, the desktop counterpart of the
Nightly gates opened on Fenix: every enforcement site is JavaScript inside
`omni.ja`, so self-modified extensions install without the engine being touched.
The browser installs beside stock Firefox with its own package name, its own
`/opt` prefix, its own WM class and — the part that took finding — its own
profile. `MOZ_APP_REMOTINGNAME` claims in its configure help to affect the profile
name and does not; the path comes from the vendor and basename, so without
`MOZ_APP_BASENAME` the fork would have quietly shared stock Firefox's
`~/.mozilla/firefox`.

The `.deb` is assembled with `dpkg-deb` from the `mach package` tarball, its
dependencies computed by `dpkg-shlibdeps` rather than a hand-written list that
would rot.

#### The desktop wears the fork palette

Pure black and `#FFFF00` across the chrome, popups, sidebar and New Tab page,
from a theme that ships as a built-in add-on rather than a built-in theme —
built-in themes install at idle-startup, after the browser has already resolved
which theme is active, so a default pointing at one loses the race on a fresh
profile and the fallback is written as a user preference that wins from then on.

Three surfaces the theme API cannot reach get their own stylesheets. In-content
dialogs and preferences, through a globally registered user sheet, since the
default-browser prompt is its own document and nothing linked from the browser
window reaches it. The New Tab page, delivered the same way because the page
redefines every property involved and outranks a linked sheet. And the window
frame: 白い熊 火狐 draws its own titlebar, so no window manager will frame it, and the
frame is traced here instead — dimming when the window loses focus, matching what
the desktop's colour scheme does for every other application.

Sponsored shortcuts, sponsored stories and the weather widget are off by default.

#### Add-ons install from a file

Fenix installs only what a configured AMO collection offers, and a collection can
only hold add-ons published and reviewed on AMO. Personal extensions were
therefore unreachable on the phone. The add-ons screen now takes an `.xpi` off the
device: push one to `/sdcard/tmp/`, pick it, done.

Nothing in the engine needed changing. GeckoView has always documented its
installer as accepting a local `file:` URI, and android-components already exposed
the call with a from-file installation method; Fenix simply never asked. The
picked document is staged into the app's own cache first, since the engine cannot
read the `content:` URI a picker returns, and the copy is removed once the install
settles.

This removes the requirement to be *listed*, not the requirement to be *signed* —
the release engine still demands a Mozilla signature, and an unlisted one
satisfies it. Extensions can now be private and unreviewed and still run on both
products.

#### A sync that never starts says so

The toolbar account button could spin for a full minute with several tabs open and
then return to the avatar in silence, having synced nothing — which reads exactly
like a sync that worked.

The account manager drops a sync request with nothing but a log line when it is
not in a connected state, and its state cannot be inspected beforehand. Nothing
then moves the sync status, so the button had no way of knowing. It now checks
shortly afterwards whether a sync actually started, which catches every cause of a
dropped request rather than one guessed at, and a lapsed deadline reports a
failure with a message instead of pretending success. The deadline also stopped
sharing a job with the flash it was supposed to outlive.

## 153.0.4+003 — 2026-08-17

### 白い熊 火狐

Fork work only; the base is unchanged at Firefox **153.0.4**
(`FIREFOX_153_0_4_RELEASE`).

#### The account button's long press opens the account screen

The toolbar account button added in `+002` ran a sync and nothing else, so the
account itself — settings, device name, which engines sync, sign out — stayed
three taps deep in the menu even though its avatar now sat on the toolbar. A long
press goes there, to the same screen the menu's account row opens for the state
we are in: the account settings when signed in, the re-authentication screen for
a session that broke, sign-in when signed out.

That routing was already needed for the tap — which has nothing to sync with
until an account exists — so tap and long press now share one function instead of
repeating the branches. Every look of the button carries the long press: the
avatar, the generic glyph, and the sync, checkmark and warning states, so it
answers mid-sync and during the flash too.

## 153.0.4+002 — 2026-08-17

### 白い熊 火狐

Fork work only; the base is unchanged at Firefox **153.0.4**
(`FIREFOX_153_0_4_RELEASE`).

#### Sync now from an account button on the toolbar

The Mozilla-account avatar — the same picture the menu's account row wears —
takes a seat on the second toolbar row, immediately left of the menu, and a tap
on it runs the same user-triggered sync the account settings page offers. Stock
puts that three taps away (menu → account row → Sync now) for something wanted
several times a day.

The button is also the report on the sync it starts, since a sync otherwise
gives no sign of itself:

- **while it runs** — the avatar becomes a sync glyph;
- **when it lands** — a checkmark held for 1.5 s on the button, plus the
  fork's snackbar flash, 「同期しました」;
- **when it fails** — a warning glyph and 「同期に失敗しました」.

Only a sync started from this button is announced: background and startup syncs
pass unremarked, so the flash always means *the tap you just made finished*. A
sync that never reports an outcome — debounced away, or its observer paused —
gives up after 60 s rather than leaving the glyph up until the next tap. Signed
out, or holding a session that needs re-authenticating, the button opens the
matching account screen instead of being a no-op.

The avatar is a network image, while the trailing toolbar actions are rebuilt on
every extension, tab and sync change, so it is fetched once per URL and display
size and every rebuild is then served from memory — a rebuild never waits on the
network. It is scaled to the same settable size as the pinned extension icons and
stamped with the device density (the toolbar takes an action's size from its
drawable's intrinsic size), then circle-cropped like the menu's avatar. Until the
picture arrives — or if the profile fetch failed — the button wears the generic
avatar glyph.

## 153.0.4+001 — 2026-08-11

### 白い熊 火狐

A pure upstream adoption: nothing on the fork side changed, so everything here
comes from Mozilla. Base: Firefox **153.0.4** (`FIREFOX_153_0_4_RELEASE`),
adopted from 153.0.3 — the third point release on the same 153 branch.

#### The address pill stops crashing on a domain span that doesn't fit

Two hardening fixes land in the toolbar's highlighted URL, both of them guards
against an index that no longer matches the text it points into.

The first is in the scroll measurement. `computeDomainEndScrollValue` handed the
registrable domain's start and end straight to `getPathForRange`, which throws
if either index is out of range or the start is past the end — so a caller
supplying a domain span inconsistent with the URL actually on screen took the
toolbar down rather than merely mispainting it. Both indices are now coerced so
`0 ≤ start ≤ end ≤ length` always holds.

The second is one layer down, in the shared `LinkText` composable. When a link's
substring was blank or absent from the surrounding text, `buildUrlAnnotatedString`
logged the problem and then added the annotation anyway, with the `-1` that
`indexOf` had returned as its start; the crash arrived later, in the text layout
pass, far from the cause. Such links are now skipped, so the text still renders —
minus the broken clickable span. The realistic trigger is a localised string
whose link substring has drifted out of the translated sentence, which makes this
a fix that only ever fires in non-English builds.

The URL-highlighting code is the one part of the toolbar the fork rewrites, and
this is the second release running that upstream has touched it. It replayed
against the two-row layout, the outlined address pill and the pinned extension
buttons without a conflict.

#### Tab groups lose their placeholder labels

The tab tray's group rows shipped with stand-in text on the overflow button and
its menu. The four strings are real now — a content description for the three-dot
button, and **Edit**, **Delete** and **Close** on the menu it opens — which also
means they are translatable, where the placeholders were not.

#### Upstream adoption

- **All 49 fork commits replayed onto the new tag without a conflict**, so every
  patch keeps the shape it had on 153.0.3 — nothing needed re-applying against an
  upstream refactor.
- The build counter resets on adoption, so this is `+001` on the new base.

### Upstream Firefox 153.0.4

#### What else upstream fixed

- **Walking session history can no longer loop forever** — when the entry list
  holds duplicates, the search for an adjacent entry could resolve back to the
  entry it started from and hand callers a cycle. It now skips itself when
  matching a parent's children by docshell ID.
- **The Nintendo webcompat intervention** is widened from a single host to every
  Nintendo domain.
- **Remote settings v2** becomes the default sync version on desktop, and the
  dropped v1 server URL is gone from `AppConstants`.
- **The Sports Widget toggle grew a test seam** — the World Cup end check in
  `HomeSettingsFragment` is now an injectable lambda, so the preference's
  visibility can be tested without moving the clock. Behaviour is unchanged.
- **A localisation sweep** across 48 locale string files in the Fenix app alone,
  plus a translation import from beta and refreshed remote-settings, mobile
  experiment and Merino manifest dumps.

Of the 16 upstream commits in this range, the remainder are desktop-only
(search-telemetry test coverage for single-page-app navigations) or CI
housekeeping (a flaky DuckDuckGo search UI test disabled). Everything
engine-side arrives as prebuilt GeckoView, so an artifact build takes it without
compiling.

## 153.0.3+005 — 2026-08-09

### 白い熊 火狐

A single fork-side feature; the upstream base is unchanged at Firefox **153.0.3**
(`FIREFOX_153_0_3_RELEASE`). Builds `+003` and `+004` were development steps on
the way to this one and were never released.

#### Local HTML files open in the browser

Tapping an `.html` file in a file manager never offered 白い熊 火狐 as somewhere to open
it. Two separate things stood in the way, at opposite ends of the browser.

The first is the manifest. Fenix claims `text/html` only for `http`/`https`
URLs, so the `ACTION_VIEW` intent a file manager sends — a `content://` URI from
its FileProvider, with the type set — matched no filter at all and the browser
never reached the chooser. Only `application/pdf` had a `content://` filter. The
fork now claims `text/html` and `application/xhtml+xml` over `content://` too,
written next to the PDF one it mirrors.

The second is the engine, and it is why the manifest change alone would have
produced an entry in the list that opens an empty tab. GeckoView's `content://`
protocol handler is deliberately PDF-only: the channel asks for the stream with
`Allow::PDFOnly`, and the Java side closes anything whose first bytes are not
`%PDF-`. That check is what the fork widens — it now also accepts a document the
provider declares as `text/html` or `application/xhtml+xml`. Everything else is
untouched: the channel never states a content type for PDFs either, so Gecko
sniffs the bytes exactly as before, and the caller's URI grant remains the only
access check.

The C++ that passes `Allow::PDFOnly` is out of reach — an artifact build ships a
prebuilt engine, and changing it would force a multi-hour compile. The check it
asks for, though, lives in the `geckoview` Java module, which compiles from
source alongside Fenix, so the fix stays inside artifact-build territory.

Routing the document through the `content://` URI rather than resolving it to a
`file://` path is a deliberate choice, not a shortcut. A `file://` URL would
have needed all-files access, and would have let any app on the phone name a
path for the browser to read; Android Components blocks the scheme outright for
that reason. Through `content://`, a caller has to hold the document and grant
read access to it, which is the permission model the feature should have.

Relative references inside the page — images, stylesheets, sibling pages —
resolve against the `content://` URI, so a saved page that carries a `_files`
directory beside it will show its text but not necessarily its images. A
self-contained page renders whole.

## 153.0.3+002 — 2026-08-07

### 白い熊 火狐

A single fork-side fix; the upstream base is unchanged at Firefox **153.0.3**
(`FIREFOX_153_0_3_RELEASE`).

#### Being signed in survives a failed profile fetch

Firefox Accounts publishes its signed-in state through `SyncStore`, and the
observer that fills that store dispatched the state only *after* fetching the
account profile — behind the same early return, so a null profile skipped both.
One failed fetch, and a cold start on a flaky network is enough, therefore left
the store at its initial `Unknown` for the whole life of the process. Every
consumer reads that as signed out.

What it looked like: the menu offered **Sign in**, and tapping it closed the
menu and did nothing else. That navigation goes to `TurnOnSyncFragment`, which
pops itself straight back off when an account already exists — and one did, the
whole time, in the account manager the menu never asked. Settings told the same
story from the other side, showing the **Mozilla account** layout placeholder
where the email belongs, next to the generic avatar. Nothing short of restarting
the browser could clear it, and a restart on the same bad network reproduced it.

The account is authenticated whether or not its profile can be fetched, so the
state is now dispatched before that network call. A failed fetch costs the
avatar and the email, not the session. A second change reopens the way back:
the profile-updated observer used to drop its update whenever the store held no
account yet — the exact state a failed fetch leaves behind — and now builds the
account from the profile instead, so a later refresh repairs the display in
place rather than needing the app restarted.

Every consumer of the store was checked before the old "authenticated implies a
known account" assumption was broken. The menu row and its avatar already fall
back to a generic label and icon; recent synced tabs, the bookmarks sync gate
and onboarding all key on the account object rather than the state, and are
unchanged. IP Protection reads the state alone, and now reaches *authenticated*
instead of sitting at *warming up*, which is the correct reading.

The fix lives in Android Components (`SyncStoreSupport`), so it is Kotlin-only
and stays inside artifact-build territory. Its unit tests move with it: the case
that asserted the old behaviour now asserts the new one, and a new case covers a
profile update against an empty store — 15 tests, no failures.

## 153.0.3+001 — 2026-08-06

### 白い熊 火狐

A pure upstream adoption: nothing on the fork side changed, so everything here
comes from Mozilla. Base: Firefox **153.0.3** (`FIREFOX_153_0_3_RELEASE`),
adopted from 153.0.1 — 153.0.2 was never tagged on the release branch, so the
jump is straight from `.1` to `.3`.

#### The address pill's domain highlighting stays in sync

The toolbar emphasizes the domain and fades the rest of the URL, and it measured
that text only when the field changed size. A URL whose text, text style or
viewport width changed without a resize therefore had the new domain's character
range applied to the previous layout, putting the emphasis and the fade in the
wrong place. The layout is now remeasured whenever any of the three changes, and
the scroll that brings the domain's end into view also re-runs when the
highlighted range itself moves.

This is the one upstream change that lands in the part of the toolbar the fork
rewrites; it replayed against the two-row layout, the outlined address pill and
the pinned extension buttons without a conflict.

#### Upstream adoption

- **All 43 fork commits replayed onto the new tag without a conflict**, so every
  patch keeps the shape it had on 153.0.1 — nothing needed re-applying against an
  upstream refactor.
- The build counter resets on adoption, so this is `+001` on the new base.

### Upstream Firefox 153.0.3

#### What else upstream fixed

- **Media from a Blob plays and seeks again** — same-process blob URL data is
  fetched directly instead of being shipped over IPC, which fixes decoding and
  seeking a Blob read from CacheStorage, and playing a video rebuilt from an
  `ArrayBuffer`.
- **The crash helper exits cleanly** when its Android rendezvous is missed,
  instead of lingering after the process it was waiting for is gone.
- **Google Lens** drops its `uploadByUrl` endpoint, so image search uploads take
  a single path.
- **The devtools inspector** no longer crashes when its listener lookup returns
  dead wrappers.
- **A broad localisation sweep** through the Fenix strings — around 60 locales
  touched, with Uyghur and Tajik gaining substantial coverage — plus refreshed
  add-on blocklist bloom filters and remote-settings dumps.

The rest of the 37 upstream commits are desktop-only (the Smart Window
assistant, Windows drag-and-drop and MAR update packaging) and never reach an
Android build. Everything engine-side arrives as prebuilt GeckoView, so an
artifact build takes it without compiling.

## 153.0.1+004 — 2026-08-04

### 白い熊 火狐

First published build on the 153.0.1 base, and the one that fixes handing a link
to another app. Base: Firefox **153.0.1** (`FIREFOX_153_0_1_RELEASE`), adopted
from 153.0.

#### The system chooser no longer loops

Following an `f-droid.org` link with Droid-ify installed raised the system's
"choose an app" dialog two or three times in a row, and the page that finally
arrived was blank. Freezing the other app was the only way through.

Android Components identifies the platform's activity chooser by the literal
package name `android`. EMUI answers with
`com.huawei.android.internal.app/.HwResolverActivity` instead, which fails that
comparison and is therefore taken for a real handler: its component is written
into the intent, and its application label — **System Share** — is offered as
the app to open the page in. Launching that component draws the chooser, which
lists 白い熊 火狐 as a destination for a link the browser is already showing;
picking it there re-enters through the intent receiver into a new tab, whose
redirect hop resolves exactly the same way and asks again. The load cancelled
for the handover is left with nothing to resume it, and that is the blank page.

The chooser is now identified by the absence of an `IntentFilter` match — every
genuine handler carries one and no chooser does — so any vendor's chooser is
caught, not just AOSP's. The best real handler is then targeted directly, with
our own package excluded from that choice; the existing self-exclusion only
guarded the branch where a default app had already been set. A link with one
external handler opens straight in it, and nothing offers the browser a page it
is already displaying.

#### Open in app, from the custom tab menu

A link followed from another app lands in a custom tab, whose menu could only
pass the page onwards to the browser itself. The app that actually claims the
link now appears there by name, so it is one tap either way instead of a detour
through 白い熊 火狐 and the main menu.

A custom tab carries its own URL, unrelated to the browser's selected tab, so
the menu item and the middleware behind it both resolve the app link by custom
tab session id rather than reading whichever tab the browser had selected.

#### Build counter padded to three digits

Version names, and so APK filenames, now read `153.0.1+004` rather than
`153.0.1+4`, so builds sort in build order in `~/tmp`, in the phone's file
manager and on the releases page. The stored property stays a plain integer, and
releases already published keep the names they went out under.

#### Upstream adoption

- **All 38 fork commits replayed onto the new tag without a conflict**, so every
  patch keeps the shape it had on 153.0 — nothing needed re-applying against an
  upstream refactor this time.
- **Upstream's fixes are engine-side**: screen handling reworked across every
  platform widget backend (`ScreenHelperAndroid` among them), the vendored
  `memmap2` crate updated, and app-provided search-engine configuration — plus a
  broad localisation sweep through the Fenix strings. An artifact build takes
  all of that as prebuilt GeckoView rather than compiling it.

### Upstream Firefox 153.0.1

Rebased onto `FIREFOX_153_0_1_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/153.0.1/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/153.0.1/releasenotes/> (Android).

## 153.0+6 — 2026-07-31

### 白い熊 火狐

Two follow-ups to the automation contract: the browser now states which backup
items start ticked instead of leaving the caller's picker to assume it, and a
running export can be stopped from outside. Base: Firefox **153.0**
(`FIREFOX_153_0_RELEASE`).

#### The picker's `on` / `off` column

- **`LIST_CATEGORIES` answers a fourth field.** Each line is now
  `id⇥label⇥parent⇥on|off`, the contract's optional positional field for whether
  an item starts ticked in the caller's picker — which 自由作業盤's 保存復元
  project redraws from this reply every time it is opened. The field is optional
  and absent means `on`, so nothing that already read the old two-field reply
  breaks; the ids, labels and their order are unchanged.
- **Every category here is `on`.** The `off` flag is for something large,
  derived and re-creatable — a regenerable thumbnail cache, downloaded map tiles
  — and this browser exports none of that. Sending the field anyway is the
  point: it is the app stating a default rather than the picker assuming one,
  and any category added later inherits a field that is already there.
- **Nothing here nests**, so the parent field goes out empty — the third field
  is present but blank, as the positional format requires.
- **The in-app Export / Import sheet seeds its checkboxes from the same flag**,
  so the panel 白い熊 sees on the phone and a sister app's picker open on one
  answer rather than two independently maintained ones.

#### Cancelling a running export

- **`shiroikuma.kako.action.CANCEL_EXPORT`** is a third action on the same
  exported receiver. It was added to the contract after a cancelled export in
  another app carried on to the end and delivered a backup that had been
  stopped: a 中止 button that only stops listening does not stop anything.
- **It is on the receiver, not on a service, because a service cannot be
  reached.** A stop path living on an app's own service is
  `android:exported="false"` — correctly so — and a third-party caller cannot
  start it, which is how an app ends up with working stop buttons that the
  automation batch cannot press.
- **Token-gated like the others, and fire-and-forget.** It answers nothing at
  all — not `OK:`, and not even a bad-token error. Arriving when nothing is
  running, or after the export has already finished, it is a silent no-op:
  not an error, not a reply, not a crash. An optional correlation id selects
  which run to stop; absent, it stops whatever is running.
- **The export unwinds at the next category boundary.** The cancel flips a
  `@Volatile` flag that the write loop reads between categories, so nothing is
  killed, no thread is interrupted mid-`write()`, and no process exits.
- **The cancelled run answers its own request with `ERROR:cancelled`**, through
  the normal reply channel and under the same single-fire guard that prevents a
  success and an error both firing. It is sent even though the canceller may
  have stopped listening, because that reply is what proves the run ended
  rather than carrying on unseen.

#### The archive is now written under a `.part` name

- **Exports write `<name>.zip.part` and take the final name only once the ZIP is
  whole.** A cancel — or any failure — deletes the partial in the same `finally`
  that handles every other error, so a stopped export leaves the backup
  directory **exactly as it found it**: no short archive that looks like a
  backup, no stray `.part`. The "last export" query never matches a `.part`
  either. A cancel landing in the closing moments still counts as a cancel:
  the flag is checked once more before the file is put into place.
- **The partial is created as `application/octet-stream`.** Given a display name
  that does not end in `.zip`, a storage provider appends the MIME type's own
  extension and hands back `<name>.zip.part.zip` — which is not the file
  anybody asked for.
- **A provider that refuses to rename falls back to a copy.** Renaming is
  optional for a document provider, so rather than losing an export that ran all
  the way to the end, the finished `.part` is copied to the final name and
  removed.

## 153.0+5 — 2026-07-25

### 白い熊 火狐

The browser joins 白い熊's cross-app backup batch: a sister automation app can
now trigger this export headlessly and be told exactly what was written. Base:
Firefox **153.0** (`FIREFOX_153_0_RELEASE`).

#### Major features

- **The sister-app state-export automation contract.** A new exported broadcast
  receiver answers `shiroikuma.kako.action.EXPORT_STATE` and
  `shiroikuma.kako.action.LIST_CATEGORIES`, the wire shape every 白い熊 app
  speaks, so 自由作業盤's 保存復元 project can back up the whole family in one
  run. `EXPORT_STATE` runs the existing category ZIP export with no Activity and
  no interaction; `LIST_CATEGORIES` enumerates what can be exported so the
  caller can render a picker. One request writes exactly one ZIP.
- **A token is the gate, because the caller cannot hold a permission.** A master
  switch — **off** until it is turned on — plus a 24-byte `SecureRandom` secret,
  hex-encoded, generated lazily on first read and compared in constant time with
  `MessageDigest.isEqual`. It lives in its own SharedPreferences file, which is
  not one of the files the export reads, so the token can never travel inside a
  backup ZIP. A disabled switch and a wrong token are reported as distinct
  errors, because they debug differently.
- **The reply is a fresh broadcast, and nothing else.** EMUI will not reliably
  carry a live Binder into another app's manifest receiver and severs the
  ordered-broadcast result channel between third-party apps, so `ResultReceiver`,
  `PendingIntent`, `Messenger` and `setResultData` are all unusable here. The
  receiver replies with a plain broadcast carrying
  `FLAG_INCLUDE_STOPPED_PACKAGES` — without which a backgrounded caller never
  hears the answer — echoing the caller's correlation id verbatim and reporting
  `OK:<absolute path>|<bytes>|<human size>|<n> categories`. Exactly one terminal
  reply per request, guarded by an `AtomicBoolean` so an asynchronous success and
  a synchronous error can never both fire. The byte count and the display size
  are computed here, since the caller cannot stat the file.
- **Progress reports real counts, never a percentage.** While exporting, the
  receiver broadcasts `区分 3/8 — Fonts` alongside structured `current`, `total`
  and `unit` extras, throttled to at most one every 500 ms with the closing one
  always sent.
- **The export core is called, not copied.** `KakoExim.export()` gained an
  `onProgress(done, total, label)` hook and is now driven by two thin callers —
  the Export/Import panel and this receiver — rather than being duplicated for
  automation. Broadcast delivery is held open with `goAsync()` while the work
  runs on an IO dispatcher, since the export walks Places, the logins store and
  the autofill store before writing.
- **The two automation rows live inside the Export/Import section**, directly
  below the export-directory box and the panel row: the master switch with a
  one-line explanation, and a token row showing the secret abbreviated
  (`80922d8c…4c49a87c`) that copies it in full on tap and carries a
  **Regenerate** action warning that pasted copies must be updated. It is a
  backup feature, so it sits where backup already sits — identically in every
  sister app.

#### Export format & behavior

- **Backups follow the family file-name convention.** Every archive the fork
  writes — from the panel as much as from automation — is now
  `shiroikuma-kako_<yyyy-MM-dd_HH-mm-ss>.zip`: no version, no `-export` infix,
  no decoration. 白い熊 keeps every app's backups in one directory, so they must
  sort and read uniformly. The "last export" query still recognises the older
  `shiroikuma-kako-<version>-export_*.zip` names, so previously written backups
  stay visible.
- **Category ids are the stable ones the archive already used.** A category's id
  is now the bare `kako_ui` / `fonts` / `extensions` / `app_settings` /
  `bookmarks` / `logins` / `credit_cards` / `addresses` that `manifest.json`
  lists and the automation `items` extra accepts, with the `<id>.json` ZIP entry
  derived from it. The entry names are unchanged, so archives written by earlier
  builds import exactly as before.
- **The manifest records the app version** that produced the archive, alongside
  the format, version, package, timestamp and category list.
- **Categories are written in a fixed order** — the declaration order, not the
  order the caller happened to select them in — so two exports of the same
  selection read identically.

#### Packaging

- **`MANAGE_EXTERNAL_STORAGE` is declared**, as in the sister apps, so the
  contract's directory override can be honoured with plain file I/O. Android
  only grants it by hand, so turning the automation switch on offers to open
  that settings screen; until it is granted the export falls back to the
  configured SAF directory, and says `no-storage-access` rather than writing
  somewhere the caller did not ask for.

## 153.0+4 — 2026-07-25

### 白い熊 火狐

New upstream major and the fork's first backup feature. Base: Firefox
**153.0** (`FIREFOX_153_0_RELEASE`), adopted from 152.0.6.

#### Major features

- **Export / Import — the whole profile, by category.** A new first section on
  the 白い熊 火狐 UI page. A SAF export directory is chosen once and kept in its
  own SharedPreferences file, so the setting itself never travels inside an
  export; the page queries that directory on every opening for the newest
  `shiroikuma-kako-*.zip` and shows its timestamp. The panel lists eight
  categories, all selected by default: 白い熊 UI (colours · borders · toolbar),
  fonts, extensions, Firefox settings, bookmarks, saved passwords, credit cards
  and addresses.
- **The archive is plain, readable JSON in a ZIP** — one pretty-printed file per
  category plus a `manifest.json` and the raw font files. No databases, no
  serialized objects, no opaque blobs. Preferences serialize as a typed
  `key → {t, v}` map (boolean/int/long/float/string/string-set).
- **Restores merge, never wipe.** A preference absent from the export keeps its
  current value, so a partial archive cannot strip settings it never carried.
  Device-local and ephemeral keys (telemetry ids, experiment state, install and
  migration stamps, CFR counters, the one-time yellow-migration flag) are
  excluded in both directions.
- **Every installed extension travels, not just the pinned ones.** Each
  non-built-in add-on is recorded with its enabled and private-browsing state,
  alongside the pinned toolbar order and the custom AMO collection (both moved
  out of the general settings into this category). A restore re-installs each
  missing add-on from its AMO listing — looked up by id, so it works whatever
  collection is configured — and re-applies the recorded state.
- **The restore answers Gecko's install permission prompt itself.** Gecko parks
  that prompt in the browser store and stalls the install until it is answered;
  Fenix's own prompt UI is bound to the browser and home screens, which are
  stopped while the UI page is up, so nothing else ever would. The grant is the
  one the backup recorded — data-collection consent is never given on the user's
  behalf. Installs run one at a time (the store holds a single prompt) on the
  main thread, because the AddonManager calls land in GeckoView's
  `WebExtensionController`, which asserts a Handler thread.
- **Personal data stores.** Bookmarks export as one subtree per Places root and
  merge back under the matching live root — whole folders through the bulk
  `insertTree`, loose items individually. Saved logins restore through `addMany`
  and credit cards through the storage's own encryption, so a single malformed
  row cannot abort a restore. Passwords, card numbers and postal addresses can
  only travel as plaintext inside the ZIP; each carries a red warning under its
  checkbox saying so.

#### UI & theming

- **The UI page adopts the kxkb look.** Section headings are 20 sp bold accent
  titles underlined exactly as wide as their own text (a `match_parent` rule
  inside a `wrap_content` column), sub-headings 17 sp with thinner underlines.
  Top-level sections are separated by 1 px full-width hairlines — none before
  the first. Rows follow the 36/54/72/90 dp indent ladder at 16 sp with 13 sp
  values, and colour swatches become 38 dp rounded squares.
- **Export/Import panel styling** follows the Kōjiki flow with the ArcaneChat
  button line: a bordered, tappable directory box, thin 40 %-alpha dividers, and
  black stadium pills with an accent stroke — Cancel alone on the left in the
  neutral slot, Import and Export grouped on the right, claimed after `show()`
  so they never auto-dismiss the panel.
- **The no-directory message is red** and becomes ordinary text once a directory
  is set; "no export yet in this directory" is red too.
- **Success closes the whole chain.** The yellow-framed result dialogs dismiss
  everything beneath them: OK after an export, and "Later" after an import,
  close the info dialog, the panel and the UI page together; "Restart now"
  relaunches the launcher task and ends the process so every cache is rebuilt.
  Failures ("Export failed…", "No categories selected.") toast and leave the
  panel open with the selection intact.

#### Upstream adoption

- **Adopt upstream Firefox 153.0** — new major; the rebase re-applied each fork
  commit's intent onto upstream's refactors rather than forcing the old patch
  shape:
  - `SecretSettingsFragment`: upstream hoisted `context.settings()` into a local
    and added tab-groups drag-and-drop and onboarding gates (opened like the
    rest); the removed `allow_settings_search` block was dropped.
  - `app/build.gradle`: upstream moved version wiring to the new `onVariants`
    API — the kako `versionName` override now lives in that block.
  - Menu and tab-strip chrome: upstream renamed the card shape and fill tokens
    (`MaterialTheme.shapes.extraSmall`, `surfaceBright`); `kakoMenuCard` and the
    banner border were re-applied on them.
  - `AcornColors` was slimmed upstream — `layer3`, `ripple`, `tabActive` and
    `tabInactive` are gone. Tab-strip fills now come from the fork slots through
    a new `TabStripColors.default()` override, with upstream's gradient as the
    fallback when the 白い熊 UI is switched off.
  - The `Context.settings()` extension was removed upstream; every fork call
    site now uses `components.settings`.
  - `FindInPageIntegration`: upstream added its own `findInPageHeight`
    parameter, so the single-row height moved to the `BaseBrowserFragment` call
    site.
  - `NeutralButton`: the surface/outline restyle re-applied on upstream's new
    Material 3 outlined-button parent.

### Upstream Firefox 153.0

Rebased onto `FIREFOX_153_0_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/153.0/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/153.0/releasenotes/> (Android).

## 152.0.6+1 — 2026-07-16

### 白い熊 火狐

Upstream-base update; the fork feature set is unchanged from 152.0.4+1. Base:
Firefox **152.0.6** (`FIREFOX_152_0_6_RELEASE`), adopted via 152.0.5.

#### Upstream adoptions

- **Adopt upstream Firefox 152.0.5** — point release; one rebase conflict
  (upstream added an import next to the kako-border import in
  SecretSettingsFragment; both kept).
- **Adopt upstream Firefox 152.0.6** — point release; conflict-free rebase.
- Both carry upstream's security and stability fixes on the 152 branch; the
  `release` mirror stays byte-identical to upstream.

### Upstream Firefox 152.0.6

Rebased onto `FIREFOX_152_0_6_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/152.0.6/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/152.0.6/releasenotes/> (Android).

## 152.0.4+1 — 2026-07-03

### 白い熊 火狐

First published release. Base: Firefox **152.0.4** (`FIREFOX_152_0_4_RELEASE`).

#### Major features

- **Custom AMO extension collections on the release channel** — the fork's
  defining patch. `customExtensionCollectionFeature` is forced on, so the
  custom-collection override appears in settings and is honored when building
  the AMO add-ons provider. Collection extensions are AMO-signed, so release
  GeckoView signing enforcement is never tripped.
- **about:config enabled** on release (`aboutConfigEnabled(true)` in
  GeckoProvider).
- **Full secret-settings menu** on release: the per-preference
  `isNightlyOrDebug` visibility gates in SecretSettingsFragment are opened
  (still reached the stock way — five taps on the About logo). Gates that
  change *behavior* rather than availability (telemetry endpoints,
  secure-state-at-rest, force-insecure, font enumeration) are deliberately
  left stock.
- **The 白い熊 火狐 UI page** — pinned at the top of Settings and opened by
  long-pressing the menu button (home or browser screen):
  - Settable color-slot theme, seeded pure black `#000000` / pure yellow
    `#FFFF00`, with two-tier resolution (explicit per-slot override, else
    inheritance from foundation slots). Compose surfaces (home, toolbar,
    menus, tab tray) restyle live via a revision-counted dynamic palette;
    classic XML screens get a static theme overlay.
  - External font import (ttf/otf via the system file picker): family,
    weight, and a 70–160% size scale rebuild the app-wide typography through
    a new android-components `acornTypographyOverride` hook. Font options
    render in their own glyphs; weights in their own weight.
  - Border-thickness sliders for all five border kinds, stepping by 0.5 dp.
  - Confirm-guarded reset to the seeded defaults.
- **Pinned extension buttons on the toolbar** — desktop-style: each
  extension with a browser action gains an add-to/remove-from-toolbar row in
  its settings screen. Toolbar buttons show the extension's real
  browser-action icon (multicolor preserved, puzzle-piece fallback,
  tab-specific overrides, disabled/private-tab exclusions), sized by a
  16–48 dp icon-size slider. Reorder by long-press (move left/right/remove
  popup) or a drag-to-reorder dialog in the UI page; taps dispatch the real
  browser action (listener or popup).
- **Two-row toolbar** (toggleable, default on): navigation, reload and the
  address pill on the first row; new tab, pinned extensions, a
  manage-extensions button, tab counter and menu on a right-aligned second
  row carried as first-class toolbar state. Viewport height and fragment
  margins account for the extra 48 dp; both rows hug the screen with 4 dp
  edge padding and the back/forward/reload targets overlap 8 dp into one
  tight cluster.

#### UI & theming

- **Traced chrome instead of grey fills** (Nightly-style separation, drawn
  as yellow line art on black): outlined address pill, a settable rule along
  the toolbar's top edge, traced menu cards and library tiles, and
  slot-driven buttons (black fill, accent text, traced outline).
- **Tab-strip block design**: inactive tabs merge into one rectangular block
  with continuous rails and single shared separators; only the active tab
  carries a discrete thicker accent border.
- **Menu groups share separators** — one traced outline per group, one line
  between neighbours, instead of stacked double borders.
- **Kako-framed alert dialogs everywhere**: a 2 dp yellow ring with
  Material's own corner radius stamped exactly on the dialog panel, applied
  across ~30 Fenix call sites and — via an app-wide fragment watcher — on
  the web-content prompts from mozilla-components (JS alert/confirm, repost
  warning, HTTP auth, choice menus) that no call site can reach.
- **Snackbars restyled to the kako flash look** — menu-background fill,
  slot-driven text/action colors, traced outline (was a solid yellow M3
  inverse-surface bar).
- **True-black windows**: the homepage edge-to-edge feature no longer resets
  the window background to grey behind the theme overlay; window and
  status-bar strip stay on the background slot.
- **Kako branding on home and About**: the line-traced logo replaces the
  wordmark fox, the app name is drawn in the text slot, and the
  private-mode mask is yellow-on-black.
- **Destructive buttons stay monochrome** (`colorError` maps to yellow) and
  NeutralButton is restyled to surface colors with a 1 dp outline stroke.
- **Pure-yellow default with one-time migration**: defaults flipped from
  material yellow `#FFEB3B` to pure `#FFFF00`; installs that had persisted
  the old yellow are migrated once at startup, preserving alpha.
- Add-on install/permission dialogs keep the KakoButton style instead of a
  yellow-on-yellow confirm pill; toolbar menu icons tinted with textPrimary.

#### Identity & packaging

- `applicationId shiroikuma.kako`, display label **白い熊 火狐** — installs
  side-by-side with stock Firefox/Beta/Nightly. Upstream's shared user id is
  dropped (it would fail signature checks against Mozilla-signed builds).
- `arm64-v8a` only.
- **Launcher icon**: the Nightly fox line-traced in yellow on black
  (master SVGs in `tools/kako/icon/`), rendered to adaptive per-density
  foreground PNGs and legacy round/square webp mipmaps; fox scaled to 63% of
  the canvas for breathing room. The monochrome themed-icon layer keeps
  upstream's silhouette.
- **Honest versionName**: release builds report `<base>+<build>` (e.g.
  `152.0.4+1`) to the package manager instead of upstream's channel-suffixed
  string, matching the APK filename.
- Family versioning: `customBaseVersionName` mirrors the upstream base tag;
  `customBuildNumber` increments per build and resets on each upstream
  adoption.

#### Fixes & behavior

- **Fixed an intermittent background crash** (IllegalStateException:
  “Fragment BrowserFragment not attached to a context”) when closing all
  tabs, exiting, or backgrounding: the toolbar middleware's extension
  icon-load suspends through a non-cancellable GeckoResult await; it now
  honors cancellation right after the load instead of running on into a
  detached fragment.
- **Fixed pinned extension buttons missing after cold start**: the toolbar
  middleware now observes the extension registry and rebuilds the trailing
  actions on every change (also covering install/uninstall/enable/disable).
- **Fixed extension toolbar icons flooded solid yellow**: untinted compose
  toolbar ActionButtons now resolve to an unspecified tint so multicolor
  extension icons render as themselves.
- **`./mach build` no longer aborts on a case-sensitive
  `~/.gradle/gradle.properties`**: the 152.0.4 bootstrap parses it with
  configparser, which lowercases keys (collides keys differing only in case)
  and reflows the file on write; the fork reads it case-sensitively and skips
  rewriting when nothing changed.

#### Upstream adoptions

- 151.0.4 → 152.0 → 152.0.1 → **152.0.4**, rebased tag-to-tag with the
  `release` branch kept a byte-identical upstream mirror.

#### Tooling (repo-side, not in the APK)

- `tools/kako/`: mozconfig (artifact mode, aarch64), build-number bump
  script, icon masters.
- Claude Code skills: the build+sign+deliver pipeline (`kako-build`), the
  upstream adoption procedure (`upstream-new-version`), and auto-delivery of
  fresh builds to the connected phone or the `skhw` host (`/after-build`).

### Upstream Firefox 152.0.4

Rebased onto `FIREFOX_152_0_4_RELEASE`. Upstream’s notes:
<https://www.mozilla.org/en-US/firefox/152.0.4/releasenotes/> (desktop),
<https://www.mozilla.org/en-US/firefox/android/152.0.4/releasenotes/> (Android).
