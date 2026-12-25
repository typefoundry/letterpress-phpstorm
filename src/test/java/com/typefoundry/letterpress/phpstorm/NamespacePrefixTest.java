package com.typefoundry.letterpress.phpstorm;

import com.intellij.codeInsight.daemon.impl.HighlightInfo;
import com.intellij.codeInsight.daemon.impl.analysis.XmlUnboundNsPrefixInspection;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;

import java.util.List;

public class NamespacePrefixTest extends BasePlatformTestCase {
    @Override
    protected void setUp() throws Exception {
        super.setUp();
        myFixture.enableInspections(new XmlUnboundNsPrefixInspection());
    }

    private List<String> unbound(String fileName, String text) {
        myFixture.configureByText(fileName, text);

        return myFixture.doHighlighting().stream()
                .filter(info -> null != info.getDescription() && info.getDescription().contains("is not bound"))
                .map(HighlightInfo::getText)
                .toList();
    }

    // The inspection skips a tag without a descriptor: without the web-types of the project <Row> has none, an HTML
    // tag written with a capital letter (<Table>) has one and stands for a component here

    public void testThePrefixesOfAComponent() {
        assertEmpty(unbound("sale.html.twig",
                "<Table mobile:columns=\"2\" dark:background=\"black\">{% if x %}<twig:Card />{% endif %}</Table>"));
        assertEmpty(unbound("note.html", "<Div mobile:padding=\"16\"><P dark:color=\"white\">x</P></Div>"));
    }

    public void testOtherPrefixesAreStillReported() {
        assertEquals(List.of("other"), unbound("a.html.twig", "<Table other:columns=\"2\"></Table>"));
        assertEquals(List.of("mobile"), unbound("b.html.twig", "<table mobile:columns=\"2\"></table>"));
        assertEquals(List.of("other"), unbound("c.html.twig", "<other:Card />"));
    }
}
