package com.typefoundry.letterpress.phpstorm;

import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * The stylesheet of a {@code <Style href="emails/css/receipt.css" />} whose value the caret is on, read from the text:
 * {@code <Style>} and {@code <twig:Style>}, the value in double or single quotes.
 */
final class StyleHref {
    /** The tag and its attributes before the value: {@code <Style href="}, {@code <twig:Style media="x" href='} */
    private static final Pattern BEFORE = Pattern.compile("<(?:twig:)?Style\\b[^<>]*\\shref\\s*=\\s*$");

    private StyleHref() {
    }

    /**
     * @return the path of the href (as Letterpress finds it, as the templates are), null when the caret is not in the
     *         href of a {@code <Style>}
     */
    static @Nullable String at(CharSequence text, int offset) {
        if (offset < 0 || offset > text.length()) {
            return null;
        }
        // The opening quote: the first one before the caret on the line
        int open = offset - 1;
        while (open >= 0 && '"' != text.charAt(open) && '\'' != text.charAt(open)) {
            if ('\n' == text.charAt(open) || '>' == text.charAt(open) || '<' == text.charAt(open)) {
                return null;
            }
            open--;
        }
        if (open < 0) {
            return null;
        }
        char quote = text.charAt(open);
        int close = open + 1;
        while (close < text.length() && quote != text.charAt(close)) {
            if ('\n' == text.charAt(close)) {
                return null;
            }
            close++;
        }
        if (close >= text.length() || offset > close) {
            return null;
        }

        // What comes before the value: the tag <Style … href=, on its line or the lines before
        int tagStart = open;
        while (tagStart > 0 && '<' != text.charAt(tagStart)) {
            tagStart--;
        }
        if (!BEFORE.matcher(text.subSequence(tagStart, open)).find()) {
            return null;
        }
        String path = text.subSequence(open + 1, close).toString().trim();

        // A value made by Twig ({{ … }}) is not a path
        return path.isEmpty() || path.contains("{{") || path.contains("{%") ? null : path;
    }
}
