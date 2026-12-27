/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/*
 * Fork (白い熊 火狐): the parent side of KakoScreenStateChild. GeckoViewModule code runs in
 * the parent process, so the module reaches the page through this actor.
 */
export class KakoScreenStateParent extends JSWindowActorParent {
  /** @returns {Promise<string>} the JSON of the child's getWords(). */
  getWords() {
    return this.sendQuery("KakoScreenState:GetWords");
  }
}
