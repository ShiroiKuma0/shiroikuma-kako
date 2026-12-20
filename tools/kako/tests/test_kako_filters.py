import base64
import os
import time

from marionette_harness import MarionetteTestCase

# Where the screenshots go; none are taken when it is not set.
SHOTS = os.environ.get("KAKO_SHOTS")

# Reads the filter look inside `root` (a document or a shadow root).
READ = """
  let read = root => {
    let el = root.querySelector("kako-filters");
    if (!el || !el.shadowRoot) { return { missing: true }; }
    let s = el.shadowRoot;
    let text = n => (n ? n.textContent.trim() : null);
    return {
      placeholder: s.querySelector("input").placeholder,
      value: s.querySelector("input").value,
      found: text(s.querySelector(".found")),
      total: text(s.querySelector(".total")),
      clearShown: !s.querySelector(".clear").hidden,
      share: [...s.querySelectorAll(".segment")].map(x => x.className),
      row: [...s.querySelectorAll(".tokens .chip")].map(c => text(c.querySelector(".label")) + (c.classList.contains("on") ? "*" : "")),
      badge: s.querySelector(".badge").hidden ? null : text(s.querySelector(".badge")),
      open: !s.querySelector(".panel").hidden,
      lines: [...s.querySelectorAll(".line")].map(l => ({
        group: text(l.querySelector(".group")),
        chips: [...l.querySelectorAll(".chip")].map(c => text(c.querySelector(".label")) + (c.querySelector(".number") ? " " + text(c.querySelector(".number")) : "") + (c.classList.contains("on") ? "*" : "")),
      })),
      help: text(s.querySelector(".help")),
      clearAll: text(s.querySelector(".clear-all")),
      width: el.getBoundingClientRect().width,
    };
  };
  let wait = ms => new Promise(r => setTimeout(r, ms));
  let filters = root => root.querySelector("kako-filters");
  let type = async (root, value) => {
    let input = filters(root).shadowRoot.querySelector("input");
    input.value = value;
    input.dispatchEvent(new Event("input", { bubbles: true }));
    await wait(1200);
  };
  let chip = (root, label) => [...filters(root).shadowRoot.querySelectorAll(".panel .chip")].find(c => c.querySelector(".label").textContent.trim() == label);
"""


class TestKakoFilters(MarionetteTestCase):
    def shot(self, name):
        if not SHOTS:
            return
        with self.marionette.using_context("chrome"):
            data = self.marionette.screenshot(full=False)
        with open(os.path.join(SHOTS, name + ".png"), "wb") as f:
            f.write(base64.b64decode(data))

    def run_async(self, body, timeout=30000):
        out = self.marionette.execute_async_script(
            "let done = arguments[arguments.length - 1];\n"
            + READ
            + "(async () => {"
            + body
            + "})().then(done, e => done({ error: String(e), stack: e.stack }));",
            script_timeout=timeout,
        )
        self.assertNotIn("error", out or {}, out)
        return out

    def setUp(self):
        super().setUp()
        m = self.marionette
        m.set_pref("browser.aboutConfig.showWarning", False)
        m.set_window_rect(width=1280, height=900)
        with m.using_context("chrome"):
            m.execute_async_script(
                """
                let done = arguments[arguments.length - 1];
                (async () => {
                  for (let p of Services.prefs.getChildList("kako.filters.")) {
                    Services.prefs.clearUserPref(p);
                  }
                  let now = Date.now();
                  let sites = ["https://www.mozilla.org/", "https://example.com/", "https://example.org/news", "https://example.net/weather", "https://example.com/banzuke", "https://example.org/maps"];
                  await PlacesUtils.history.insertMany(sites.map((url, i) => ({
                    url, title: "Page " + i,
                    visits: [{ date: new Date(now - i * 7 * 3600 * 1000) }],
                  })));
                  let LI = Components.Constructor("@mozilla.org/login-manager/loginInfo;1", Ci.nsILoginInfo, "init");
                  for (let [o, u] of [["https://example.com", "zoe"], ["https://example.org", "bob"], ["https://example.net", "carol"]]) {
                    try { await Services.logins.addLoginAsync(new LI(o, o, null, u, "sample-password", "u", "p")); } catch (e) {}
                  }
                  done();
                })();
                """,
                script_timeout=30000,
            )

    def test_config(self):
        m = self.marionette
        m.navigate("about:config")
        out = self.run_async(
            """
            await wait(500);
            let r = {};
            r.start = read(document);
            await type(document, "kako.");
            r.typed = read(document);
            r.rows = document.querySelectorAll("#prefs tr:not(.hidden):not(.add)").length;
            filters(document).shadowRoot.querySelector(".fold").click();
            await wait(200);
            r.open = read(document);
            chip(document, "Boolean").click();
            await wait(400);
            r.boolean = read(document);
            r.booleanRows = [...document.querySelectorAll("#prefs tr:not(.hidden):not(.add)")].map(t => t._pref.type);
            chip(document, "Modified").click();
            await wait(400);
            r.both = read(document);
            filters(document).shadowRoot.querySelector(".clear").click();
            await wait(400);
            r.cleared = read(document);
            r.tableShown = document.body.classList.contains("table-shown");
            return r;
            """
        )
        print("KAKO-CONFIG", out)
        self.shot("config")
        self.assertEqual(out["start"]["placeholder"], "Search preference name")
        self.assertTrue(out["typed"]["total"].startswith("/"))
        self.assertEqual(int(out["typed"]["found"]), out["rows"])
        self.assertEqual(len(out["open"]["lines"]), 2)
        self.assertEqual(out["boolean"]["badge"], "1")
        self.assertEqual(set(out["booleanRows"]), {"Boolean"})
        self.assertEqual(out["both"]["badge"], "2")
        self.assertEqual(out["cleared"]["value"], "")
        self.assertIsNone(out["cleared"]["badge"])
        self.assertFalse(out["cleared"]["clearShown"])

    def test_logins(self):
        m = self.marionette
        m.navigate("about:logins")
        out = self.run_async(
            """
            await wait(2500);
            let root = document.querySelector("login-list").shadowRoot;
            let names = () => [...root.querySelectorAll("login-list-item[data-guid]:not([hidden])")].map(i => i.shadowRoot?.querySelector(".title")?.textContent.trim() ?? i.title);
            let r = {};
            r.start = read(root);
            r.startNames = names();
            filters(root).shadowRoot.querySelector(".fold").click();
            await wait(200);
            r.open = read(root);
            let reverse = [...filters(root).shadowRoot.querySelectorAll(".panel .chip")][1];
            reverse.click();
            await wait(500);
            r.reversed = read(root);
            r.reversedNames = names();
            r.select = root.querySelector("#login-sort").value;
            await type(root, "example.org");
            r.typed = read(root);
            filters(root).shadowRoot.querySelector(".clear").click();
            await wait(500);
            r.cleared = read(root);
            r.createButton = !!root.querySelector("create-login-button")?.getBoundingClientRect().width;
            r.oldHidden = getComputedStyle(root.querySelector(".meta")).display + "/" + getComputedStyle(root.querySelector(".listHeader")).display;
            return r;
            """
        )
        print("KAKO-LOGINS", out)
        self.shot("logins")
        self.assertEqual(out["start"]["placeholder"], "Search Passwords")
        self.assertEqual(out["start"]["found"], "3")
        self.assertEqual(out["start"]["total"], "")
        self.assertEqual(out["select"], "name-reverse")
        self.assertEqual(out["reversed"]["badge"], "1")
        self.assertEqual(out["reversedNames"], list(reversed(out["startNames"])))
        self.assertEqual(out["typed"]["found"], "1")
        self.assertEqual(out["typed"]["total"], "/ 3")
        self.assertEqual(out["cleared"]["found"], "3")
        self.assertIsNone(out["cleared"]["badge"])
        self.assertTrue(out["createButton"])
        self.assertEqual(out["oldHidden"], "none/none")

    def test_firefox_view(self):
        m = self.marionette
        m.navigate("about:firefoxview#history")
        out = self.run_async(
            """
            await wait(3000);
            let view = document.querySelector("view-history");
            let root = view.shadowRoot;
            let r = {};
            r.start = read(root);
            filters(root).shadowRoot.querySelector(".fold").click();
            await wait(200);
            chip(root, "Site").click();
            await wait(1500);
            r.site = read(root);
            r.sort = view.controller.sortOption;
            await type(root, "banzuke");
            await wait(1000);
            r.typed = read(root);
            filters(root).shadowRoot.querySelector(".clear").click();
            await wait(1500);
            r.cleared = read(root);
            r.clearedSort = view.controller.sortOption;
            r.radios = [...root.querySelectorAll("input[type=radio]")].map(i => getComputedStyle(i.parentNode).display);
            return r;
            """
        )
        print("KAKO-VIEW", out)
        self.shot("firefoxview")
        self.assertEqual(out["start"]["found"], "6")
        self.assertEqual(out["sort"], "site")
        self.assertEqual(out["site"]["badge"], "1")
        self.assertEqual(out["typed"]["found"], "1")
        self.assertEqual(out["clearedSort"], "date")
        self.assertEqual(out["radios"], ["none", "none"])

    def test_sidebar(self):
        m = self.marionette
        with m.using_context("chrome"):
            out = self.run_async(
                """
                await window.SidebarController.show("viewHistorySidebar");
                await wait(2500);
                let doc = window.SidebarController.browser.contentDocument;
                let el = doc.querySelector("sidebar-history");
                let root = el.shadowRoot;
                let r = {};
                r.start = read(root);
                filters(root).shadowRoot.querySelector(".fold").click();
                await wait(200);
                r.open = read(root);
                r.counts = {};
                for (let label of ["Site", "Date and site", "Last visited", "Most visited", "Date"]) {
                  chip(root, label).click();
                  await wait(1200);
                  r.counts[el.controller.sortOption] = read(root).found;
                }
                await type(root, "banzuke");
                r.typed = read(root);
                filters(root).shadowRoot.querySelector(".clear").click();
                await wait(1200);
                r.cleared = read(root);
                r.menuButton = !!root.querySelector(".menu-button")?.getBoundingClientRect().width;
                r.menu = [...document.getElementById("sidebar-history-menu").children].map(c => c.id + ":" + c.hidden);
                r.pref = Services.prefs.getStringPref("kako.filters.history-sidebar.open", "");
                return r;
                """
            )
        print("KAKO-SIDEBAR", out)
        time.sleep(0.5)
        self.shot("sidebar")
        self.assertEqual(out["start"]["found"], "6")
        self.assertEqual(len(out["open"]["lines"][0]["chips"]), 5)
        # "Date and site" lists one card per site and day, so it may hold fewer.
        self.assertEqual({v for k, v in out["counts"].items() if k != "datesite"}, {"6"})
        self.assertEqual(out["typed"]["found"], "1")
        self.assertEqual(out["cleared"]["found"], "6")
        self.assertTrue(out["menuButton"])
        self.assertEqual(out["pref"], "1")
