/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.geckoview;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import org.mozilla.gecko.util.GeckoBundle;
import org.mozilla.gecko.util.ThreadUtils;

/** Manges the page content extraction */
@ExperimentalGeckoViewApi
public class PageExtractionController {
  /** Public constructor for PageExtractionController. */
  public PageExtractionController() {}

  /** Metadata about a page extracted by {@link SessionPageExtractor#getPageMetadata()} */
  public static class PageMetadata {
    /** JSON-LD types as defined by Schema.org */
    @NonNull public final String[] structuredDataTypes;

    /** Word count of all the content on the page */
    public final int wordCount;

    /** BCP 47 language tag of the page */
    @NonNull public final String language;

    /** Whether the page is likely readable by reader mode */
    public final boolean isReaderable;

    /**
     * Whether the page declares its content to be gated, for example behind a paywall or a
     * registration wall. Derived from the page's Schema.org {@code isAccessibleForFree} markup, so
     * this is only ever true for pages that annotate themselves.
     */
    public final boolean isGated;

    /**
     * Construct a new page metadata object.
     *
     * @param structuredDataTypes JSON-LD types as defined by Schema.org
     * @param wordCount word count of all the content on the page
     * @param language BCP 47 language tag of the page
     * @param isReaderable whether the page is likely readable by reader mode
     * @param isGated whether the page declares its content to be gated
     */
    public PageMetadata(
        @NonNull final String[] structuredDataTypes,
        final int wordCount,
        @NonNull final String language,
        final boolean isReaderable,
        final boolean isGated) {
      this.structuredDataTypes = structuredDataTypes;
      this.wordCount = wordCount;
      this.language = language;
      this.isReaderable = isReaderable;
      this.isGated = isGated;
    }

    /* package */ static PageMetadata fromBundle(@NonNull final GeckoBundle bundle) {
      final String[] structuredDataTypes = bundle.getStringArray("structuredDataTypes");
      final int wordCount = bundle.getInt("wordCount", -1);
      final String language = bundle.getString("language");
      final boolean isReaderable = bundle.getBoolean("isReaderable", false);
      final boolean isGated = bundle.getBoolean("isGated", false);

      return new PageMetadata(structuredDataTypes, wordCount, language, isReaderable, isGated);
    }
  }

  /** Options for controlling how text is extracted from a page. */
  public static class ContentParams {

    /**
     * When true, attempts to remove boilerplate content from the page using reader mode, falling
     * back to full extraction if unavailable.
     */
    public final boolean removeBoilerplate;

    /**
     * When true, returns plain prose instead of the default markdown-annotated text. Links
     * contribute their text but not their target, and whitespace within a paragraph is collapsed,
     * while the breaks between paragraphs are kept.
     */
    public final boolean useSimpleText;

    /**
     * Construct a new ContentParams.
     *
     * @param removeBoilerplate whether to remove boilerplate using reader mode
     * @param useSimpleText whether to return plain prose instead of markdown-annotated text
     */
    public ContentParams(final boolean removeBoilerplate, final boolean useSimpleText) {
      this.removeBoilerplate = removeBoilerplate;
      this.useSimpleText = useSimpleText;
    }

    /* package */ GeckoBundle toBundle() {
      final GeckoBundle bundle = new GeckoBundle(2);
      bundle.putBoolean("removeBoilerplate", removeBoilerplate);
      bundle.putBoolean("useSimpleText", useSimpleText);
      return bundle;
    }
  }

  /**
   * Session page extractor coordinates session messaging between the page extractor actor and
   * GeckoView.
   *
   * <p>Performs page extraction actions that are dependent on the page.
   */
  public static class SessionPageExtractor {

    // Events dispatched to GeckoViewPageExtractor
    private static final String GET_TEXT_CONTENT_EVENT = "GeckoView:PageExtractor:GetTextContent";
    private static final String GET_PAGE_METADATA_EVENT = "GeckoView:PageExtractor:GetPageMetadata";
    // Fork: the visible words of the page with their places on the screen.
    private static final String GET_SCREEN_STATE_EVENT = "GeckoView:PageExtractor:GetScreenState";
    private static final String GET_SCREEN_STATE_RESULT_KEY = "words";
    // Fork: the whole page as one JPEG.
    private static final String WRITE_PAGE_PICTURE_EVENT =
        "GeckoView:PageExtractor:WritePagePicture";
    private static final String WRITE_PAGE_PICTURE_RESULT_KEY = "picture";

    private static final String GET_TEXT_CONTENT_RESULT_KEY = "text";

    private final GeckoSession mSession;

    /**
     * Construct a new page extractor session.
     *
     * @param session that will be dispatching and receiving events.
     */
    public SessionPageExtractor(final GeckoSession session) {
      mSession = session;
    }

    /**
     * Gets the page content for the current page with default options.
     *
     * @return the content of the current page as a {@link String} or a {@link
     *     PageExtractionException} if an error occurs while extracting the page content
     */
    @HandlerThread
    public @NonNull GeckoResult<String> getPageContent() {
      return getPageContent(new ContentParams(false, false));
    }

    /**
     * Gets the page content for the current page using the provided options.
     *
     * @param options the options to control how the text is extracted
     * @return the content of the current page as a {@link String} or a {@link
     *     PageExtractionException} if an error occurs while extracting the page content
     */
    @HandlerThread
    public @NonNull GeckoResult<String> getPageContent(@NonNull final ContentParams options) {
      ThreadUtils.assertOnHandlerThread();
      return mSession
          .getEventDispatcher()
          .queryBundle(GET_TEXT_CONTENT_EVENT, options.toBundle())
          .then(
              result -> {
                if (result == null)
                  return GeckoResult.fromException(
                      new PageExtractionException(PageExtractionException.ERROR_NULL_RESULT));

                final String textContent = result.getString(GET_TEXT_CONTENT_RESULT_KEY);
                if (textContent == null)
                  return GeckoResult.fromException(
                      new PageExtractionException(PageExtractionException.ERROR_MALFORMED_RESULT));

                return GeckoResult.fromValue(textContent);
              },
              exception ->
                  GeckoResult.fromException(
                      new PageExtractionException(
                          PageExtractionException.ERROR_UNKNOWN, exception)));
    }

    /**
     * Fork: gets the visible words of the top document, with their places on the screen.
     *
     * @return a JSON array of {@code [text, left, top, right, bottom, block]} in reading order, in
     *     whole physical screen pixels, or a {@link PageExtractionException} if an error occurs
     */
    @HandlerThread
    public @NonNull GeckoResult<String> getScreenState() {
      ThreadUtils.assertOnHandlerThread();
      return mSession
          .getEventDispatcher()
          .queryBundle(GET_SCREEN_STATE_EVENT)
          .then(
              result -> {
                if (result == null)
                  return GeckoResult.fromException(
                      new PageExtractionException(PageExtractionException.ERROR_NULL_RESULT));

                final String words = result.getString(GET_SCREEN_STATE_RESULT_KEY);
                if (words == null)
                  return GeckoResult.fromException(
                      new PageExtractionException(PageExtractionException.ERROR_MALFORMED_RESULT));

                return GeckoResult.fromValue(words);
              },
              exception ->
                  GeckoResult.fromException(
                      new PageExtractionException(
                          PageExtractionException.ERROR_UNKNOWN, exception)));
    }

    /**
     * Fork: draws the whole page, without scrolling it, into a JPEG file.
     *
     * @param path the file to write, which the caller deletes, also after an error
     * @param wordsPath the file to write the words of the picture to, or null for none; the caller
     *     deletes it too
     * @param from the first row of the picture, in its own pixels
     * @param loadLazy whether to load first the images that wait for scrolling
     * @param budgetMs how long the drawing may take
     * @return a JSON object that describes the picture, or a {@link PageExtractionException}
     */
    @HandlerThread
    public @NonNull GeckoResult<String> writePagePicture(
        @NonNull final String path,
        @Nullable final String wordsPath,
        final int from,
        final boolean loadLazy,
        final int budgetMs) {
      ThreadUtils.assertOnHandlerThread();
      final GeckoBundle options = new GeckoBundle(5);
      options.putString("path", path);
      options.putString("wordsPath", wordsPath == null ? "" : wordsPath);
      options.putInt("from", from);
      options.putBoolean("loadLazy", loadLazy);
      options.putInt("budgetMs", budgetMs);
      return mSession
          .getEventDispatcher()
          .queryBundle(WRITE_PAGE_PICTURE_EVENT, options)
          .then(
              result -> {
                final String picture =
                    result == null ? null : result.getString(WRITE_PAGE_PICTURE_RESULT_KEY);
                if (picture == null)
                  return GeckoResult.fromException(
                      new PageExtractionException(PageExtractionException.ERROR_NULL_RESULT));

                return GeckoResult.fromValue(picture);
              },
              exception ->
                  GeckoResult.fromException(
                      new PageExtractionException(
                          PageExtractionException.ERROR_UNKNOWN, exception)));
    }

    /**
     * Gets metadata about the current page.
     *
     * @return a {@link PageMetadata} for the current page or a {@link PageExtractionException} if
     *     an error occurs
     */
    @HandlerThread
    public @NonNull GeckoResult<PageMetadata> getPageMetadata() {
      ThreadUtils.assertOnHandlerThread();
      return mSession
          .getEventDispatcher()
          .queryBundle(GET_PAGE_METADATA_EVENT)
          .then(
              result -> {
                if (result == null)
                  return GeckoResult.fromException(
                      new PageExtractionException(PageExtractionException.ERROR_NULL_RESULT));

                return GeckoResult.fromValue(PageMetadata.fromBundle(result));
              },
              exception ->
                  GeckoResult.fromException(
                      new PageExtractionException(
                          PageExtractionException.ERROR_UNKNOWN, exception)));
    }
  }

  /** The exception thrown when a page extraction fails */
  public static class PageExtractionException extends Exception {
    private static final long serialVersionUID = 1L;

    /** An error identifier for when the result is unexpectedly null */
    public static final String ERROR_NULL_RESULT = "NULL_RESULT";

    /** An error identifier for when the result is malformed e.g. the `text` key is missing */
    public static final String ERROR_MALFORMED_RESULT = "MALFORMED_RESULT";

    /**
     * An error identifier for when an unknown error occurs. This is likely to happen if an error
     * occurs in the toolkit layer that we don't know already know of.
     */
    public static final String ERROR_UNKNOWN = "UNKNOWN_ERROR";

    /**
     * The type of the error. One of {@link #ERROR_NULL_RESULT}, {@link #ERROR_MALFORMED_RESULT} or
     * {@link #ERROR_UNKNOWN}
     */
    @NonNull public final String errorType;

    /**
     * Construct a new page extraction exception.
     *
     * @param errorType the type of the error. One of {@link #ERROR_NULL_RESULT}, {@link
     *     #ERROR_MALFORMED_RESULT} or {@link #ERROR_UNKNOWN}
     */
    public PageExtractionException(@NonNull final String errorType) {
      super("Unable to extract page content: " + errorType);
      this.errorType = errorType;
    }

    /**
     * Construct a new page extraction exception.
     *
     * @param errorType the type of error. One of {@link #ERROR_NULL_RESULT}, {@link
     *     #ERROR_MALFORMED_RESULT} or {@link #ERROR_UNKNOWN}
     * @param cause the cause of the error
     */
    public PageExtractionException(@NonNull final String errorType, final Throwable cause) {
      super("Unable to extract page content: " + errorType, cause);
      this.errorType = errorType;
    }
  }
}
