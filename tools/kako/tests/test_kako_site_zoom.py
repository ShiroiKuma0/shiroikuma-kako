"""The engine side of the zoom per site (Android), run in the desktop browser.

The module is the one the APK ships, loaded from the source tree. A listener calls it at each
change of address, as GeckoViewNavigation does. Not covered: the app, its bar and its store.
"""

import http.server
import json
import os
import re
import threading
import time

from marionette_harness import MarionetteTestCase

ROOT = os.environ.get("KAKO_ZOOM_DIR") or os.path.abspath(
    os.path.join(os.path.dirname(__file__), "..", "..", "..", "mobile", "shared", "modules", "geckoview")
)
# The type of GeckoView's windows, read where it is given: written here as well, a wrong name in
# the module passed this test and no open page changed on the phone (162.0.2+011).
with open(os.path.join(ROOT, "..", "..", "chrome", "geckoview", "geckoview.xhtml")) as page:
    WINDOW_TYPE = re.search(r'windowtype="([^"]+)"', page.read()).group(1)
PAGES = {
    "/device": '<meta name="viewport" content="width=device-width, initial-scale=1">',
    "/none": "",
    "/other": '<meta name="viewport" content="width=device-width">',
}
PNG = bytes.fromhex(
    "89504e470d0a1a0a0000000d49484452000000010000000108060000001f15c4890000000d49444154789c63f8cf"
    "c0f01f0005000 1ff56c70e0d0000000049454e44ae426082".replace(" ", "")
)
SETUP = """
let file = Cc["@mozilla.org/file/local;1"].createInstance(Ci.nsIFile);
file.initWithPath(arguments[0]);
Services.io.getProtocolHandler("resource").QueryInterface(Ci.nsIResProtocolHandler)
  .setSubstitution("kako-test-zoom", Services.io.newFileURI(file));
let { KakoSiteZoom } = ChromeUtils.importESModule("resource://kako-test-zoom/KakoSiteZoom.sys.mjs");
KakoSiteZoom.init();
window.kakoZoomListener = {
  onLocationChange(browser, progress, request, uri) {
    if (progress.isTopLevel) KakoSiteZoom.apply(browser, uri);
  },
};
gBrowser.addTabsProgressListener(window.kakoZoomListener);
"""


class Handler(http.server.BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == "/picture.png":
            kind, body = "image/png", PNG
        else:
            kind, body = "text/html", ("<!doctype html><title>t</title>%s<p>Text" % PAGES.get(self.path, "")).encode()
        self.send_response(200)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, *args):
        pass


class TestKakoSiteZoom(MarionetteTestCase):
    def setUp(self):
        super().setUp()
        self.marionette.set_prefs(
            {"dom.meta-viewport.enabled": True, "apz.allow_zooming": True, "browser.zoom.siteSpecific": False}
        )
        self.server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Handler)
        threading.Thread(target=self.server.serve_forever, daemon=True).start()
        # The desktop's own zoom would set the page back at every change of address.
        self.chrome("window.kakoOld = FullZoom.onLocationChange; FullZoom.onLocationChange = () => {};")
        self.chrome(SETUP, ROOT)
        self.marionette.set_window_rect(width=800, height=900)

    def tearDown(self):
        self.sites({})
        self.chrome(
            "gBrowser.removeTabsProgressListener(window.kakoZoomListener);"
            "FullZoom.onLocationChange = window.kakoOld;"
        )
        self.server.shutdown()
        super().tearDown()

    def chrome(self, script, *args):
        with self.marionette.using_context("chrome"):
            return self.marionette.execute_script(script, script_args=args, sandbox="system")

    def sites(self, normal, private=None):
        value = json.dumps({"normal": normal, "private": private or {}})
        # The module looks for GeckoView's windows; this one passes for one while it is told.
        self.chrome(
            """
            let root = document.documentElement, type = root.getAttribute("windowtype");
            root.setAttribute("windowtype", arguments[1]);
            window.browser = gBrowser.selectedBrowser;
            try {
              Services.prefs.getDefaultBranch("").setStringPref("kako.zoom.sites", arguments[0]);
            } finally {
              root.setAttribute("windowtype", type);
              delete window.browser;
            }""",
            value,
            WINDOW_TYPE,
        )

    def go(self, path, host="127.0.0.1"):
        self.marionette.navigate(f"http://{host}:{self.server.server_address[1]}{path}")

    def ratio(self, expected, message=""):
        end = time.time() + 5
        while time.time() < end:
            got = self.marionette.execute_script("return [devicePixelRatio, innerWidth]")
            if abs(got[0] - expected) < 0.02:
                return got[1]
            time.sleep(0.05)
        self.fail(f"devicePixelRatio {got[0]}, not {expected}. {message}")

    def test_site_keeps_its_zoom(self):
        self.go("/device")
        plain = self.ratio(1)
        self.sites({"127.0.0.1": 1.25})
        self.assertAlmostEqual(self.ratio(1.25), plain / 1.25, delta=2)
        self.go("/other")
        self.ratio(1.25, "another page of the site")
        self.go("/none")
        self.assertAlmostEqual(self.ratio(1.25), 980 / 1.25, delta=2)
        self.go("/device", "localhost")
        self.assertEqual(self.ratio(1, "another site"), plain)
        self.marionette.go_back()
        self.ratio(1.25, "back on the site")
        self.marionette.refresh()
        self.ratio(1.25, "loaded again")
        self.go("/picture.png")
        self.ratio(1, "a picture in a tab")
        self.go("/device")
        self.sites({})
        self.assertEqual(self.ratio(1, "set back"), plain)

    def test_bad_values(self):
        for bad in (0, 9, "2", None):
            self.sites({"127.0.0.1": bad})
            self.go("/device")
            self.ratio(1, repr(bad))
        self.chrome('Services.prefs.getDefaultBranch("").setStringPref("kako.zoom.sites", "{");')
        self.go("/other")
        self.ratio(1, "not JSON")

    def test_private(self):
        zoom = """
          let {KakoSiteZoom} = ChromeUtils.importESModule("resource://kako-test-zoom/KakoSiteZoom.sys.mjs");
          return KakoSiteZoom.zoomFor(Services.io.newURI(arguments[0]), arguments[1]);"""
        self.sites({"a.example": 1.5, "b.example": 1.5}, {"b.example": 1, "c.example": 2})
        for url, private, want in (
            ("https://a.example/", True, 1.5),
            ("https://b.example/", True, 1),
            ("https://b.example/", False, 1.5),
            ("https://c.example/", True, 2),
            ("https://c.example/", False, 1),
            ("https://www.a.example/", False, 1),
            ("https://constructor/", False, 1),
            ("about:config", False, 1),
        ):
            self.assertEqual(self.chrome(zoom, url, private), want, (url, private))
