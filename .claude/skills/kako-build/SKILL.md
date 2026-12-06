---
name: kako-build
description: Build, sign, and deploy 白い熊 火狐 (shiroikuma.kako) — the Firefox fork, both the Android APK and the desktop deb. Use for any build, signing, versioning, APK/deb output, or adb-push task in this repo.
---

# kako-build — 白い熊 火狐 build pipeline

## Two products (hard rule)

This tree builds **both** Firefox for Android and Firefox for Desktop. They share
one upstream tag, one version literal and one build counter, and differ only in
mozconfig and objdir:

| Product | mozconfig | objdir | Output in `~/tmp/` |
|---|---|---|---|
| Android (Fenix) | `tools/kako/mozconfig-android-src` | `objdir-kako-src` | `shiroikuma-kako_<ver>_arm64-v8a.apk` |
| Desktop (Linux amd64) | `tools/kako/mozconfig-desktop` | `objdir-kako-desktop` | `shiroikuma-kako_<ver>_amd64.deb` |

`tools/kako/mozconfig` (objdir `objdir-kako`) is the old Android artifact build. It is
kept for reference and is **not** what ships: its prebuilt application-services carry Glean.

Build the product(s) the change touches — and on an **upstream adoption, always
build BOTH**, never the APK alone. Burn the counter once and pass the same
`<ver>` to the deb script with `--version`.

## Identity

| Fact | Value |
|---|---|
| Upstream | `mozilla-firefox/firefox` (monorepo; Fenix at `mobile/android/fenix`, desktop at `browser/`) |
| Channel tracked | **release** (tags `FIREFOX_<v>_RELEASE`, 4-week cadence) |
| `applicationId` | `shiroikuma.kako` |
| Label | 白い熊 火狐 |
| ABI | `arm64-v8a` only (Android); `amd64` (desktop) |
| Branches | `release` = upstream mirror; `custom` = all fork commits |
| Keystore | `~/.android-keystores/kako-custom.jks`, alias `kako`; password read from `~/.android-keystores/kako-custom.pw` |
| Desktop profile | `~/.mozilla/kako` (via `MOZ_APP_BASENAME`), WM class `kako` |

## The customization commits on `custom`

Layered over the upstream release tag, in this order (keep them small — they
are the rebase watch-points):

1. **Side-by-side identity** — `applicationId shiroikuma.kako`, label
   白い熊 火狐, arm64-only. Files: `mobile/android/fenix/app/build.gradle`,
   Fenix `strings`/manifest placeholders.
2. **Channel gates open** — custom add-on collection setting, secret
   settings, about:config enabled on the release channel. Files: Fenix
   `Config`/`FeatureFlags` checks (`isNightlyOrDebug` sites) under
   `mobile/android/fenix/app/src/main/java/org/mozilla/fenix/`.
3. **Launcher icon** — black/yellow line-traced Nightly fox; master SVGs in
   `tools/kako/icon/`; rendered into Fenix mipmaps/adaptive-icon drawables.
4. **Versioning + tooling** — `tools/kako/` (bump script, build number file,
   this skill set, CLAUDE.md).

## Versioning (family convention — same as appmanager)

Two keys appended to the repo-root `gradle.properties`:

```
customBuildNumber=<n>        # bumped by tools/kako/bump-build.sh on every dev build
customBaseVersionName=151.0.4  # mirrors the upstream base tag; bump manually on each upstream adoption
```

`tools/kako/bump-build.sh` increments `customBuildNumber` by 1 and prints the
full version `<base>+<n>` (gaps from aborted builds are fine). The APK name
embeds both. The counter **resets on each upstream adoption**: when
`upstream-new-version` adopts a new tag, set `customBuildNumber=0` and update
`customBaseVersionName` by hand in the same commit that resolves the rebase, so
the new version's first build is `<newbase>+1`.

The Android `versionCode` follows the version (161.0.1+002):
`2020000000 + (major - 161) * 100000 + minor * 10000 + patch * 1000 + counter`, computed in
`mobile/android/fenix/app/build.gradle`. It rises with every build and every adoption, so
resetting the counter is safe; the build fails when minor or patch exceeds 9 or the counter
999. Read it back with `aapt2 dump badging` and compare it with the previous build's.

## No trackers (hard rule, 白い熊 2026-09-06)

The APK contains **zero trackers**: Adjust and Sentry are deleted at source, Glean is
stripped from Fenix, android-components, longfox and the vendored application-services,
and `lib-crash`'s two upload services are gone. An upstream adoption drags all of it back
in. The full account is in CLAUDE.md, "No trackers, ever". Check the dex of every build —
every name, not Glean alone:

```bash
APK=~/tmp/shiroikuma-kako_<ver>_arm64-v8a.apk
for c in mozilla/telemetry/glean com/adjust/sdk io/sentry \
         mozilla/components/lib/crash/service/SendCrashReportService \
         mozilla/components/lib/crash/service/SendCrashTelemetryService; do
  printf '%-58s %s\n' "$c" "$(unzip -p "$APK" 'classes*.dex' | grep -c -a -o -F "$c")"
done                                                  # every count must be 0
```

The judge is 応用管理's trackers pill on the app's page; the grep finds only what it is told.

**Verify by launching, never by scanning** — 155.0.1+006 scanned clean and force-closed on
start. **But never install a build yourself**: push it, ask 白い熊 to install it, then run
the launch check of CLAUDE.md (force-stop, start, no crash notification, a pid, a page).

Two traps: `~/.mozbuild/nimbus-fml/nimbus-fml` is a stub that panics (rebuild it from
`third_party/application-services/components/support/nimbus-fml`), and deleting telemetry
statements by receiver silently eats real code — a `measure {}` block's contents, or a name
like `TabsTray` that is both a metrics category and a composable. Audit removals against
the original.

## Build pipeline (Android: Gecko and application-services compile from source)

`./mach build` takes about 16 minutes from a warm objdir, `fenix:assembleRelease` 3–6.

**Run every build as a transient systemd user unit**, never as a harness background task —
those are killed under long builds. The script writes an exit marker; watch the marker file
and the log's age, never `systemctl is-active`:

```bash
systemd-run --user --unit=kako-<name> --collect --working-directory=$PWD /bin/bash <script>
```

```bash
# from the repo root, OUTSIDE the sandbox (mach and gradle write to ~/.mozbuild and ~/.gradle)
export MOZBUILD_STATE_PATH=$HOME/.mozbuild
export MOZCONFIG=$PWD/tools/kako/mozconfig-android-src

FULLVER=$(tools/kako/bump-build.sh)       # bumps customBuildNumber, prints e.g. 161.0.1+002

env -u CLAUDECODE ./mach build            # Gecko, application-services
env -u CLAUDECODE ./mach gradle fenix:assembleRelease

# A change to Kotlin, Java or resources only, at the same upstream revision: skip
# `./mach build` and run the gradle task alone. `./mach build` is needed after an
# upstream rebase, a mozconfig change, or a change to the engine (C++, Rust, the
# JavaScript modules under mobile/shared and toolkit).

# Gradle debug-signs the release build; apksigner below replaces that signature.
APK=objdir-kako-src/gradle/build/mobile/android/fenix/app/outputs/apk/release/fenix-arm64-v8a-release.apk
OUT=~/tmp/shiroikuma-kako_${FULLVER}_arm64-v8a.apk
[ -e "$OUT" ] && exit 1                   # never overwrite a build
BT=~/.mozbuild/android-sdk-linux/build-tools/36.1.0
W=$(mktemp -d)

$BT/zipalign -p -f 4 "$APK" "$W/aligned.apk"
# --ks-pass alone, never --key-pass as well (see CLAUDE.md, Keystore).
$BT/apksigner sign --ks ~/.android-keystores/kako-custom.jks \
    --ks-key-alias kako \
    --ks-pass file:$HOME/.android-keystores/kako-custom.pw \
    --out "$W/signed.apk" "$W/aligned.apk"
$BT/apksigner verify "$W/signed.apk"
cp "$W/signed.apk" "$OUT"

# Expect shiroikuma.kako / 白い熊 火狐 / arm64-v8a, and a versionCode above the last build's:
$BT/aapt2 dump badging "$OUT" | grep -E "^package|application-label:|native-code"

# Then the tracker check above, and delivery through the global /after-build skill:
# it runs /adb-check (all of its steps, the phone's present Wi-Fi address included)
# and pushes once. Never ask first, never install.
```

## Desktop pipeline (full compile — NOT artifact mode)

```bash
export MOZBUILD_STATE_PATH=$HOME/.mozbuild
export MOZCONFIG=$PWD/tools/kako/mozconfig-desktop   # own objdir: objdir-kako-desktop

./mach build          # full compile against the DISTRO toolchain (clang-20)
./mach package-multi-locale --locales en-US ja   # English + Japanese → objdir-kako-desktop/dist/kako-*.linux-x86_64.tar.xz
                      # (needs ~/.mozbuild/l10n-central; never follow it with a plain ./mach package)

# Reuse the number the APK already burned; omit --version to take a fresh one.
tools/kako/deb/build-deb.sh --version "$FULLVER"
# → ~/tmp/shiroikuma-kako_<ver>_amd64.deb
```

Why it is not an artifact build: `mach bootstrap` cannot help here — every real
toolchain comes from a taskcluster index lookup that will not resolve from a
release-tag checkout carrying our own commits. Hence `--disable-bootstrap` and an
explicit `clang-20` (Tuxedo's default clang is 18; Firefox wants ≥ 19). Engine
changes are therefore **in** scope for desktop, unlike Android.

The deb is a desktop artifact: 白い熊 installs it with `dpkg -i` / `apt install`.
It is **never** pushed to the phone — `/after-build` delivery covers the APK only.

## Standing rules

- **Always build after changes** — bump, assemble, sign, verify, copy to
  `~/tmp/` — without being asked. A task is unfinished until the artifact is
  on disk. Build failure → stop, surface the error verbatim.
- **An upstream adoption builds BOTH products.** Never rebuild only the APK
  and report the version adopted; the desktop must not be left on an older
  base than the Android one.
- **Read the log, not the exit status, after `./mach build`.** A merge-day
  clobber requirement prints "The CLOBBER file has been updated", builds
  nothing, and still exits 0. Fix with `./mach clobber`, per objdir.
- **Run `./mach` with `env -u CLAUDECODE`** — under Claude Code mach suppresses
  the real compiler errors, so a failure reads as an empty success.
- **Deliver automatically via `/after-build`** — after every successful build,
  invoke the global `/after-build` skill without asking. It runs `/adb-check`
  UNSANDBOXED, then `/adb-push` to `/sdcard/tmp/` if the phone is connected,
  otherwise `/scp` to `skhw`, announcing what landed. No transfer prompt, no
  "phone connected?" question. Run `/adb-check` itself rather than a chain written
  by hand: on 2026-12-06 a hand-written one left out the phone's present Wi-Fi
  address and pushed 128 MB through the tunnel.
- **Never install a build on the phone.** Push it; 白い熊 installs.
- **Never `git push`** without an explicit go-ahead.
- Engine changes are in scope for both products — both compile from source —
  but each one is a watch-point at the next adoption; keep them few and record
  them in CLAUDE.md.
