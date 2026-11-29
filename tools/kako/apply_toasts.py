#!/usr/bin/env python3
# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.
"""Point every toast of the Android app at the fork's drop-in.

A toast is drawn by the system unless it is given a view, so upstream's `Toast.makeText(…)`
calls become `ForkToast.makeText(…)`, which hands the toast to the fork's look (the toast roles
of the UI page). The change is one call name and one import line per file, so it is redone by
this script rather than carried through a rebase by hand:

    tools/kako/apply_toasts.py          rewrite, and list the files changed
    tools/kako/apply_toasts.py --check  change nothing; exit 1 if a call site is left

Run it after every upstream adoption.
"""

import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TREES = [
    "mobile/android/fenix/app/src/main/java",
    "mobile/android/android-components/components",
]
IMPORT = "import mozilla.components.support.ktx.android.view.ForkToast"
CALL = re.compile(r"(?<![\w.])(?:android\.widget\.)?Toast\.makeText\(")


def sources():
    for tree in TREES:
        for directory, _, files in os.walk(os.path.join(ROOT, tree)):
            if "/src/main/" not in directory + "/" and not directory.endswith("/src/main/java"):
                continue
            for name in files:
                if name.endswith(".kt") and name not in ("ForkToast.kt", "KakoHints.kt"):
                    yield os.path.join(directory, name)


def rewrite(text):
    new = CALL.sub("ForkToast.makeText(", text)
    if new == text:
        return text
    if IMPORT not in new:
        lines = new.split("\n")
        imports = [i for i, line in enumerate(lines) if line.startswith("import ")]
        block = sorted(set(lines[imports[0] : imports[-1] + 1] + [IMPORT]), key=lambda line: line.split()[1])
        lines[imports[0] : imports[-1] + 1] = block
        new = "\n".join(lines)
    return new


def main():
    check = "--check" in sys.argv
    changed = []
    for path in sources():
        with open(path, encoding="utf-8") as handle:
            text = handle.read()
        new = rewrite(text)
        if new != text:
            changed.append(os.path.relpath(path, ROOT))
            if not check:
                with open(path, "w", encoding="utf-8") as handle:
                    handle.write(new)
    for path in changed:
        print(path)
    print("%d file(s) %s." % (len(changed), "still call Toast.makeText" if check else "rewritten"))
    return 1 if check and changed else 0


if __name__ == "__main__":
    sys.exit(main())
