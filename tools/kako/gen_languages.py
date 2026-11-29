#!/usr/bin/env python3
# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.
"""The short list of languages of the "App language" picker, written once.

Edit LANGUAGES below and run this script; never edit what it writes:

  mobile/android/fenix/app/kako-languages.txt         the declaration (build.gradle reads it)
  .../fenix/kako/KakoLanguageTable.kt                 tag -> country -> flag, for the picker
  .../res/drawable-nodpi/kako_flag_<cc>.png           one flag per country of the list
  browser/components/kako/content/flags/<cc>.png      the flags of the desktop package

The rule (black-yellow theme, "App language"): 日本語 and English, then every language that
has four fifths or more of upstream's strings, one row per language and not one per regional
variant, two rows only where the script differs. The script measures that itself and refuses to
write when the table and the measure disagree, so an upstream adoption that lifts a language
over the line, or drops one under it, is noticed here.

The country of a language declared without one is its likely country (ICU likely subtags); it
picks the flag, the country line and the tag shown. What is stored and applied stays the tag
of the first column. An empty country is the globe: a language with no sensible country.
The flags are the bitmaps of Google's Noto Color Emoji (SIL Open Font License 1.1).
"""

import glob
import os
import re
import sys

from fontTools.ttLib import TTFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "mobile/android/fenix/app/src/main/res")
KOTLIN = os.path.join(
    ROOT, "mobile/android/fenix/app/src/main/java/org/mozilla/fenix/kako/KakoLanguageTable.kt"
)
DECLARATION = os.path.join(ROOT, "mobile/android/fenix/app/kako-languages.txt")
DESKTOP_FLAGS = os.path.join(ROOT, "browser/components/kako/content/flags")
FONT = "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf"
THRESHOLD = 0.8

# The pinned pair, in this order in every app.
PINNED = ["ja", "en-US"]

# (tag as Fenix declares it, likely country). The pinned pair first; the order of the rest does
# not matter, the picker sorts it by each language's own name.
LANGUAGES = [
    ("ja", "JP"),
    ("en-US", "US"),
    ("ar", "EG"),
    ("bg", "BG"),
    ("bqi", "IR"),
    ("ca", "ES"),
    ("cak", "GT"),
    ("co", "FR"),
    ("cs", "CZ"),
    ("cy", "GB"),
    ("da", "DK"),
    ("de", "DE"),
    ("dsb", "DE"),
    ("el", "GR"),
    ("eo", ""),
    ("es-ES", "ES"),
    ("eu", "ES"),
    ("fa", "IR"),
    ("fi", "FI"),
    ("fr", "FR"),
    ("fur", "IT"),
    ("fy-NL", "NL"),
    ("gl", "ES"),
    ("gn", "PY"),
    ("hi-IN", "IN"),
    ("hr", "HR"),
    ("hsb", "DE"),
    ("hu", "HU"),
    ("hy-AM", "AM"),
    ("ia", ""),
    ("in", "ID"),
    ("is", "IS"),
    ("it", "IT"),
    ("iw", "IL"),
    ("ka", "GE"),
    ("kk", "KZ"),
    ("kmr", "TR"),
    ("ko", "KR"),
    ("ml", "IN"),
    ("nb-NO", "NO"),
    ("nl", "NL"),
    ("nn-NO", "NO"),
    ("pa-IN", "IN"),
    ("pl", "PL"),
    # Portuguese is Portugal's (白い熊, 2026-11-27), against the likely-country table.
    ("pt-PT", "PT"),
    ("rm", "CH"),
    ("ro", "RO"),
    ("ru", "RU"),
    ("sat", "IN"),
    ("sk", "SK"),
    ("skr", "PK"),
    ("sl", "SI"),
    ("sq", "AL"),
    ("sr", "RS"),
    ("sv-SE", "SE"),
    ("tg", "TJ"),
    ("th", "TH"),
    ("tr", "TR"),
    ("ug", "CN"),
    ("uk", "UA"),
    ("vi", "VN"),
    # Two rows where the script differs: simplified and traditional.
    ("zh-CN", "CN"),
    ("zh-TW", "TW"),
]

# Regional variants that pass the measure and are left out, each with the row that stands for
# its language.
DROPPED_VARIANTS = {
    "en-CA": "en-US",
    "en-GB": "en-US",
    "es": "es-ES",
    "es-AR": "es-ES",
    "es-CL": "es-ES",
    "es-MX": "es-ES",
    "pt-BR": "pt-PT",
}

# The desktop package carries these two and nothing else (see CLAUDE.md, "Desktop").
DESKTOP_COUNTRIES = ["JP", "US"]


def string_keys(path, translatable_only=False):
    text = open(path, encoding="utf-8").read()
    keys = set()
    for match in re.finditer(r'<(?:string|plurals)\s+([^>]*?)name="([^"]+)"([^>]*)>', text):
        attrs = match.group(1) + match.group(3)
        if translatable_only and 'translatable="false"' in attrs:
            continue
        if "moz:removedIn" in attrs or "moz:RemovedIn" in attrs:
            continue
        keys.add(match.group(2))
    return keys


def measure():
    """Each declared language's share of upstream's strings. The fork's own strings live in
    kako_strings.xml and do not count."""
    base = string_keys(os.path.join(RES, "values/strings.xml"), translatable_only=True)
    shares = {}
    for path in glob.glob(os.path.join(RES, "values-*/strings.xml")):
        qualifier = os.path.basename(os.path.dirname(path))[len("values-"):]
        tag = qualifier.replace("-r", "-")
        shares[tag] = len(string_keys(path) & base) / len(base)
    return len(base), shares


def check(shares):
    listed = [tag for tag, _ in LANGUAGES]
    problems = []
    if listed[: len(PINNED)] != PINNED:
        problems.append("the table must start with the pinned pair %s" % PINNED)
    if len(set(listed)) != len(listed):
        problems.append("a tag is listed twice")
    for tag in listed:
        if tag in PINNED:
            continue
        if tag not in shares:
            problems.append("%s is listed but the app has no strings for it" % tag)
        elif shares[tag] < THRESHOLD:
            problems.append("%s is listed at %.0f %%, under the line" % (tag, shares[tag] * 100))
    for tag, share in sorted(shares.items()):
        if share >= THRESHOLD and tag not in listed and tag not in DROPPED_VARIANTS:
            problems.append("%s reaches %.0f %% and is neither listed nor a dropped variant" % (tag, share * 100))
    for variant, kept in DROPPED_VARIANTS.items():
        if kept not in listed:
            problems.append("%s is dropped for %s, which is not listed" % (variant, kept))
    return problems


class Flags:
    """The colour bitmaps of the emoji font: a flag is the ligature of two regional indicators."""

    def __init__(self):
        self.font = TTFont(FONT)
        self.cmap = self.font.getBestCmap()
        self.bitmaps = self.font["CBDT"].strikeData[0]
        self.ligatures = {}
        for lookup in self.font["GSUB"].table.LookupList.Lookup:
            for sub in lookup.SubTable:
                sub = getattr(sub, "ExtSubTable", sub)
                for first, ligs in getattr(sub, "ligatures", {}).items():
                    for lig in ligs:
                        self.ligatures[(first, *lig.Component)] = lig.LigGlyph

    def png(self, glyph):
        return bytes(self.bitmaps[glyph].imageData)

    def country(self, code):
        first, second = (self.cmap[0x1F1E6 + ord(letter) - ord("A")] for letter in code)
        return self.png(self.ligatures[(first, second)])

    def globe(self):
        return self.png(self.cmap[0x1F310])


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    mode = "wb" if isinstance(data, bytes) else "w"
    with open(path, mode, **({} if mode == "wb" else {"encoding": "utf-8"})) as out:
        out.write(data)


def kotlin(countries):
    lines = [
        "/* This Source Code Form is subject to the terms of the Mozilla Public",
        " * License, v. 2.0. If a copy of the MPL was not distributed with this",
        " * file, You can obtain one at http://mozilla.org/MPL/2.0/. */",
        "",
        "// GENERATED by tools/kako/gen_languages.py -- edit the table there and run it.",
        "",
        "package org.mozilla.fenix.kako",
        "",
        "import org.mozilla.fenix.R",
        "",
        "/**",
        ' * The short list of the "App language" picker: each tag the app declares, the likely',
        " * country of a language declared without one (empty: none, the globe), and its flag.",
        " * The flags are named by resource id, so the resource shrinker keeps them.",
        " */",
        "internal object KakoLanguageTable {",
        "    class Entry(val tag: String, val country: String, val flag: Int)",
        "",
        "    /** 日本語, then English: the pair on top of the picker, in this order. */",
        "    val pinned = listOf(%s)" % ", ".join('"%s"' % tag for tag in PINNED),
        "",
        "    val globe = R.drawable.kako_flag_globe",
        "",
        "    val entries =",
        "        listOf(",
    ]
    for tag, country in LANGUAGES:
        flag = "R.drawable.kako_flag_%s" % (country.lower() if country else "globe")
        lines.append('            Entry("%s", "%s", %s),' % (tag, country, flag))
    lines += ["        )", "}", ""]
    return "\n".join(lines)


def main():
    total, shares = measure()
    problems = check(shares)
    if problems:
        print("The table and the measure disagree; nothing was written:", file=sys.stderr)
        for problem in problems:
            print("  - " + problem, file=sys.stderr)
        return 1

    flags = Flags()
    countries = sorted({country for _, country in LANGUAGES if country})

    for stale in glob.glob(os.path.join(RES, "drawable-nodpi/kako_flag_*.png")):
        os.remove(stale)
    for country in countries:
        write(os.path.join(RES, "drawable-nodpi/kako_flag_%s.png" % country.lower()), flags.country(country))
    write(os.path.join(RES, "drawable-nodpi/kako_flag_globe.png"), flags.globe())

    for stale in glob.glob(os.path.join(DESKTOP_FLAGS, "*.png")):
        os.remove(stale)
    for country in DESKTOP_COUNTRIES:
        write(os.path.join(DESKTOP_FLAGS, "%s.png" % country.lower()), flags.country(country))
    write(os.path.join(DESKTOP_FLAGS, "globe.png"), flags.globe())

    write(
        DECLARATION,
        "# GENERATED by tools/kako/gen_languages.py -- edit the table there and run it.\n"
        "# The languages the app declares; app/build.gradle cuts SUPPORTED_LOCALE_ARRAY down to these.\n"
        + "".join(tag + "\n" for tag, _ in LANGUAGES),
    )
    write(KOTLIN, kotlin(countries))

    print("%d languages, %d flags and the globe; measured against %d strings of upstream." % (len(LANGUAGES), len(countries), total))
    for tag, _ in LANGUAGES:
        print("  %-6s %3.0f %%" % (tag, shares.get(tag, 1.0) * 100))
    return 0


if __name__ == "__main__":
    sys.exit(main())
