package com.typefoundry.letterpress.phpstorm;

import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

/**
 * The name of the component whose tag the caret is on, read from the text: {@code <OrderSummary}, {@code </OrderSummary},
 * {@code <twig:OrderSummary}. A component starts with a capital letter, an HTML tag does not.
 */
final class ComponentTag {
    private static final String PREFIX = "twig";

    private static final Pattern NAME = Pattern.compile("[A-Z][A-Za-z0-9_]*");

    private ComponentTag() {
    }

    /**
     * @return the name of the component without its prefix, null when the caret is not on the name of a component tag
     */
    static @Nullable String at(CharSequence text, int offset) {
        if (offset < 0 || offset > text.length()) {
            return null;
        }
        int start = offset;
        while (start > 0 && isNameChar(text.charAt(start - 1))) {
            start--;
        }
        int end = offset;
        while (end < text.length() && isNameChar(text.charAt(end))) {
            end++;
        }
        if (start == end) {
            return null;
        }

        // < or </ right before the name
        int bracket = start - 1;
        if (bracket >= 0 && '/' == text.charAt(bracket)) {
            bracket--;
        }
        if (bracket < 0 || '<' != text.charAt(bracket)) {
            return null;
        }

        String name = text.subSequence(start, end).toString();
        int colon = name.indexOf(':');
        if (colon >= 0) {
            if (!PREFIX.equals(name.substring(0, colon))) {
                return null;
            }
            name = name.substring(colon + 1);
        }

        return NAME.matcher(name).matches() ? name : null;
    }

    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || '_' == c || ':' == c;
    }
}
