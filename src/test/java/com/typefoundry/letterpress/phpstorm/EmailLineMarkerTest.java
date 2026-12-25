package com.typefoundry.letterpress.phpstorm;

import com.intellij.codeInsight.daemon.GutterMark;
import com.intellij.codeInsight.daemon.LineMarkerInfo;
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo;
import com.intellij.navigation.GotoRelatedItem;
import com.intellij.psi.PsiElement;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.jetbrains.php.lang.psi.elements.PhpClass;

import java.util.List;

public class EmailLineMarkerTest extends BasePlatformTestCase {
    @Override
    protected void setUp() throws Exception {
        super.setUp();
        myFixture.addFileToProject("vendor/Attributes.php", "<?php\n"
                + "namespace Typefoundry\\Letterpress\\Component { #[\\Attribute] final class AsEmailComponent { public function __construct(public ?string $name = null, public ?string $template = null) {} } }\n"
                + "namespace Typefoundry\\Letterpress\\Email { #[\\Attribute] final class AsEmail { public function __construct(public string $template) {} } }\n");
        myFixture.addFileToProject("src/Email/OrderReceiptEmail.php", "<?php\nnamespace App\\Email;\nuse Typefoundry\\Letterpress\\Email\\AsEmail;\n\n"
                + "#[AsEmail(template: 'emails/orders/receipt.html.twig')]\nfinal class OrderReceiptEmail {}\n");
        myFixture.addFileToProject("src/Email/Component/OrderSummary.php", "<?php\nnamespace App\\Email\\Component;\nuse Typefoundry\\Letterpress\\Component\\AsEmailComponent;\n\n"
                + "#[AsEmailComponent]\nfinal class OrderSummary {}\n");
        myFixture.addFileToProject("templates/emails/orders/other.html.twig", "<Html><OrderSummary :items=\"items\" /><Note>x</Note></Html>");
    }

    private List<PsiElement> targets(String path, String template) {
        myFixture.configureFromExistingVirtualFile(myFixture.addFileToProject(path, template).getVirtualFile());
        List<GutterMark> gutters = myFixture.findAllGutters().stream()
                .filter(gutter -> null != gutter.getTooltipText() && gutter.getTooltipText().startsWith("Letterpress"))
                .toList();
        assertEquals(1, gutters.size());
        LineMarkerInfo<?> info = ((LineMarkerInfo.LineMarkerGutterIconRenderer<?>) gutters.get(0)).getLineMarkerInfo();

        // On the line of the first tag
        int firstTag = template.indexOf('<', template.lastIndexOf("#}") + 1);
        assertEquals(myFixture.getEditor().getDocument().getLineNumber(firstTag), myFixture.getEditor().getDocument().getLineNumber(info.startOffset));

        return ((RelatedItemLineMarkerInfo<?>) info).createGotoRelatedItems().stream().map(GotoRelatedItem::getElement).toList();
    }

    public void testTheClassOfAnEmail() {
        List<PsiElement> targets = targets("templates/emails/orders/receipt.html.twig",
                "{%- set p = {} -%}\n{# a comment #}\n<Html lang=\"ru\">\n    <Body>x</Body>\n</Html>\n");

        assertEquals(1, targets.size());
        assertEquals("\\App\\Email\\OrderReceiptEmail", ((PhpClass) targets.get(0)).getFQN());
    }

    public void testTheClassOfAComponent() {
        // The class only, not the tags: the icon opens it at once
        List<PsiElement> targets = targets("templates/emails/components/OrderSummary.html.twig",
                "{# @var this \\App\\Email\\Component\\OrderSummary #}\n<Row class=\"mb-3\">\n    <Column>x</Column>\n</Row>\n");

        assertEquals(1, targets.size());
        assertEquals("\\App\\Email\\Component\\OrderSummary", ((PhpClass) targets.get(0)).getFQN());
    }

    public void testTheTagsOfAnAnonymousComponentWithoutItself() {
        // No class: the tags in the other templates, not the <Note /> of its own comment
        List<PsiElement> targets = targets("templates/emails/components/Note.html.twig",
                "{#- <Note />: a remark -#}\n<Section>\n    <Text>note</Text>\n</Section>\n");

        assertEquals(1, targets.size());
        assertEquals("other.html.twig", targets.get(0).getContainingFile().getName());
    }

    public void testATemplateOfAnotherEngine() {
        // An anonymous component in plain HTML: its tags
        List<PsiElement> targets = targets("templates/emails/components/Note.html", "<Section>\n    <Text>note</Text>\n</Section>\n");

        assertEquals(1, targets.size());
        assertEquals("other.html.twig", targets.get(0).getContainingFile().getName());
    }

    public void testNoIconOnAnHtmlPage() {
        myFixture.configureByText("page.html.twig", "<html><body>x</body></html>");

        assertTrue(myFixture.findAllGutters().stream().noneMatch(gutter -> null != gutter.getTooltipText() && gutter.getTooltipText().startsWith("Letterpress")));
    }

    public void testTheTemplateFromTheAttributeOfAnEmail() {
        myFixture.addFileToProject("templates/emails/orders/receipt.html.twig", "<Html lang=\"ru\"></Html>");
        myFixture.configureFromExistingVirtualFile(myFixture.findFileInTempDir("src/Email/OrderReceiptEmail.php"));
        List<GutterMark> gutters = letterpress();

        assertEquals(1, gutters.size());
        List<PsiElement> targets = ((RelatedItemLineMarkerInfo<?>) ((LineMarkerInfo.LineMarkerGutterIconRenderer<?>) gutters.get(0)).getLineMarkerInfo())
                .createGotoRelatedItems().stream().map(GotoRelatedItem::getElement).toList();
        assertEquals(1, targets.size());
        assertEquals("receipt.html.twig", ((com.intellij.psi.PsiFile) targets.get(0)).getName());
    }

    public void testNoIconOnTheAttributeOfAComponent() {
        myFixture.configureFromExistingVirtualFile(myFixture.findFileInTempDir("src/Email/Component/OrderSummary.php"));

        assertTrue(letterpress().isEmpty());
    }

    private List<GutterMark> letterpress() {
        return myFixture.findAllGutters().stream()
                .filter(gutter -> null != gutter.getTooltipText() && gutter.getTooltipText().startsWith("Letterpress"))
                .toList();
    }
}
