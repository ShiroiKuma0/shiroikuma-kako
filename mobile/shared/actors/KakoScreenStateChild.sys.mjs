/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/*
 * Fork (白い熊 火狐): the visible words of the top document, each with its
 * place in whole physical pixels, relative to the surface the page is drawn on.
 * Answers `getWords()` for GeckoViewPageExtractor's
 * "GeckoView:PageExtractor:GetScreenState" event, which the Kako automation
 * door calls as `screen_state`; the app adds where the surface is on the screen.
 *
 * Only the top document is read: words inside iframes are not reported.
 */

// Time the walk may take before it stops and answers with what it has.
const BUDGET_MS = 250;
// A binder reply is capped at about 1 MB for all calls together; this keeps
// one answer far below it even for a dense page.
const MAX_WORDS = 3000;
// Characters of text in one answer; the parent refuses an answer of 256 k.
const MAX_TEXT = 100000;
// NodeFilter.SHOW_TEXT.
const SHOW_TEXT = 4;

const SKIPPED_TAGS = new Set([
  "SCRIPT",
  "STYLE",
  "NOSCRIPT",
  "TEMPLATE",
  "TEXTAREA",
  "INPUT",
  "SELECT",
  "OPTION",
  "SVG",
  "MATH",
]);

// A block-level box ends a paragraph for the caller's purposes.
const BLOCK_DISPLAYS = new Set([
  "block",
  "list-item",
  "table",
  "table-row",
  "table-cell",
  "table-caption",
  "flex",
  "grid",
  "flow-root",
  "inline-block",
  "-moz-box",
]);

// Scripts written without spaces between words; only these need the segmenter.
const NO_SPACE_SCRIPT =
  /[\p{Script=Han}\p{Script=Hiragana}\p{Script=Katakana}\p{Script=Thai}\p{Script=Lao}\p{Script=Khmer}\p{Script=Myanmar}]/u;
const OPENING = /^[\p{Ps}\p{Pi}]+$/u;
// Not the segmenter's isWordLike, which is false for a particle such as へ.
const LETTER = /[\p{L}\p{N}]/u;

/**
 * The words of one text node, as {start, end} offsets into it, in reading order.
 *
 * Every character that is not a space belongs to exactly one word, so that the
 * text read back is exact (it becomes a `#:~:text=` link). A word is the run
 * between two spaces. A run in a script without spaces is cut by the segmenter:
 * opening quotes and brackets go to the word after them, everything else that is
 * not a word goes to the word before.
 */
function* tokensOf(text, segmenter) {
  for (const { 0: run, index } of text.matchAll(/\S+/gu)) {
    if (!NO_SPACE_SCRIPT.test(run)) {
      yield { start: index, end: index + run.length };
      continue;
    }
    let start = 0; // where the word being gathered begins
    let hasWord = false; // it holds a word already, not only opening marks
    for (const seg of segmenter.segment(run)) {
      const isWord = LETTER.test(seg.segment);
      if (hasWord && (isWord || OPENING.test(seg.segment))) {
        yield { start: index + start, end: index + seg.index };
        start = seg.index;
        hasWord = false;
      }
      hasWord ||= isWord;
    }
    yield { start: index + start, end: index + run.length };
  }
}

export class KakoScreenStateChild extends JSWindowActorChild {
  /**
   * The parent side asks with "KakoScreenState:GetWords".
   *
   * @param {object} message
   * @param {string} message.name
   * @returns {string} the JSON of getWords()
   */
  receiveMessage({ name }) {
    if (name === "KakoScreenState:GetWords") {
      return this.getWords();
    }
    return Promise.reject(new Error("Unknown message: " + name));
  }

  /**
   * @returns {string} JSON: {words, debug}. `words` is an array of
   *   [text, left, top, right, bottom, block], in reading order, for the words
   *   of the top document that are at least half visible and not covered by
   *   another element. The app then takes off what its own bars cover.
   */
  getWords() {
    const doc = this.document;
    const win = this.contentWindow;
    const utils = win.windowUtils;
    const started = win.performance.now();
    // What is shown, in client coordinates. Not innerWidth and innerHeight: a
    // page laid out wider than the screen, or zoomed in, is larger than what is
    // shown of it and may begin above and left of it.
    const shown = win.visualViewport;
    const minX = shown.offsetLeft;
    const minY = shown.offsetTop;
    const maxX = minX + shown.width;
    const maxY = minY + shown.height;

    let segmenter;
    try {
      segmenter = new Intl.Segmenter(doc.documentElement.lang || undefined, {
        granularity: "word",
      });
    } catch (e) {
      segmenter = new Intl.Segmenter(undefined, { granularity: "word" });
    }

    const root = doc.body ?? doc.documentElement;
    const walker = doc.createTreeWalker(root, SHOW_TEXT);
    const range = doc.createRange();
    const blockIds = new Map();
    const out = [];
    let textLength = 0;
    const spent = () =>
      out.length >= MAX_WORDS ||
      textLength >= MAX_TEXT ||
      win.performance.now() - started > BUDGET_MS;

    let node;
    while (!spent() && (node = walker.nextNode())) {
      const parent = node.parentElement;
      if (!parent || SKIPPED_TAGS.has(parent.tagName.toUpperCase())) {
        continue;
      }
      const text = node.nodeValue;
      if (!text || !text.trim()) {
        continue;
      }

      // Cheap rejection of a whole text node that is not shown.
      range.selectNodeContents(node);
      const box = range.getBoundingClientRect();
      if (
        box.width > 0 &&
        box.height > 0 &&
        (box.right <= minX ||
          box.bottom <= minY ||
          box.left >= maxX ||
          box.top >= maxY)
      ) {
        continue;
      }
      if (win.getComputedStyle(parent).visibility !== "visible") {
        continue;
      }

      const block = this.#blockOf(parent, win, blockIds);

      for (const tok of tokensOf(text, segmenter)) {
        if (spent()) {
          break;
        }
        range.setStart(node, tok.start);
        range.setEnd(node, tok.end);
        const wordText = text.slice(tok.start, tok.end);
        if (wordText.length > MAX_TEXT) {
          continue;
        }
        for (const r of range.getClientRects()) {
          if (r.width <= 0 || r.height <= 0) {
            continue;
          }
          const x = r.left + r.width / 2;
          const y = r.top + r.height / 2;
          if (x < minX || x >= maxX || y < minY || y >= maxY) {
            continue;
          }
          // Drop a word that another element covers (a fixed header, a
          // cookie banner): the element at its centre must be the text's
          // own box, inside it, or an ancestor of it.
          const hit = doc.elementFromPoint(x, y);
          if (!hit || !(parent.contains(hit) || hit.contains(parent))) {
            continue;
          }
          // Not toScreenRect: it adds the place of the surface on the screen as
          // GeckoView last reported it, at the last touch. When the bars slide on
          // after the finger is lifted, the surface moves and that is out of date.
          const s = utils.toTopLevelWidgetRect(
            r.left,
            r.top,
            r.width,
            r.height
          );
          out.push([
            wordText,
            Math.round(s.left),
            Math.round(s.top),
            Math.round(s.right),
            Math.round(s.bottom),
            block,
          ]);
          textLength += wordText.length;
          if (spent()) {
            break;
          }
        }
      }
    }
    return JSON.stringify({ words: out, debug: this.#debug(win) });
  }

  /** The numbers the places were made from, for the trial. */
  #debug(win) {
    const v = win.visualViewport;
    const onScreen = win.windowUtils.toScreenRect(0, 0, 0, 0);
    const onSurface = win.windowUtils.toTopLevelWidgetRect(0, 0, 0, 0);
    return {
      scale: v.scale,
      offsetLeft: v.offsetLeft,
      offsetTop: v.offsetTop,
      pageTop: v.pageTop,
      width: v.width,
      height: v.height,
      innerWidth: win.innerWidth,
      innerHeight: win.innerHeight,
      scrollY: win.scrollY,
      devicePixelRatio: win.devicePixelRatio,
      mozInnerScreenY: win.mozInnerScreenY,
      // Where Gecko believes the surface to be on the screen.
      geckoOrigin: [onScreen.x - onSurface.x, onScreen.y - onSurface.y],
    };
  }

  /** Number of the nearest block-level box of an element, numbered in order of first use. */
  #blockOf(el, win, ids) {
    let cur = el;
    while (cur && cur.nodeType === 1) {
      const display = win.getComputedStyle(cur).display;
      if (BLOCK_DISPLAYS.has(display)) {
        break;
      }
      cur = cur.parentElement;
    }
    const key = cur ?? el.ownerDocument.documentElement;
    if (!ids.has(key)) {
      ids.set(key, ids.size + 1);
    }
    return ids.get(key);
  }
}
