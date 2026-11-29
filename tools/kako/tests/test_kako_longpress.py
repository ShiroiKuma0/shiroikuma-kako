from marionette_harness import MarionetteTestCase

SCRIPT = """
let done = arguments[arguments.length - 1];
(async () => {
  let wait = ms => new Promise(r => setTimeout(r, ms));
  let win = window;
  let button = win.document.getElementById("PanelUI-menu-button");
  let panel = win.PanelUI.panel;
  let fire = type => button.dispatchEvent(new win.MouseEvent(type, {bubbles: true, button: 0, view: win}));
  let uiTabs = () => [...win.gBrowser.tabs].filter(t => t.linkedBrowser.currentURI.spec.includes("kako-ui.html")).length;
  let r = {};
  // 1. short press: nothing on mousedown, menu on release
  fire("mousedown"); await wait(100);
  r.shortStateWhileHeld = panel.state;
  fire("mouseup"); await wait(1200);
  r.shortStateAfterRelease = panel.state;
  r.shortUiTabs = uiTabs();
  // 2. press on the open menu closes it
  fire("mousedown"); await wait(800); fire("mouseup"); await wait(300);
  r.afterSecondPress = panel.state;
  r.uiTabsAfterClose = uiTabs();
  // 3. long press: UI page, no menu
  fire("mousedown"); await wait(900);
  r.longStateWhileHeld = panel.state;
  fire("mouseup"); await wait(1200);
  r.longStateAfterRelease = panel.state;
  r.longUiTabs = uiTabs();
  // 4. a second long press reuses the tab
  fire("mousedown"); await wait(900); fire("mouseup"); await wait(800);
  r.secondLongUiTabs = uiTabs();
  done(r);
})().catch(e => done({error: String(e)}));
"""


class TestKakoLongPress(MarionetteTestCase):
    def test_long_press(self):
        m = self.marionette
        m.set_context("chrome")
        out = m.execute_async_script(SCRIPT, script_timeout=30000)
        print("KAKO-RESULT", out)
        self.assertNotIn("error", out)
        self.assertEqual(out["shortStateWhileHeld"], "closed")
        self.assertEqual(out["shortStateAfterRelease"], "open")
        self.assertEqual(out["shortUiTabs"], 0)
        self.assertEqual(out["afterSecondPress"], "closed")
        self.assertEqual(out["uiTabsAfterClose"], 0)
        self.assertEqual(out["longStateAfterRelease"], "closed")
        self.assertEqual(out["longUiTabs"], 1)
        self.assertEqual(out["secondLongUiTabs"], 1)
