package com.typefoundry.letterpress.phpstorm;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import com.jetbrains.php.lang.psi.elements.PhpClass;

public class ComponentNavigationTest extends BasePlatformTestCase {
    private static final String ATTRIBUTE = "namespace Typefoundry\\Letterpress\\Component;\n#[\\Attribute] final class AsEmailComponent { public function __construct(public ?string $name = null, public ?string $template = null) {} }\n";

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        myFixture.addFileToProject("vendor/AsEmailComponent.php", "<?php\n" + ATTRIBUTE);
        myFixture.addFileToProject("src/Email/Component/OrderSummary.php", "<?php\nnamespace App\\Email\\Component;\n"
                + "use Typefoundry\\Letterpress\\Component\\AsEmailComponent;\n"
                + "#[AsEmailComponent(template: 'emails/components/OrderSummary.html.twig')]\nfinal class OrderSummary {}\n");
        myFixture.addFileToProject("src/Email/Component/ProductCardComponent.php", "<?php\nnamespace App\\Email\\Component;\n"
                + "#[\\Typefoundry\\Letterpress\\Component\\AsEmailComponent(name: 'ProductCard')]\nfinal class ProductCardComponent {}\n");
        // Not a component: a class of the same name without the attribute
        myFixture.addFileToProject("src/Model/Banner.php", "<?php\nnamespace App\\Model;\nfinal class Banner {}\n");
        myFixture.addFileToProject("templates/emails/components/Banner.html.twig", "<div>banner</div>");
        myFixture.addFileToProject("templates/emails/components/OrderSummary.html.twig", "<div>summary</div>");
        myFixture.addFileToProject("templates/emails/css/receipt.css", ".receipt { color: red; }");
    }

    private PsiElement[] targets(String template) {
        myFixture.configureByText("email.html.twig", template);
        int offset = myFixture.getCaretOffset();
        PsiElement source = myFixture.getFile().findElementAt(offset);
        PsiElement[] targets = new ComponentGotoDeclarationHandler().getGotoDeclarationTargets(source, offset, myFixture.getEditor());

        return null == targets ? new PsiElement[0] : targets;
    }

    public void testTheClassOfTheComponent() {
        PsiElement[] targets = targets("<Container>\n    <Order<caret>Summary :items=\"items\" />\n</Container>");

        assertEquals(1, targets.length);
        assertEquals("\\App\\Email\\Component\\OrderSummary", ((PhpClass) targets[0]).getFQN());
    }

    public void testTheClosingTagAndThePrefix() {
        assertEquals(1, targets("<OrderSummary></Order<caret>Summary>").length);
        assertEquals(1, targets("<twig:Order<caret>Summary />").length);
    }

    public void testTheNameOfTheAttribute() {
        PsiElement[] targets = targets("<Product<caret>Card />");

        assertEquals(1, targets.length);
        assertEquals("ProductCardComponent", ((PhpClass) targets[0]).getName());
    }

    public void testTheTemplateOfAComponentWithoutAClass() {
        PsiElement[] targets = targets("<Ban<caret>ner />");

        assertEquals(1, targets.length);
        assertEquals("Banner.html.twig", ((PsiFile) targets[0]).getName());
    }

    public void testNothingForAnUnknownTagOrOutOfTwig() {
        assertEquals(0, targets("<Unk<caret>nown />").length);
        assertEquals(0, targets("<ta<caret>ble></table>").length);

        myFixture.configureByText("email.html", "<Order<caret>Summary />");
        int offset = myFixture.getCaretOffset();
        assertNull(new ComponentGotoDeclarationHandler().getGotoDeclarationTargets(myFixture.getFile().findElementAt(offset), offset, myFixture.getEditor()));
    }

    public void testTheHandlerIsRegistered() {
        assertTrue(GotoDeclarationHandler.EP_NAME.getExtensionList().stream().anyMatch(handler -> handler instanceof ComponentGotoDeclarationHandler));
    }

    public void testTheStylesheetOfAStyle() {
        PsiElement[] targets = targets("<Head>\n    <Style href=\"emails/css/re<caret>ceipt.css\" />\n</Head>");

        assertEquals(1, targets.length);
        assertEquals("receipt.css", ((PsiFile) targets[0]).getName());
    }

    public void testAStylesheetThatIsNotThere() {
        assertEquals(0, targets("<Style href=\"emails/css/mis<caret>sing.css\" />").length);
    }
}
