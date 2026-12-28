/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/*
 * Fork (白い熊 火狐, trial): the whole page as one JPEG, for the automation method
 * `page_picture`. The page is drawn by the engine strip by strip, never scrolled,
 * and only one strip is held in memory at a time.
 *
 * The strips become one JPEG without a second encoding: Gecko's encoder writes
 * baseline JPEG with fixed Huffman tables and, from quality 90, without chroma
 * subsampling. So the coded data of strips of equal size may follow one another
 * under one header, with a restart marker between them.
 */

// Rows of one strip. A multiple of 8, the height of a JPEG block.
const STRIP_ROWS = 1024;
// libjpeg, and with it Android, reads no JPEG higher or wider than this.
const MAX_SIDE = 65500;
const QUALITY = 0.92;
// Restart markers count blocks in 16 bits.
const MAX_INTERVAL = 65535;
// How far above a strip a drawing may begin to find a row that falls on a whole pixel.
const SEARCH_CSS_PX = 32;

/** Splits a baseline JPEG into its header up to the scan, the scan's header and its data. */
function splitJpeg(bytes) {
  const word = at => (bytes[at] << 8) | bytes[at + 1];
  let at = 2;
  let heightAt = 0;
  while (at < bytes.length && bytes[at] === 0xff) {
    const marker = bytes[at + 1];
    if (marker === 0xc0) {
      heightAt = at + 5;
      // One 0x11 per component: no subsampling, blocks of 8 by 8.
      for (let c = 0; c < bytes[at + 9]; c++) {
        if (bytes[at + 11 + 3 * c] !== 0x11) {
          throw new Error("page picture: subsampled strip");
        }
      }
    }
    const end = at + 2 + word(at + 2);
    if (marker === 0xda) {
      if (!heightAt) {
        break;
      }
      return {
        header: bytes.slice(0, at),
        scan: bytes.slice(at, end),
        // Without the end marker, FF D9.
        data: bytes.subarray(end, bytes.length - 2),
        heightAt,
      };
    }
    at = end;
  }
  throw new Error("page picture: not a baseline JPEG");
}

/**
 * The CSS row to begin a drawing at so that it covers the picture row `top`: drawings begin at
 * whole CSS pixels, and only where such a row falls on a whole device pixel do strips meet
 * without a seam.
 */
function startFor(top, scale) {
  const ideal = Math.floor(top / scale);
  let best = ideal;
  let bestOff = 1;
  for (let css = ideal; css >= Math.max(0, ideal - SEARCH_CSS_PX); css--) {
    const off = Math.abs(css * scale - Math.round(css * scale));
    if (off < bestOff - 1e-6) {
      best = css;
      bestOff = off;
    }
  }
  return best;
}

export const KakoPagePicture = {
  /**
   * Writes the page of a browsing context to a file.
   *
   * @param {CanonicalBrowsingContext} browsingContext
   * @param {string} path  the file to write; created or overwritten
   * @param {object} options
   * @param {number} options.from  the first row of the picture, in its own pixels
   * @param {boolean} options.loadLazy  load the images first that wait for scrolling
   * @param {string} options.wordsPath  also write the words of the picture, as JSON
   * @param {number} options.budgetMs  give up after this time
   * @returns {Promise<object>} what was drawn
   */
  async write(
    browsingContext,
    path,
    { from = 0, loadLazy = false, wordsPath = "", budgetMs }
  ) {
    const started = ChromeUtils.now();
    const wgp = browsingContext.currentWindowGlobal;
    const actor = wgp.getActor("KakoScreenState");
    const page = await actor.getPage({
      loadLazy,
      words: wordsPath ? { from, rows: MAX_SIDE } : null,
    });
    const loadedMs = ChromeUtils.now() - started;

    const { scale } = page;
    const width = Math.min(MAX_SIDE, Math.floor(page.width * scale));
    const pageRows = Math.floor(page.height * scale);
    const blocks = Math.ceil(width / 8);
    const rows = Math.min(
      STRIP_ROWS,
      8 * Math.floor(MAX_INTERVAL / Math.max(1, blocks))
    );
    if (width < 1 || rows < 8 || !(from >= 0 && from < pageRows)) {
      throw new Error(`page picture: nothing to draw (${width}, ${pageRows})`);
    }
    let height = pageRows - from;
    if (height > MAX_SIDE) {
      height = MAX_SIDE - (MAX_SIDE % rows);
    }

    let words = -1;
    let { wordsError } = page;
    if (page.words) {
      const inside = page.words.filter(([, left, top, right, bottom]) => {
        const x = (left + right) / 2;
        const y = (top + bottom) / 2;
        return x >= 0 && x < width && y >= 0 && y < height;
      });
      try {
        await IOUtils.writeUTF8(wordsPath, JSON.stringify(inside));
        words = inside.length;
      } catch (error) {
        wordsError = String(error);
      }
    }

    let bytes = 0;
    let first = null;
    let canvas = null;
    for (let index = 0, done = 0; done < height; index++, done += rows) {
      if (
        browsingContext.currentWindowGlobal !== wgp ||
        browsingContext.isDiscarded
      ) {
        throw new Error("page picture: the page was left");
      }
      if (ChromeUtils.now() - started > budgetMs) {
        throw new Error(`page picture: timeout after ${done} of ${height}`);
      }
      const strip = Math.min(rows, height - done);
      if (canvas?.height !== strip) {
        canvas = new OffscreenCanvas(width, strip);
      }
      const top = from + done;
      const cssTop = startFor(top, scale);
      const cssBottom = Math.min(
        Math.ceil(page.height),
        Math.ceil((top + strip) / scale) + 1
      );
      const bitmap = await wgp.drawSnapshot(
        new DOMRect(0, cssTop, Math.ceil(page.width), cssBottom - cssTop),
        scale,
        page.background,
        // A bar that stays in place is drawn where it is at the top of the page: once.
        { resetScrollPosition: true }
      );
      const context = canvas.getContext("2d", {
        alpha: false,
        willReadFrequently: true,
      });
      context.fillStyle = page.background;
      context.fillRect(0, 0, width, strip);
      context.drawImage(bitmap, 0, Math.round(cssTop * scale) - top);
      bitmap.close();

      const blob = await canvas.convertToBlob({
        type: "image/jpeg",
        quality: QUALITY,
      });
      const part = splitJpeg(new Uint8Array(await blob.arrayBuffer()));
      const pieces = [];
      if (!first) {
        first = part;
        part.header[part.heightAt] = height >> 8;
        part.header[part.heightAt + 1] = height & 0xff;
        const interval = blocks * (rows / 8);
        pieces.push(
          part.header,
          [0xff, 0xdd, 0, 4, interval >> 8, interval & 0xff],
          part.scan
        );
      } else {
        pieces.push([0xff, 0xd0 + ((index - 1) % 8)]);
      }
      pieces.push(part.data);
      if (done + rows >= height) {
        pieces.push([0xff, 0xd9]);
      }
      const chunk = new Uint8Array(pieces.reduce((n, p) => n + p.length, 0));
      let at = 0;
      for (const piece of pieces) {
        chunk.set(piece, at);
        at += piece.length;
      }
      await IOUtils.write(path, chunk, {
        mode: index ? "append" : "overwrite",
      });
      bytes += chunk.length;
    }

    const after = await actor.getPage({ loadLazy: false });
    return {
      width,
      height,
      from,
      pageHeight: pageRows,
      // The first row that is still missing; 0 when the picture reaches the page's end.
      next: from + height < pageRows ? from + height : 0,
      scale,
      bytes,
      // The page changed its size while it was drawn: strips may not fit together.
      changed: after.width !== page.width || after.height !== page.height,
      lazyMissing: after.lazy,
      onSurface: page.onSurface,
      words,
      wordsMs: page.wordsMs,
      wordsError,
      // Loading the images and reading the words.
      loadMs: Math.round(loadedMs),
      totalMs: Math.round(ChromeUtils.now() - started),
    };
  },
};
