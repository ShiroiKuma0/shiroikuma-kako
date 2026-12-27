"""The page side of the automation method `screen_state` (Android), run in the desktop browser.

The two actor files are the ones the APK ships, and the options they are registered with are
read out of geckoview.js, so a registration that a web process refuses fails here too.
Not covered: the Kotlin and Java side, and the place of the window on the phone's screen.
"""

import json
import os
import re

from marionette_harness import MarionetteTestCase

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
ACTORS = os.path.join(ROOT, "mobile", "shared", "actors")

PAGE = """<!doctype html><html lang="en"><meta charset="utf-8"><style>
body{margin:0;font:20px sans-serif} header{position:fixed;top:0;left:0;right:0;height:40px;background:#ccc}
#covered{margin:0;height:40px} #narrow{width:90px} #gone{visibility:hidden}</style>
<header>Header</header><p id="covered">Covered</p>
<p id="a">She said, "a well-known (small) fact" &mdash; $5!</p>
<p id="ja" lang="ja">彼は「東京」へ行った。次の日。</p>
<p id="narrow">alpha beta gamma</p><p id="gone">Invisible</p>
<div style="height:5000px"></div><p>Offscreen</p></html>"""

REGISTER = """
let [dir] = arguments;
let file = Cc["@mozilla.org/file/local;1"].createInstance(Ci.nsIFile);
file.initWithPath(dir);
Services.io.getProtocolHandler("resource").QueryInterface(Ci.nsIResProtocolHandler)
  .setSubstitution("kako-test-actors", Services.io.newFileURI(file));
let o = OPTIONS;
for (let side of ["parent", "child"]) {
  o[side].esModuleURI = o[side].esModuleURI.replace("resource:///actors/", "resource://kako-test-actors/");
}
ChromeUtils.registerWindowActor("KakoScreenState", o);
"""

ASK = """
let done = arguments[arguments.length - 1];
(async () => {
  let wg = gBrowser.selectedBrowser.browsingContext.currentWindowGlobal;
  let t = performance.now();
  let words = await wg.getActor("KakoScreenState").getWords();
  done({words, ms: performance.now() - t, remoteType: wg.domProcess.remoteType});
})().catch(e => done({error: String(e)}));
"""


class TestKakoScreenState(MarionetteTestCase):
    def setUp(self):
        super().setUp()
        # The actors are loaded from the source tree, which a sandboxed web process may not read.
        self.marionette.enforce_gecko_prefs({"security.sandbox.content.level": 0})
        with open(os.path.join(ROOT, "mobile/shared/chrome/geckoview/geckoview.js")) as f:
            m = re.search(r"^( *)KakoScreenState: (\{.*?^\1\}),", f.read(), re.S | re.M)
        self.options = m.group(2)
        with self.marionette.using_context("chrome"):
            self.marionette.execute_script(
                REGISTER.replace("OPTIONS", self.options), script_args=(ACTORS,), sandbox="system"
            )

    def tearDown(self):
        with self.marionette.using_context("chrome"):
            self.marionette.execute_script('ChromeUtils.unregisterWindowActor("KakoScreenState")')
        super().tearDown()

    def ask(self):
        with self.marionette.using_context("chrome"):
            out = self.marionette.execute_async_script(ASK, script_timeout=8000)
        self.assertNotIn("error", out, out)
        self.assertTrue(out["remoteType"].startswith(("web", "file")), out["remoteType"])
        answer = json.loads(out["words"])
        out["debug"] = answer["debug"]
        # The actor counts from the corner of the surface; the app knows where that is. Here
        # nothing slides, so what Gecko believes is right.
        x, y = answer["debug"]["geckoOrigin"]
        return [[t, l + x, u + y, r + x, b + y, n] for t, l, u, r, b, n in answer["words"]], out

    def load(self, html):
        server = self.marionette_server(html)
        self.marionette.navigate(server)

    def marionette_server(self, html):
        import http.server
        import threading

        class H(http.server.BaseHTTPRequestHandler):
            def do_GET(self):
                self.send_response(200)
                self.send_header("Content-Type", "text/html; charset=utf-8")
                self.end_headers()
                self.wfile.write(html.encode())

            def log_message(self, *args):
                pass

        s = http.server.ThreadingHTTPServer(("127.0.0.1", 0), H)
        threading.Thread(target=s.serve_forever, daemon=True).start()
        self.addCleanup(s.shutdown)
        return f"http://127.0.0.1:{s.server_port}/"

    def test_words(self):
        self.load(PAGE)
        words, out = self.ask()
        print("KAKO-RESULT", out["remoteType"], round(out["ms"], 1), words)
        texts = [w[0] for w in words]
        english = ["She", "said,", '"a', "well-known", "(small)", 'fact"', "\u2014", "$5!"]
        self.assertEqual(texts[: 1 + len(english)], ["Header"] + english)
        for absent in ("Covered", "Invisible", "Offscreen"):
            self.assertNotIn(absent, texts)
        japanese = [t for t in texts if re.search("[\u3040-\u30ff\u4e00-\u9fff]", t)]
        self.assertEqual("".join(japanese), "彼は「東京」へ行った。次の日。")
        self.assertIn("「東京」", japanese)
        blocks = {w[0]: w[5] for w in words}
        self.assertEqual(blocks["She"], blocks["$5!"])
        self.assertNotEqual(blocks["She"], blocks["alpha"])

    def test_places(self):
        self.load(PAGE)
        self.marionette.set_window_rect(x=70, y=50)
        words, out = self.ask()
        print("KAKO-DEBUG", out["debug"])
        self.assertEqual(out["debug"]["geckoOrigin"], [70, 50])
        by = {w[0]: w for w in words}
        expected = self.marionette.execute_script("""
          let r = document.createRange(), n = document.getElementById("narrow").firstChild;
          r.setStart(n, 6); r.setEnd(n, 10);
          let b = r.getBoundingClientRect(), d = devicePixelRatio;
          return [b.left, b.top, b.right, b.bottom].map(v => v * d);""")
        origin = self.marionette.execute_script(
            "return [mozInnerScreenX * devicePixelRatio, mozInnerScreenY * devicePixelRatio]")
        for i in range(4):
            self.assertAlmostEqual(by["beta"][1 + i], expected[i] + origin[i % 2], delta=1.01)

    def test_only_what_is_shown_when_zoomed(self):
        """Zoomed in, the layout viewport is larger than the screen, as on a page laid out wide."""
        self.load("""<!doctype html><style>body{margin:0;font:20px/40px monospace;white-space:pre}</style>"""
                  + "\n".join(" ".join(f"r{r}c{c}" for c in range(40)) for r in range(60)))
        everything, _ = self.ask()
        shown = self.marionette.execute_async_script("""
          let done = arguments[0], u = window.windowUtils, v = window.visualViewport;
          u.setResolutionAndScaleTo(2);
          u.scrollToVisual(210, 130, u.UPDATE_TYPE_MAIN_THREAD, u.SCROLL_MODE_INSTANT);
          setTimeout(() => done({x: v.offsetLeft, y: v.offsetTop, w: v.width, h: v.height,
            iw: innerWidth, ih: innerHeight, sx: mozInnerScreenX, sy: mozInnerScreenY,
            d: devicePixelRatio, words: (() => {
              let n = document.body.firstChild, r = document.createRange(), out = [];
              for (let m of n.data.matchAll(/\\S+/g)) {
                r.setStart(n, m.index); r.setEnd(n, m.index + m[0].length);
                let b = r.getBoundingClientRect(), x = b.left + b.width / 2, y = b.top + b.height / 2;
                if (x >= v.offsetLeft && x < v.offsetLeft + v.width && y >= v.offsetTop && y < v.offsetTop + v.height)
                  out.push([m[0], b.left, b.top]);
              }
              return out;
            })()}), 500);""", sandbox="system", script_timeout=8000)
        words, _ = self.ask()
        print("KAKO-ZOOM", {k: v for k, v in shown.items() if k != "words"}, len(everything), len(words), words[0])
        self.assertGreater(shown["x"], 0)
        self.assertGreater(shown["y"], 0)
        self.assertLess(shown["w"], shown["iw"])
        self.assertLess(len(words), len(everything) / 2)
        self.assertEqual([w[0] for w in words], [w[0] for w in shown["words"]])
        for got, (_, left, top) in zip(words, shown["words"]):
            self.assertAlmostEqual(got[1], (shown["sx"] + (left - shown["x"]) * 2) * shown["d"], delta=2)
            self.assertAlmostEqual(got[2], (shown["sy"] + (top - shown["y"]) * 2) * shown["d"], delta=2)

    def test_dense_page_is_bounded(self):
        self.load("<!doctype html><style>body{font-size:1px;line-height:1px}</style><p>" + "word " * 200000)
        words, out = self.ask()
        print("KAKO-DENSE", len(words), len(out["words"]), round(out["ms"], 1))
        self.assertLessEqual(len(words), 3001)
        self.assertGreater(len(words), 0)
