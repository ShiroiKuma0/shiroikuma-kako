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
}
