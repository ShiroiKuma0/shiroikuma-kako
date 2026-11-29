from marionette_harness import MarionetteTestCase


class TestKakoUi(MarionetteTestCase):
    def test_page(self):
        m = self.marionette
        m.navigate("chrome://browser/content/kako/kako-ui.html")
        out = m.execute_async_script(
            """
            let done = arguments[arguments.length - 1];
            (async () => {
              let wait = ms => new Promise(r => setTimeout(r, ms));
              await wait(1500);
              let q = s => document.querySelectorAll(s);
              let r = {};
              r.title = document.title;
              r.sections = q(".section").length;
              r.chips = q("#index .chip, .chip").length;
              r.sectionIds = [...q(".section")].map(s => s.dataset.key || s.id);
              r.untranslated = [...q("[data-l10n-id]")].filter(e => !e.textContent.trim() && !e.getAttribute("aria-label") && e.children.length == 0).map(e => e.getAttribute("data-l10n-id")).slice(0, 12);
              // open every section
              for (let h of q(".section > .heading, .section .heading")) { h.click(); }
              await wait(800);
              r.rows = q(".row").length;
              r.pills = q("button.pill").length;
              r.swatches = q(".swatch").length;
              r.colorInputs = q('input[type="color"]').length;
              r.iconlessRows = [...q(".row")].filter(e => !e.querySelector(".icon, img, svg")).length;
              // language dialog
              let lang = [...q("button.pill")].find(b => b.querySelector('[data-l10n-id="kako-ui-language-row"]'));
              r.langPill = !!lang;
              if (lang) { lang.click(); await wait(400);
                let d = document.getElementById("languages");
                r.langOpen = d && !d.hidden;
                r.pinned = [...q("#languages-pinned .language")].map(e => e.querySelector(".language-tag")?.textContent);
                r.boxed = q("#languages-list .language").length;
                r.flags = [...q("#languages .language-flag")].map(e => e.naturalWidth);
                document.getElementById("languages-cancel").click(); }
              // colour picker
              let sw = q(".swatch")[0];
              if (sw) { sw.click(); await wait(400);
                r.dialogsOpen = [...q('[role="dialog"]')].filter(e => { let p = e.closest("[hidden]"); return !p; }).map(e => e.id); }
              r.bg = getComputedStyle(document.body).backgroundColor;
              r.fg = getComputedStyle(document.body).color;
              done(r);
            })().catch(e => done({error: String(e), stack: e.stack}));
            """,
            script_timeout=30000,
        )
        print("KAKO-RESULT", out)
        self.assertNotIn("error", out)
