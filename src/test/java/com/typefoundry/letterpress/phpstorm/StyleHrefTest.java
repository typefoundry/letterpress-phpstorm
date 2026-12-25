package com.typefoundry.letterpress.phpstorm;

import junit.framework.TestCase;

public class StyleHrefTest extends TestCase {
    private static String at(String textWithCaret) {
        int caret = textWithCaret.indexOf('|');

        return StyleHref.at(textWithCaret.replace("|", ""), caret);
    }

    public void testTheHrefOfTheStyle() {
        assertEquals("emails/css/receipt.css", at("<Style href=\"emails/css/re|ceipt.css\" />"));
        assertEquals("emails/css/receipt.css", at("<Style href=\"|emails/css/receipt.css\" />"));
        assertEquals("emails/css/receipt.css", at("<Style href=\"emails/css/receipt.css|\" />"));
        assertEquals("emails/css/receipt.css", at("<twig:Style href='emails/css/re|ceipt.css' />"));
        assertEquals("@Email/css/receipt.css", at("<Style media=\"screen\"\n       href=\"@Email/css/re|ceipt.css\" />"));
    }

    public void testNotTheHrefOfAStyle() {
        assertNull(at("<link href=\"emails/css/re|ceipt.css\" />"));
        assertNull(at("<Styles href=\"emails/css/re|ceipt.css\" />"));
        assertNull(at("<Style class=\"re|ceipt\" href=\"emails/css/receipt.css\" />"));
        assertNull(at("<Style href=\"{{ css|_path }}\" />"));
        assertNull(at("<Style href=\"emails/css/receipt.css\" /> te|xt"));
        assertNull(at("| "));
    }
}
