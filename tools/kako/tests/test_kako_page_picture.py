"""The page side of the automation method `page_picture` (Android), run in the desktop browser.

The module and the actor files are the ones the APK ships. Not covered: the Kotlin and Java side.
KAKO_PAGE=<address> also draws that page and leaves the picture in KAKO_SHOTS=<directory>.
"""

import http.server
import json
import os
import re
import subprocess
import tempfile
import threading

from marionette_harness import MarionetteTestCase

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
SHARED = os.path.join(ROOT, "mobile", "shared")
SCALE = 2.625  # near that of the phone; not a whole number, so that strips can show seams

# Every band of 100 px has a colour of its own; the bars are pure red, magenta and blue.
PAGE = """<!doctype html><meta charset="utf-8"><style>
body{margin:0} #fixed{position:fixed;top:0;left:0;right:0;height:40px;background:#f00}
#sticky{position:sticky;top:40px;height:30px;background:#f0f}
.b{height:100px} iframe{display:block;border:0;width:300px;height:100px} img{display:block}</style>
<div id="fixed"></div><div style="height:60px"></div><div id="sticky"></div>
<div id="bands"></div><iframe src="/frame"></iframe><iframe src="OTHER/frame"></iframe>
<div style="height:HEIGHTpx"></div><img loading="lazy" width="200" height="100" src="/late.svg">
<img data-src="/late.svg" width="200" height="100" src="data:image/gif;base64,R0lGODlhAQABAAAAACwAAAAAAQABAAA=">
<script>for (let i = 0; i < 60; i++) { let d = document.createElement("div"); d.className = "b";
d.style.background = `rgb(${40 + i * 3},${200 - i * 3},60)`; bands.append(d); }
scrolls = 0; addEventListener("scroll", () => scrolls++);</script>"""
FRAME = "<!doctype html><body style='margin:0;background:#00f'>"
SVG = "<svg xmlns='http://www.w3.org/2000/svg' width='200' height='100'><rect width='200' height='100' fill='#0ff'/></svg>"

REGISTER = """
let [dir] = arguments;
let file = Cc["@mozilla.org/file/local;1"].createInstance(Ci.nsIFile);
file.initWithPath(dir);
Services.io.getProtocolHandler("resource").QueryInterface(Ci.nsIResProtocolHandler)
  .setSubstitution("kako-test-shared", Services.io.newFileURI(file));
let o = OPTIONS;
for (let side of ["parent", "child"]) {
  o[side].esModuleURI = o[side].esModuleURI.replace("resource:///", "resource://kako-test-shared/");
}
ChromeUtils.registerWindowActor("KakoScreenState", o);
"""

DRAW = """
let [path, options, done] = arguments;
(async () => {
  let {KakoPagePicture} = ChromeUtils.importESModule(
    "resource://kako-test-shared/modules/geckoview/KakoPagePicture.sys.mjs");
  done(await KakoPagePicture.write(gBrowser.selectedBrowser.browsingContext, path,
    {budgetMs: 170000, ...options}));
})().catch(e => done({error: String(e) + e.stack}));
"""


class Picture:
    """A JPEG as `djpeg` reads it; anything that program complains about is a failure."""

    def __init__(self, path):
        run = subprocess.run(["djpeg", "-ppm", path], capture_output=True)
        assert run.returncode == 0 and not run.stderr, run.stderr
        _, size, _, self.data = run.stdout.split(b"\n", 3)
        self.size = self.width, self.height = tuple(int(n) for n in size.split())

    def getpixel(self, at):
        start = 3 * (at[1] * self.width + at[0])
        return tuple(self.data[start : start + 3])


class TestKakoPagePicture(MarionetteTestCase):
    def setUp(self):
        super().setUp()
        prefs = {"security.sandbox.content.level": 0, "layout.css.devPixelsPerPx": str(SCALE)}
        if os.environ.get("KAKO_PAGE"):
            prefs["general.useragent.override"] = (
                "Mozilla/5.0 (Android 13; Mobile; rv:162.0) Gecko/162.0 Firefox/162.0"
            )
        self.marionette.enforce_gecko_prefs(prefs)
        with open(os.path.join(SHARED, "chrome/geckoview/geckoview.js")) as f:
            options = re.search(r"^( *)KakoScreenState: (\{.*?^\1\}),", f.read(), re.S | re.M).group(2)
        with self.marionette.using_context("chrome"):
            self.marionette.execute_script(
                REGISTER.replace("OPTIONS", options), script_args=(SHARED,), sandbox="system"
            )
        self.asked = []

    def tearDown(self):
        with self.marionette.using_context("chrome"):
            self.marionette.execute_script('ChromeUtils.unregisterWindowActor("KakoScreenState")')
        # The other tests share this browser and need their own scale.
        self.marionette.enforce_gecko_prefs({"layout.css.devPixelsPerPx": "-1.0"})
        super().tearDown()

    def serve(self, html):
        asked = self.asked

        class H(http.server.BaseHTTPRequestHandler):
            def do_GET(self):
                asked.append(self.path)
                kind, body = "text/html", html
                if self.path == "/frame":
                    body = FRAME
                elif self.path == "/late.svg":
                    kind, body = "image/svg+xml", SVG
                self.send_response(200)
                self.send_header("Content-Type", kind + "; charset=utf-8")
                self.end_headers()
                self.wfile.write(body.replace("OTHER", f"http://localhost:{port}").encode())

            def log_message(self, *args):
                pass

        server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), H)
        port = server.server_port
        threading.Thread(target=server.serve_forever, daemon=True).start()
        self.addCleanup(server.shutdown)
        return f"http://127.0.0.1:{port}/"

    def draw(self, name="page", **options):
        directory = os.environ.get("KAKO_SHOTS") or tempfile.mkdtemp()
        path = os.path.join(directory, name + ".jpg")
        words_path = os.path.join(directory, name + ".json")
        if options.pop("words", False):
            options["wordsPath"] = words_path
        with self.marionette.using_context("chrome"):
            out = self.marionette.execute_async_script(
                DRAW, script_args=(path, options), script_timeout=180000
            )
        self.assertNotIn("error", out, out)
        print("KAKO-PICTURE", name, out)
        image = Picture(path)
        self.assertEqual(image.size, (out["width"], out["height"]))
        self.scale = out["scale"]
        self.words = None
        if out["words"] >= 0:
            with open(words_path, encoding="utf-8") as f:
                self.words = json.load(f)
            self.assertEqual(len(self.words), out["words"])
        return image, out

    @staticmethod
    def runs(image, x, colour):
        """The runs of rows in which the pixel at x has the colour, as (first, length)."""
        found = []
        for y in range(image.height):
            if all(abs(a - b) <= 6 for a, b in zip(image.getpixel((x, y)), colour)):
                if found and sum(found[-1]) == y:
                    found[-1] = (found[-1][0], found[-1][1] + 1)
                else:
                    found.append((y, 1))
        return found

    def assert_run(self, runs, top, height):
        self.assertEqual(len(runs), 1, runs)
        self.assertAlmostEqual(runs[0][0], top * self.scale, delta=2)
        self.assertAlmostEqual(runs[0][1], height * self.scale, delta=3)

    def check(self, scroll):
        self.marionette.navigate(self.serve(PAGE.replace("HEIGHT", "3000")))
        self.marionette.execute_async_script(
            "scrollTo(0, arguments[0]); setTimeout(arguments[1], 300)", script_args=(scroll,)
        )
        state = "return [scrollY, scrolls, document.getElementById('sticky').getBoundingClientRect().top]"
        before = self.marionette.execute_script(state, sandbox=None)
        image, out = self.draw(f"scroll{scroll}")
        self.assertEqual(self.marionette.execute_script(state, sandbox=None), before)
        self.assertFalse(out["changed"])
        self.assertEqual(out["next"], 0)
        x = image.width - 60
        self.assert_run(self.runs(image, x, (255, 0, 0)), 0, 40)
        for i in range(60):
            colour = (40 + i * 3, 200 - i * 3, 60)
            y = round((90 + i * 100 + 50) * self.scale)
            for got, want in zip(image.getpixel((x, y)), colour):
                self.assertAlmostEqual(got, want, delta=6, msg=f"band {i}")
        # Both frames, that of the same site and that of another.
        self.assert_run(self.runs(image, 60, (0, 0, 255)), 90 + 6000, 200)
        self.assert_run(self.runs(image, x, (255, 0, 255)), 60, 30)
        return image, out

    def test_from_the_top(self):
        image, out = self.check(0)
        self.assertEqual(out["lazyMissing"], 2)
        self.assertEqual(self.runs(image, 60, (0, 255, 255)), [])
        self.assertNotIn("/late.svg", self.asked)

    def test_scrolled(self):
        self.check(2500)

    def test_lazy_images_loaded_first(self):
        self.marionette.navigate(self.serve(PAGE.replace("HEIGHT", "9000")))
        image, out = self.draw("lazy", loadLazy=True)
        self.assertEqual(out["lazyMissing"], 0)
        self.assert_run(self.runs(image, 60, (0, 255, 255)), 90 + 6000 + 200 + 9000, 200)

    def test_no_seams(self):
        """A slanted line of thin rows is drawn alike in one strip and across strips."""
        self.marionette.navigate(self.serve(
            "<!doctype html><style>body{margin:0;height:9000px;"
            "background:repeating-linear-gradient(#000 0 8px,#ff0 8px 16px)}</style>"))
        image, out = self.draw("seams")
        lengths = {n for y, n in self.runs(image, 50, (255, 255, 0))[1:-1]}
        print("KAKO-SEAMS", lengths)
        self.assertLessEqual(max(lengths) - min(lengths), 2)

    def test_too_long_for_one_file(self):
        self.marionette.navigate(self.serve(PAGE.replace("HEIGHT", "30000")))
        image, out = self.draw("long1")
        self.assertEqual(out["next"], out["height"])
        image, rest = self.draw("long2", **{"from": out["next"]})
        self.assertEqual(rest["next"], 0)
        self.assertEqual(out["height"] + rest["height"], out["pageHeight"])
        self.assertEqual(self.runs(image, image.width - 60, (255, 0, 0)), [])

    @staticmethod
    def ink(image, word, margin=6):
        """Where the letters really are in the picture: the dark box in and around a word's place."""
        _, left, top, right, bottom, _ = word
        dark = [
            (x, y)
            for y in range(max(0, top - margin), min(image.height, bottom + margin))
            for x in range(max(0, left - margin), min(image.width, right + margin))
            if sum(image.getpixel((x, y))) < 300
        ]
        if not dark:
            return None
        xs, ys = [x for x, _ in dark], [y for _, y in dark]
        return min(xs) - left, min(ys) - top, right - max(xs), bottom - max(ys)

    # Lines of HHHHH: the ink sits in every box alike, if the box is right.
    LINES = """<!doctype html><style>body{margin:0;font:16px/40px monospace}
    p{margin:0 0 7.3px 20px;white-space:nowrap;word-spacing:20px}
    #fixed{position:fixed;top:0;left:0;right:0;height:60px;background:#fff}</style>
    <div id="fixed">HHHHH</div><script>
    for (let i = 0; i < COUNT; i++) { let p = document.createElement("p");
    p.textContent = "HHHHH HHHHH HHHHH"; document.body.append(p); }</script>"""

    def check_ink(self, image, expected):
        self.assertEqual(len(self.words), expected)
        inks = [self.ink(image, word) for word in self.words]
        self.assertNotIn(None, inks)
        for side in range(4):
            offsets = [ink[side] for ink in inks]
            print("KAKO-INK", side, min(offsets), max(offsets))
            self.assertLessEqual(max(offsets) - min(offsets), 2)

    def test_words_sit_on_the_letters(self):
        self.marionette.navigate(self.serve(self.LINES.replace("COUNT", "300")))
        self.marionette.execute_script("scrollTo(0, 4321)")
        image, out = self.draw("ink", words=True)
        # The first line lies under the fixed bar; the bar's own word is at the top.
        self.check_ink(image, 1 + 299 * 3)
        self.assertLess(self.words[0][2], 60 * self.scale)
        self.assertGreater(self.words[-1][2], 290 * 47 * self.scale)
        self.assertEqual(self.marionette.execute_script("return scrollY"), 4321)

    def test_words_of_a_second_part(self):
        self.marionette.navigate(self.serve(self.LINES.replace("COUNT", "700")))
        _, first = self.draw("ink1", words=True)
        count = len(self.words)
        image, out = self.draw("ink2", words=True, **{"from": first["next"]})
        self.check_ink(image, 1 + 699 * 3 - count)
        self.assertEqual(out["next"], 0)

    def test_only_words_in_the_picture(self):
        self.marionette.navigate(self.serve("""<!doctype html><style>
          body{margin:0;font:20px/30px monospace} p{margin:0;height:30px} .at{position:relative}
          .over{position:absolute;top:0;left:0;width:400px;height:30px}
          #cookie{position:fixed;top:300px;left:0;width:300px;height:60px;background:#fff}
          #bar{position:sticky;top:0;background:#fff}</style>
          <p>Shown</p><p id="bar">Sticky</p>
          <p style="visibility:hidden">Hidden</p><p style="opacity:0">Faded</p>
          <p style="height:0;overflow:hidden">Clipped</p>
          <p style="text-indent:-9999px">Outside</p>
          <div style="overflow:hidden;width:200px;height:30px;white-space:nowrap">Inside
            <span style="margin-left:300px">Beyond</span></div>
          <p class="at">Linked<a class="over" href="#"></a></p>
          <p class="at">Masked<span class="over" style="background:#fff"></span></p>
          <p style="pointer-events:none">Untouchable</p>
          <p style="position:absolute;top:310px;left:10px">Covered</p>
          <p style="position:absolute;top:310px;left:400px">Beside</p>
          <p style="position:absolute;top:410px;left:10px">Framed</p>
          <iframe src="/frame" style="position:fixed;top:400px;left:0"></iframe>
          <div id="cookie">Cookie</div><div style="height:4000px"></div><p>Last words, «here».</p>"""))
        self.marionette.execute_script("scrollTo(0, 2000)")
        _, out = self.draw("which", words=True)
        self.assertEqual(sorted(w[0] for w in self.words), sorted(
            ["Shown", "Sticky", "Inside", "Linked", "Untouchable", "Beside", "Cookie",
             "Last", "words,", "«here»."]))
        by = {w[0]: w for w in self.words}
        self.assertAlmostEqual(by["Sticky"][2] / self.scale, 30 + 3, delta=4)
        self.assertAlmostEqual(by["Cookie"][2] / self.scale, 300 + 3, delta=4)
        self.assertEqual(by["Last"][5], by["«here»."][5])
        self.assertNotEqual(by["Last"][5], by["Shown"][5])
        # Where the page stands on the surface, as the app needs it for `view`.
        self.assertAlmostEqual(out["onSurface"]["zoom"], self.scale, delta=0.01)
        surface_top = self.marionette.execute_script("return mozInnerScreenY - screenY") * self.scale
        self.assertAlmostEqual(out["onSurface"]["top"], surface_top - 2000 * self.scale, delta=2)

    def test_dark(self):
        """What a page without a background looks like in a dark colour scheme."""
        self.marionette.navigate(self.serve(
            "<!doctype html><meta name='color-scheme' content='dark'><p>x"))
        image, out = self.draw("dark")
        canvas = self.marionette.execute_script(
            "document.body.style.color='Canvas'; return getComputedStyle(document.body).color")
        print("KAKO-DARK", canvas, image.getpixel((image.width - 5, image.height - 5)))
        want = tuple(int(n) for n in re.findall(r"\d+", canvas)[:3])
        got = image.getpixel((image.width - 5, image.height - 5))
        self.assertTrue(all(abs(a - b) <= 6 for a, b in zip(want, got)), (want, got))

    def test_page(self):
        address = os.environ.get("KAKO_PAGE")
        if not address:
            self.skipTest("KAKO_PAGE is not set")
        # As wide as the phone, unfolded to two panels.
        self.marionette.set_window_rect(width=787, height=950)
        self.marionette.navigate(address)
        self.marionette.execute_script("scrollTo(0, 1500)")
        self.marionette.execute_async_script("setTimeout(arguments[0], 6000)", script_timeout=9000)
        self.draw("real")
        image, _ = self.draw("real-lazy", loadLazy=True, words=True)

        def contrast(word, shift):
            _, left, top, right, bottom, _ = word
            points = [
                sum(image.getpixel((x, y)))
                for y in range(max(0, top + shift), min(image.height, bottom + shift), 2)
                for x in range(max(0, left), min(image.width, right), 2)
            ]
            return bool(points) and max(points) - min(points) > 150

        for tenth in range(10):
            part = self.words[len(self.words) * tenth // 10 : len(self.words) * (tenth + 1) // 10]
            print("KAKO-REAL-WORDS", tenth, len(part), "rows", part[0][2], part[-1][2],
                  "with ink", sum(contrast(w, 0) for w in part),
                  "without:", [w[:3] for w in part if not contrast(w, 0)][:6])
