/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/*
 * Fork (白い熊 火狐): the visible words of the top document, each with its
 * place on the screen in whole physical pixels, origin at the top left of the
 * display. Answers `getWords()` for GeckoViewPageExtractor's
 * "GeckoView:PageExtractor:GetScreenState" event, which the Kako automation
 * door calls as `screen_state`.
 *
 * Only the top document is read: words inside iframes are not reported.
 */

// Time the walk may take before it stops and answers with what it has.
const BUDGET_MS = 250;
// A binder reply is capped at about 1 MB for all calls together; this keeps
// one answer far below it even for a dense page.
const MAX_WORDS = 3000;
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

/**
 * The words of one text node, as {start, end} offsets into it, in reading order.
 *
 * Punctuation is part of a word, so that the text read back is exact (it is the text of a
 * `#:~:text=` link): closing marks and other punctuation attach to the word before them, opening
 * quotes and brackets to the word after. A space ends a word and belongs to none.
 */
function tokensOf(text, segmenter) {
  const tokens = [];
  let openStart = -1; // start of pending opening punctuation, for the next word
  let gap = true; // a space lies between the last word and what comes now
  for (const seg of segmenter.segment(text)) {
    const s = seg.segment;
    const i = seg.index;
    if (seg.isWordLike) {
      tokens.push({ start: openStart >= 0 ? openStart : i, end: i + s.length });
      openStart = -1;
      gap = false;
    } else if (/^\s+$/u.test(s)) {
      gap = true;
      openStart = -1;
    } else if (/^[\p{Ps}\p{Pi}]+$/u.test(s)) {
      if (openStart < 0) {
        openStart = i;
      }
    } else if (tokens.length && !gap) {
      tokens[tokens.length - 1].end = i + s.length;
    }
  }
  return tokens;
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
   * @returns {string} JSON: an array of [text, left, top, right, bottom, block],
   *   in reading order, for the words of the top document that are at least
   *   partly visible in the viewport and not covered by another element.
   */
  getWords() {
    const doc = this.document;
    const win = this.contentWindow;
    const utils = win.windowUtils;
    const started = win.performance.now();
    const vw = win.innerWidth;
    const vh = win.innerHeight;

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

    let node;
    while ((node = walker.nextNode())) {
      if (out.length >= MAX_WORDS) {
        break;
      }
      if (win.performance.now() - started > BUDGET_MS) {
        break;
      }
      const parent = node.parentElement;
      if (!parent || SKIPPED_TAGS.has(parent.tagName.toUpperCase())) {
        continue;
      }
      const text = node.nodeValue;
      if (!text || !text.trim()) {
        continue;
      }

      // Cheap rejection of a whole text node that lies outside the viewport.
      range.selectNodeContents(node);
      const box = range.getBoundingClientRect();
      if (
        box.width > 0 &&
        box.height > 0 &&
        (box.right <= 0 || box.bottom <= 0 || box.left >= vw || box.top >= vh)
      ) {
        continue;
      }
      if (win.getComputedStyle(parent).visibility !== "visible") {
        continue;
      }

      const block = this.#blockOf(parent, win, blockIds);

      for (const tok of tokensOf(text, segmenter)) {
        range.setStart(node, tok.start);
        range.setEnd(node, tok.end);
        const wordText = text.slice(tok.start, tok.end);
        for (const r of range.getClientRects()) {
          if (r.width <= 0 || r.height <= 0) {
            continue;
          }
          const left = Math.max(r.left, 0);
          const top = Math.max(r.top, 0);
          const right = Math.min(r.right, vw);
          const bottom = Math.min(r.bottom, vh);
          if (right <= left || bottom <= top) {
            continue;
          }
          // Drop a word that another element covers (a fixed header, a
          // cookie banner): the element at its centre must be the text's
          // own box, inside it, or an ancestor of it.
          const hit = doc.elementFromPoint((left + right) / 2, (top + bottom) / 2);
          if (!hit || !(parent.contains(hit) || hit.contains(parent))) {
            continue;
          }
          // The window's coordinates in CSS pixels, as the screen sees them:
          // the same conversion the selection toolbar uses.
          const s = utils.toScreenRect(left, top, right - left, bottom - top);
          out.push([
            wordText,
            Math.round(s.left),
            Math.round(s.top),
            Math.round(s.right),
            Math.round(s.bottom),
            block,
          ]);
          if (out.length >= MAX_WORDS) {
            break;
          }
        }
      }
    }
    return JSON.stringify(out);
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
