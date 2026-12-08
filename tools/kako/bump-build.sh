#!/usr/bin/env bash
# Raise the build numbers in the repo-root gradle.properties and print the new full
# version "X.Y.Z+NNN" (counter zero-padded to three digits, so that build lists sort
# in build order; the stored property stays a plain int).
#
# 白い熊's fork rules (~/.claude/skills/up/RULES.md, section 3):
# - BUILD_NUMBER is the counter. It starts again at 0 on every new base: when
#   customBaseVersionName (set by "up" to the adopted upstream version) differs from
#   BUILD_NUMBER_BASE, the counter becomes 0 and BUILD_NUMBER_BASE takes the new
#   base, so the first build of a new version is "<base>+000". Otherwise it rises by 1.
# - FORK_VERSION_CODE is the Android versionCode. It rises by 1 with every build,
#   is never reset and is not computed from anything.
# Run it once per build, and hand the printed version to the deb script, so both
# products carry one number.

set -euo pipefail

die() { printf 'error: %s\n' "$*" >&2; exit 1; }

SCRIPT_DIR=$(cd "$(dirname "$0")" && pwd)
REPO_ROOT=$(cd "$SCRIPT_DIR/../.." && pwd)
GP="$REPO_ROOT/gradle.properties"

[[ -f "$GP" ]] || die "gradle.properties not found: $GP"

prop() { grep -oP "^$1=\\K.+" "$GP" || die "$1=<value> line not found in $GP"; }
setprop() { sed -i "s|^$1=.*\$|$1=$2|" "$GP"; }

base=$(prop customBaseVersionName)
counted=$(prop BUILD_NUMBER_BASE)
current=$(prop BUILD_NUMBER)
code=$(prop FORK_VERSION_CODE)
[[ "$current" =~ ^[0-9]+$ ]] || die "BUILD_NUMBER is not a number: $current"
[[ "$code" =~ ^[0-9]+$ ]] || die "FORK_VERSION_CODE is not a number: $code"

if [[ "$base" != "$counted" ]]; then
    new=0
    setprop BUILD_NUMBER_BASE "$base"
else
    new=$((current + 1))
fi
(( new <= 999 )) || die "BUILD_NUMBER would pass 999 on base $base"
setprop BUILD_NUMBER "$new"
setprop FORK_VERSION_CODE "$((code + 1))"

full=$(printf '%s+%03d' "$base" "$new")

# Stamp the same string into the desktop branding prefs, so the About dialog and
# the app menu can show the full version. Gecko's own version is only the
# upstream base, which cannot tell two builds of this fork apart. The Android
# product needs no equivalent: gradle reads gradle.properties directly.
BRANDING_PREF="$REPO_ROOT/browser/branding/kako/pref/firefox-branding.js"
if [[ -f "$BRANDING_PREF" ]]; then
    grep -q '^pref("kako.version.full"' "$BRANDING_PREF" ||
        die "kako.version.full pref line not found in $BRANDING_PREF"
    sed -i "s|^pref(\"kako.version.full\", \".*\");\$|pref(\"kako.version.full\", \"${full}\");|" "$BRANDING_PREF"
fi

printf '%s\n' "$full"
