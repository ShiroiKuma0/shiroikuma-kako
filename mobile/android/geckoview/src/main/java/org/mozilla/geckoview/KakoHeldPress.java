/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.geckoview;

import androidx.annotation.AnyThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.UiThread;

/**
 * Fork: the held press. A page can cancel the long press of a finger, and the context menu
 * then never opens. Content tells the session what is under the finger all the same; the
 * session hands the showing of the menu to the gate, which shows it only when the finger stays
 * down a while longer. Only a view knows whether the finger is still down, so the view sets the
 * gate. With no gate such a menu is not shown at all.
 */
@AnyThread
public final class KakoHeldPress {
  private KakoHeldPress() {}

  /** Decides whether, and when, the menu of a long press the page cancelled is shown. */
  public interface Gate {
    /**
     * Called on the UI thread.
     *
     * @param session the session the press was in
     * @param show shows the menu; run it on the UI thread, or not at all
     */
    @UiThread
    void defer(@NonNull GeckoSession session, @NonNull Runnable show);
  }

  /** The gate in force, or null. */
  public static volatile @Nullable Gate gate;
}
