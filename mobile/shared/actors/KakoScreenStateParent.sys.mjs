/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/*
 * Fork (白い熊 火狐): the parent side of KakoScreenStateChild. GeckoViewModule code runs in
 * the parent process, so the module reaches the page through this actor.
 */

// In characters. The answer crosses the binder as UTF-16, so this is 512 kB of
// the about 1 MB that all calls of a process share.
const MAX_ANSWER_LENGTH = 256 * 1024;
// The words of a whole page go into a file, not over the binder.
const MAX_PAGE_WORDS_LENGTH = 32 * 1024 * 1024;

export class KakoScreenStateParent extends JSWindowActorParent {
  // No receiveMessage on purpose: the child lives in an untrusted web process
  // and may only answer, never ask.

  /** @returns {Promise<string>} the JSON of the child's getWords(). */
  async getWords() {
    const words = await this.sendQuery("KakoScreenState:GetWords");
    if (typeof words !== "string") {
      throw new Error(`KakoScreenState: the answer is a ${typeof words}`);
    }
    if (words.length > MAX_ANSWER_LENGTH) {
      throw new Error(
        `KakoScreenState: the answer is too long (${words.length})`
      );
    }
    return words;
  }

  /**
   * The size of the whole page, for `page_picture`.
   *
   * @param {object} options  see KakoScreenStateChild
   * @returns {Promise<object>} width, height (CSS px), scale (picture px per
   *   CSS px), background, lazy (images not loaded), onSurface, and the words
   *   as an array when they were asked for and could be read
   */
  async getPage(options) {
    const page = await this.sendQuery("KakoScreenState:GetPage", options);
    const within = (n, max) => Number.isFinite(n) && n > 0 && n <= max;
    if (
      !within(page?.width, 65500) ||
      !within(page.height, 1e7) ||
      !within(page.scale, 8) ||
      !/^rgb\(\d+, \d+, \d+\)$/.test(page.background)
    ) {
      throw new Error(`KakoScreenState: bad page ${JSON.stringify(page)}`);
    }
    let words = null;
    if (
      typeof page.words === "string" &&
      page.words.length <= MAX_PAGE_WORDS_LENGTH
    ) {
      words = JSON.parse(page.words).filter(
        word =>
          Array.isArray(word) &&
          word.length === 6 &&
          typeof word[0] === "string" &&
          word.slice(1).every(Number.isSafeInteger)
      );
    }
    return { ...page, words, lazy: Number(page.lazy) || 0 };
  }
}
