"""A sentence marked by a link (#:~:text=) stays in view while the page still grows.

The pages come from a small server of the test's own. Slots above the sentence are filled by a
timer, as late advertisements are: one inside the screen and one above it, after the load event.
"""

import http.server
import threading
import time

from marionette_driver import By
from marionette_driver.keys import Keys
from marionette_harness import MarionetteTestCase

PAGE = """<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width">
<title>t</title><style>
body{margin:0;font:20px/30px sans-serif;%(css)s} p{margin:0 0 20px}</style>
%(before)s
<div id="far"></div>%(filler)s<div id="near"></div>
<p id="previous">The paragraph before.</p><div id="last"></div>
<p id="target">Here stands the marked sentence of this page, alone.</p>
%(filler)s%(filler)s%(after)s
<script>
function fill(id, h) { document.getElementById(id).style.height = h + "px"; }
addEventListener("load", () => { document.documentElement.dataset.loaded = 1; %(script)s });
</script></html>"""
FILLER = "".join(f"<p>Filler paragraph number {i}.</p>" for i in range(60))
FRAGMENT = "#:~:text=the%20marked%20sentence"

PAGES = {
    # Filled by the test itself, one slot at a time.
    "/plain": {},
    # As on a news page: several slots, at different moments after the load.
    "/timers": {
        "script": "setTimeout(fill, 100, 'last', 600); setTimeout(fill, 250, 'far', 900);"
        "setTimeout(fill, 400, 'near', 700); setTimeout(fill, 600, 'far', 100);"
    },
    # The page switches the engine's own scroll anchoring off.
    "/noanchor": {"css": "overflow-anchor:none"},
    # The load event is held back by a slow picture.
    "/slow": {"after": '<img src="/slow.png">'},
    # The page itself scrolls after the load.
    "/script": {"script": "setTimeout(() => scrollTo(0, 0), 200);"},
    # The sentence is in a scrolling part of the page, not in the page itself.
    "/inner": {
        "css": "height:100vh;overflow:hidden",
        "before": '<div id="box" style="height:100vh;overflow:auto">',
        "after": "</div>",
    },
    "/sticky": {"css": "} #target{position:sticky;top:0"},
}


class Handler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        path = self.path.split("?")[0]
        if path == "/slow.png":
            time.sleep(3)
        body = b""
        if path in PAGES:
            parts = {"css": "", "before": "", "after": "", "script": "", "filler": FILLER}
            parts.update(PAGES[path])
            body = (PAGE % parts).encode()
        try:
            self.send_response(200 if body else 404)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
        except OSError:
            pass

    def log_message(self, *args):
        pass


class TestKakoTextDirective(MarionetteTestCase):
    def setUp(self):
        super().setUp()
        self.server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        self.server.daemon_threads = True
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        self.marionette.timeout.script = 10

    def tearDown(self):
        self.marionette.navigate("about:blank")
        self.marionette.clear_pref("layout.text_directive.hold_ms")
        self.server.shutdown()
        self.server.server_close()
        super().tearDown()

    def open(self, path, wait=True):
        # Loaded as a link from another app is: by the browser, not by a page.
        url = f"http://127.0.0.1:{self.server.server_address[1]}{path}{FRAGMENT}"
        with self.marionette.using_context("chrome"):
            self.marionette.execute_script(
                """gBrowser.selectedBrowser.fixupAndLoadURIString(arguments[0], {
                     triggeringPrincipal: Services.scriptSecurityManager.getSystemPrincipal()});""",
                script_args=(url,),
            )
        self.until(
            f"return location.pathname == '{path}' && !!document.getElementById('target')"
            + (" && !!document.documentElement.dataset.loaded" if wait else "")
            + " && document.getElementById('target').getBoundingClientRect().top < innerHeight"
        )

    def until(self, script, seconds=8):
        end = time.time() + seconds
        while time.time() < end:
            try:
                if self.marionette.execute_script(script):
                    return
            except Exception:
                pass
            time.sleep(0.05)
        self.fail(f"Not reached: {script}")

    def place(self):
        """How far the sentence's middle is from the middle of the window, and the scroll place."""
        return self.marionette.execute_async_script(
            """let done = arguments[0];
               requestAnimationFrame(() => requestAnimationFrame(() => {
                 let r = document.getElementById("target").getBoundingClientRect();
                 done([Math.round((r.top + r.bottom) / 2 - document.documentElement.clientHeight / 2),
                       Math.round(scrollY)]);
               }));"""
        )

    def fill(self, slot, height):
        self.marionette.execute_script(
            f"document.getElementById('{slot}').style.height = '{height}px'"
        )

    def assertCentred(self, what):
        off, y = self.place()
        self.assertLessEqual(abs(off), 3, f"{what}: {off} px off the middle at scrollY {y}")

    def test_slots_filled_after_the_load(self):
        self.open("/plain")
        self.assertCentred("after the load")
        for slot, height in (("last", 600), ("near", 700), ("far", 900), ("near", 0), ("last", 90)):
            self.fill(slot, height)
            self.assertCentred(f"{slot} {height}")

    def test_never_drawn_out_of_place(self):
        self.open("/plain")
        worst = self.marionette.execute_async_script(
            """let done = arguments[0], worst = 0, n = 0;
               let fill = (id, h) => { document.getElementById(id).style.height = h + "px"; };
               setTimeout(() => fill("last", 600), 60); setTimeout(() => fill("near", 500), 160);
               (function frame() {
                 let r = document.getElementById("target").getBoundingClientRect();
                 worst = Math.max(worst, Math.abs(
                   (r.top + r.bottom) / 2 - document.documentElement.clientHeight / 2));
                 if (++n < 40) requestAnimationFrame(frame); else done(worst);
               })();"""
        )
        self.assertLessEqual(worst, 3)

    def test_timers(self):
        self.open("/timers")
        time.sleep(1.2)
        self.assertCentred("after all timers")

    def test_page_without_scroll_anchoring(self):
        self.open("/noanchor")
        for slot, height in (("last", 600), ("far", 900)):
            self.fill(slot, height)
            self.assertCentred(slot)

    def test_inner_scroller(self):
        self.open("/inner")
        self.fill("last", 600)
        self.assertCentred("last")

    def test_before_the_load_ends(self):
        self.open("/slow", wait=False)
        self.fill("last", 600)
        self.assertCentred("before the load ends")

    def scrolled_by_hand(self, act):
        act()
        time.sleep(0.8)
        off, y = self.place()
        self.assertGreater(abs(off), 20, "the page did not scroll")
        # Below the sentence: nothing that was in view may move.
        self.fill("last", 600)
        self.marionette.execute_script("document.getElementById('target').style.height = '80px'")
        after, y2 = self.place()
        self.assertGreater(abs(after), 20, "the page was pulled back")
        return y, y2

    def wheel(self):
        self.marionette.actions.sequence("wheel", "w").scroll(200, 200, 0, 240).perform()

    def test_wheel_ends_it(self):
        self.open("/plain")
        self.scrolled_by_hand(self.wheel)

    def test_key_ends_it(self):
        self.open("/plain")
        self.scrolled_by_hand(
            lambda: self.marionette.find_element(By.TAG_NAME, "body").send_keys(Keys.PAGE_DOWN)
        )

    def test_touch_ends_it(self):
        self.open("/plain")
        finger = self.marionette.actions.sequence("pointer", "f", {"pointerType": "touch"})
        finger.pointer_move(200, 200).pointer_down().pointer_up().perform()
        y = self.place()[1]
        # The slot is below the first text in the window, so the page itself may not move.
        self.fill("last", 600)
        off, y2 = self.place()
        self.assertEqual(y, y2)
        self.assertGreater(off, 500)

    def test_scroll_before_the_load_ends_is_kept(self):
        self.open("/slow", wait=False)
        self.wheel()
        time.sleep(0.8)
        y = self.place()[1]
        self.assertGreater(abs(self.place()[0]), 20)
        self.until("return !!document.documentElement.dataset.loaded")
        time.sleep(0.3)
        self.assertEqual(self.place()[1], y)

    def test_scroll_by_the_page_is_kept(self):
        self.open("/script")
        self.until("return scrollY == 0")
        self.fill("near", 500)
        self.assertEqual(self.place()[1], 0)

    def test_ends_by_itself(self):
        self.marionette.set_pref("layout.text_directive.hold_ms", 300)
        self.open("/plain")
        time.sleep(0.6)
        self.fill("last", 600)
        self.assertGreater(self.place()[0], 500)

    def test_sticky_sentence_does_not_run_away(self):
        self.open("/sticky")
        y = self.place()[1]
        for height in (10, 20, 30):
            self.marionette.execute_script(
                f"document.querySelector('p:last-of-type').style.height = '{height}px'"
            )
        self.assertEqual(self.place()[1], y)


class TestKakoTextDirectiveMobile(TestKakoTextDirective):
    """The same with the viewport handling of Android."""

    PREFS = {"dom.meta-viewport.enabled": True, "apz.allow_zooming": True}

    def setUp(self):
        super().setUp()
        self.marionette.set_prefs(self.PREFS)

    def tearDown(self):
        for pref in self.PREFS:
            self.marionette.clear_pref(pref)
        super().tearDown()
