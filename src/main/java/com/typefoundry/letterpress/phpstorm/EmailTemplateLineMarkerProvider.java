package com.typefoundry.letterpress.phpstorm;

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo;
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.openapi.util.NotNullLazyValue;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.jetbrains.php.lang.psi.elements.PhpAttribute;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * The icon in the gutter of {@code #[AsEmail(template: '…')]}: the template of the e-mail. A component
 * ({@code #[AsEmailComponent]}) has none: its template has the icon that leads back to it.
 */
public final class EmailTemplateLineMarkerProvider extends RelatedItemLineMarkerProvider {
    static final String ATTRIBUTE = "\\Typefoundry\\Letterpress\\Email\\AsEmail";

    @Override
    protected void collectNavigationMarkers(@NotNull PsiElement element, @NotNull Collection<? super RelatedItemLineMarkerInfo<?>> result) {
        // The first leaf of the attribute: AsEmail of #[AsEmail(…)]
        if (null != element.getFirstChild()) {
            return;
        }
        PhpAttribute attribute = PsiTreeUtil.getParentOfType(element, PhpAttribute.class);
        if (null == attribute || attribute.getTextRange().getStartOffset() != element.getTextRange().getStartOffset() || !ATTRIBUTE.equals(attribute.getFQN())) {
            return;
        }
        String template = ComponentResolver.argument(attribute.getText(), "template", 0);
        if (null == template) {
            return;
        }

        result.add(NavigationGutterIconBuilder.create(EmailLineMarkerProvider.ICON)
                .setTargets(NotNullLazyValue.lazy(() -> {
                    PsiFile file = ComponentResolver.template(element.getProject(), template);

                    return null != file ? List.of(file) : List.<PsiElement>of();
                }))
                .setTooltipText("Letterpress: the template of the e-mail")
                .setEmptyPopupText("No template " + template)
                .createLineMarkerInfo(element));
    }
}
