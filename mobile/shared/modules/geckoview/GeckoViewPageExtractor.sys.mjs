/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this file,
 * You can obtain one at http://mozilla.org/MPL/2.0/. */

import { GeckoViewModule } from "resource://gre/modules/GeckoViewModule.sys.mjs";

const lazy = {};
ChromeUtils.defineESModuleGetters(lazy, {
  KakoPagePicture: "resource://gre/modules/KakoPagePicture.sys.mjs",
});

/**
 * GeckoViewModule to get the content of a page
 */
export class GeckoViewPageExtractor extends GeckoViewModule {
  onInit() {
    debug`onInit`;
    this.registerListener([
      "GeckoView:PageExtractor:GetTextContent",
      "GeckoView:PageExtractor:GetPageMetadata",
      // Fork: the visible words with their places on the screen.
      "GeckoView:PageExtractor:GetScreenState",
      // Fork: the whole page as one JPEG, written to a file.
      "GeckoView:PageExtractor:WritePagePicture",
    ]);
  }

  async onEvent(aEvent, aData, aCallback) {
    debug`onEvent: event=${aEvent}, data=${aData}`;
    switch (aEvent) {
      case "GeckoView:PageExtractor:GetTextContent": {
        try {
          await this.getActor("PageExtractor")
            .getText(aData ?? {})
            .then(
              result => {
                aCallback.onSuccess({
                  text: result.text,
                });
              },
              error =>
                aCallback.onError(`Could not get page text content: ${error}`)
            );
        } catch (error) {
          aCallback.onError(`Unable to get text from PageExtractor: ${error}`);
        }
        break;
      }
      case "GeckoView:PageExtractor:GetScreenState": {
        try {
          const words = await this.getActor("KakoScreenState").getWords();
          aCallback.onSuccess({ words });
        } catch (error) {
          aCallback.onError(`Unable to get the screen state: ${error}`);
        }
        break;
      }
      case "GeckoView:PageExtractor:WritePagePicture": {
        try {
          const picture = await lazy.KakoPagePicture.write(
            this.browser.browsingContext,
            aData.path,
            aData
          );
          aCallback.onSuccess({ picture: JSON.stringify(picture) });
        } catch (error) {
          aCallback.onError(`Unable to draw the page: ${error}`);
        }
        break;
      }
      case "GeckoView:PageExtractor:GetPageMetadata": {
        try {
          await this.getActor("PageExtractor")
            .getPageMetadata()
            .then(
              result => {
                aCallback.onSuccess({
                  structuredDataTypes: result.structuredDataTypes,
                  wordCount: result.wordCount,
                  language: result.language,
                  isReaderable: result.isReaderable,
                  isGated: result.isGated,
                });
              },
              error =>
                aCallback.onError(`Could not get page metadata: ${error}`)
            );
        } catch (error) {
          aCallback.onError(
            `Unable to get page metadata from PageExtractor: ${error}`
          );
        }
        break;
      }
    }
  }
}

const { debug, warn } = GeckoViewPageExtractor.initLogging(
  "GeckoViewPageExtractor"
);
