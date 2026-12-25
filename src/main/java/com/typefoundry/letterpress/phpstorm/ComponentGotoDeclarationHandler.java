package com.typefoundry.letterpress.phpstorm;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.openapi.editor.Editor;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ctrl+click (Go to Declaration) on the tag of an e-mail component in a Twig template: its PHP class, or its template;
 * on the href of a {@code <Style>}: the stylesheet.
 */
public final class ComponentGotoDeclarationHandler implements GotoDeclarationHandler {
    @Override
    public PsiElement @Nullable [] getGotoDeclarationTargets(@Nullable PsiElement sourceElement, int offset, Editor editor) {
        if (null == sourceElement) {
            return null;
        }
        PsiFile file = sourceElement.getContainingFile();
        if (null == file || !file.getName().endsWith(".twig")) {
            return null;
        }
        CharSequence text = editor.getDocument().getCharsSequence();
        // <Style href="emails/css/receipt.css" />: the stylesheet, found as Letterpress finds it, as the templates are
        String href = StyleHref.at(text, offset);
        if (null != href) {
            PsiFile stylesheet = ComponentResolver.template(sourceElement.getProject(), href);

            return null != stylesheet ? new PsiElement[]{stylesheet} : null;
        }
        String name = ComponentTag.at(text, offset);
        if (null == name) {
            return null;
        }
        List<PsiElement> targets = ComponentResolver.resolve(sourceElement.getProject(), name);

        return targets.isEmpty() ? null : targets.toArray(PsiElement.EMPTY_ARRAY);
    }
}
