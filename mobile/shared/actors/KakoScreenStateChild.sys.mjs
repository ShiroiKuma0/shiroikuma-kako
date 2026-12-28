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

const lazy = {};
ChromeUtils.defineESModuleGetters(lazy, {
  setTimeout: "resource://gre/modules/Timer.sys.mjs",
});

// How long `page_picture` waits for the images it asked for.
const LOAD_LAZY_MS = 8000;
// Where a page's own script keeps the address of an image that waits for scrolling.
const LAZY_SRC = ["data-src", "data-lazy-src", "data-original"];
const LAZY_SRCSET = ["data-srcset", "data-lazy-srcset"];
// Time the words of a whole page may take. Over it there are none: half of them
// would look like all of them.
const PAGE_BUDGET_MS = 8000;
// Farthest two words of a line may be apart that are looked at for the words
// between them, in CSS px: narrower than any box that covers a page.
const LOOK_EVERY = 150;
const COVERS = new Set(["iframe", "embed", "object", "video"]);
// From this opacity on, what lies over a word hides it.
const HIDING_OPACITY = 0.8;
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

function segmenterFor(doc) {
  const options = { granularity: "word" };
  try {
    return new Intl.Segmenter(doc.documentElement.lang || undefined, options);
  } catch (e) {
    return new Intl.Segmenter(undefined, options);
  }
}

export class KakoScreenStateChild extends JSWindowActorChild {
  /**
   * The parent side asks with "KakoScreenState:GetWords".
   *
   * @param {object} message
   * @param {string} message.name
   * @param {object} message.data
   * @returns {string|Promise<object>} the JSON of getWords(), or getPage()
   */
  receiveMessage({ name, data }) {
    if (name === "KakoScreenState:GetWords") {
      return this.getWords();
    }
    if (name === "KakoScreenState:GetPage") {
      return this.getPage(data);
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

    const segmenter = segmenterFor(doc);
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

  /**
   * The whole page's size, for `page_picture` (KakoPagePicture.sys.mjs).
   *
   * @param {object} options
   * @param {boolean} options.loadLazy  load the images first that wait for scrolling
   * @param {object} [options.words]  read the words too: those with their
   *   middle in `rows` rows of the picture from the row `from` on
   */
  async getPage({ loadLazy, words }) {
    const doc = this.document;
    const win = this.contentWindow;
    const held = (image, names) =>
      names.map(name => image.getAttribute(name)).find(value => value);
    // Held back by the engine, or by a script of the page: such an image shows
    // nothing, or a placeholder that is written into the page itself.
    const waiting = () =>
      [...doc.images].filter(
        i =>
          (i.loading === "lazy" && !i.complete) ||
          ((held(i, LAZY_SRC) || held(i, LAZY_SRCSET)) &&
            (!i.currentSrc || i.currentSrc.startsWith("data:")))
      );
    if (loadLazy) {
      const images = waiting();
      const loads = images.map(
        image =>
          new Promise(resolve => {
            image.addEventListener("load", resolve, { once: true });
            image.addEventListener("error", resolve, { once: true });
          })
      );
      for (const image of images) {
        image.loading = "eager";
        const src = held(image, LAZY_SRC);
        const srcset = held(image, LAZY_SRCSET);
        if (srcset) {
          image.srcset = srcset;
        }
        if (src) {
          image.src = src;
        }
      }
      await Promise.race([
        Promise.all(loads),
        new Promise(resolve => lazy.setTimeout(resolve, LOAD_LAZY_MS)),
      ]);
    }
    const root = doc.documentElement;
    const scroller = doc.scrollingElement ?? root;
    // From here on without a pause, so that all of it is one layout.
    const page = {
      width: Math.max(root.scrollWidth, scroller.scrollWidth),
      height: Math.max(root.scrollHeight, scroller.scrollHeight),
      // As sharp as on the screen: a page shown smaller to fit is drawn that small,
      // one that is zoomed in is drawn as if it were not.
      scale: win.devicePixelRatio * Math.min(1, win.visualViewport.scale),
      // Behind a page with no background of its own.
      background: "rgb(255, 255, 255)",
      lazy: waiting().length,
    };
    // Where the page begins on the surface it is drawn on, and its size there.
    const at = win.windowUtils.toTopLevelWidgetRect(0, 0, 1000, 1000);
    const zoom = at.width / 1000;
    page.onSurface = {
      left: at.x - win.scrollX * zoom,
      top: at.y - win.scrollY * zoom,
      zoom,
    };
    if (words) {
      const started = win.performance.now();
      try {
        page.words = this.#getPageWords(page.scale, words);
      } catch (error) {
        page.wordsError = String(error);
      }
      page.wordsMs = Math.round(win.performance.now() - started);
    }
    return page;
  }

  /**
   * The words of a part of the whole page's picture, where the picture has
   * them: a bar that stays in place is there where it is at the top of the page.
   *
   * @param {number} scale  picture pixels per CSS pixel
   * @param {object} part
   * @param {number} part.from  its first row, in picture pixels
   * @param {number} part.rows  its height
   * @returns {string} JSON: [text, left, top, right, bottom, block], …
   */
  #getPageWords(scale, { from, rows }) {
    const doc = this.document;
    const win = this.contentWindow;
    const utils = win.windowUtils;
    const started = win.performance.now();
    const minY = from / scale;
    const maxY = (from + rows) / scale;
    const segmenter = segmenterFor(doc);
    const walker = doc.createTreeWalker(
      doc.body ?? doc.documentElement,
      SHOW_TEXT
    );
    const range = doc.createRange();
    const blockIds = new Map();
    const shownParents = new Map();
    const out = [];

    // The engine's own test for what is visible at a point: it knows clipping,
    // transparency and what lies on top.
    const isSeen = (node, { r }) => {
      const x = r.left + r.width / 2;
      const y = r.top + r.height / 2;
      const nodes = utils.nodesFromRect(
        x,
        y,
        0,
        0,
        0,
        0,
        true,
        false,
        true,
        HIDING_OPACITY
      );
      // From the top down. A frame or a video ends the look: the engine lets it
      // pass, since it does not know here whether it is opaque.
      for (const hit of nodes) {
        if (hit === node) {
          return true;
        }
        if (COVERS.has(hit.localName)) {
          return false;
        }
      }
      return false;
    };
    const flushLine = (node, line, block) => {
      // Look at the first word, the last, and some between. What lies between
      // two that are seen is seen; every other word is looked at itself.
      let last = null;
      line.forEach((word, i) => {
        if (
          !last ||
          i === line.length - 1 ||
          word.r.right - last.r.left > LOOK_EVERY
        ) {
          word.seen = isSeen(node, word);
          last = word;
        }
      });
      let before = false;
      line.forEach((word, i) => {
        if (word.seen === undefined) {
          const next = line.find((w, j) => j > i && w.seen !== undefined);
          word.seen = (before && next.seen) || isSeen(node, word);
        }
        before = word.seen;
        if (word.seen) {
          out.push([
            word.text,
            Math.round(word.r.left * scale),
            Math.round(word.r.top * scale) - from,
            Math.round(word.r.right * scale),
            Math.round(word.r.bottom * scale) - from,
            block,
          ]);
        }
      });
    };

    utils.enterPageTop();
    try {
      let node;
      while ((node = walker.nextNode())) {
        if (win.performance.now() - started > PAGE_BUDGET_MS) {
          throw new Error(`the words took too long, ${out.length} read`);
        }
        const parent = node.parentElement;
        const text = node.nodeValue;
        if (
          !parent ||
          SKIPPED_TAGS.has(parent.tagName.toUpperCase()) ||
          !text.trim()
        ) {
          continue;
        }
        range.selectNodeContents(node);
        const box = range.getBoundingClientRect();
        if (
          box.width <= 0 ||
          box.height <= 0 ||
          box.right <= 0 ||
          box.bottom <= minY ||
          box.top >= maxY
        ) {
          continue;
        }
        if (!shownParents.has(parent)) {
          shownParents.set(
            parent,
            parent.checkVisibility({
              opacityProperty: true,
              visibilityProperty: true,
            })
          );
        }
        if (!shownParents.get(parent)) {
          continue;
        }

        const block = this.#blockOf(parent, win, blockIds);
        let line = [];
        for (const { start, end } of tokensOf(text, segmenter)) {
          range.setStart(node, start);
          range.setEnd(node, end);
          for (const r of range.getClientRects()) {
            const y = r.top + r.height / 2;
            if (r.width <= 0 || r.height <= 0 || y < minY || y >= maxY) {
              continue;
            }
            const first = line[0]?.r;
            if (first && (y < first.top || y > first.bottom)) {
              flushLine(node, line, block);
              line = [];
            }
            line.push({ text: text.slice(start, end), r });
          }
        }
        if (line.length) {
          flushLine(node, line, block);
        }
      }
    } finally {
      utils.leavePageTop();
    }
    return JSON.stringify(out);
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
