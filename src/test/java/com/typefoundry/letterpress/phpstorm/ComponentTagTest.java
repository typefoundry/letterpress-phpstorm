package com.typefoundry.letterpress.phpstorm;

import junit.framework.TestCase;

public class ComponentTagTest extends TestCase {
    private static String at(String textWithCaret) {
        int caret = textWithCaret.indexOf('|');

        return ComponentTag.at(textWithCaret.replace("|", ""), caret);
    }

    public void testTheNameOfTheTag() {
        assertEquals("OrderSummary", at("<Order|Summary :items=\"items\" />"));
        assertEquals("OrderSummary", at("<|OrderSummary>"));
        assertEquals("OrderSummary", at("<OrderSummary|>"));
        assertEquals("OrderSummary", at("</Order|Summary>"));
        assertEquals("OrderSummary", at("<twig:Order|Summary>"));
        assertEquals("OrderSummary", at("<tw|ig:OrderSummary>"));
    }

    public void testNotAComponent() {
        assertNull(at("<ta|ble>"));
        assertNull(at("<other:Order|Summary>"));
        assertNull(at("{{ Order|Summary }}"));
        assertNull(at("<OrderSummary :ite|ms=\"items\" />"));
        assertNull(at("| "));
    }

    public void testTheArgumentsOfTheAttribute() {
        assertEquals("Card", ComponentResolver.argument("AsEmailComponent(name: 'Card')", "name", 0));
        assertEquals("Card", ComponentResolver.argument("AsEmailComponent('Card', 'x.html.twig')", "name", 0));
        assertEquals("Card", ComponentResolver.argument("AsEmailComponent(template: 'x.html.twig', name: \"Card\")", "name", 0));
        assertNull(ComponentResolver.argument("AsEmailComponent(template: 'x.html.twig')", "name", 0));
        assertNull(ComponentResolver.argument("AsEmailComponent", "name", 0));
    }
}
