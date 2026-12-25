package com.typefoundry.letterpress.phpstorm;

import com.intellij.codeInspection.InspectionSuppressor;
import com.intellij.codeInspection.SuppressQuickFix;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.xml.XmlAttribute;
import com.intellij.psi.xml.XmlTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * The prefixes of Letterpress are not XML namespaces: {@code <Row mobile:columns="2" dark:background="…">},
 * {@code <twig:OrderSummary>}. The inspection "Unbound namespace prefix" is silenced for them, on the tags of the
 * components only (a capital letter); a prefix of another kind, or on an HTML tag, is still reported.
 */
public final class NamespacePrefixSuppressor implements InspectionSuppressor {
    static final String INSPECTION = "XmlUnboundNsPrefix";

    private static final Set<String> ATTRIBUTE_PREFIXES = Set.of("mobile", "dark");

    private static final String TAG_PREFIX = "twig";

    @Override
    public boolean isSuppressedFor(@NotNull PsiElement element, @NotNull String toolId) {
        if (!INSPECTION.equals(toolId)) {
            return false;
        }

        XmlAttribute attribute = PsiTreeUtil.getParentOfType(element, XmlAttribute.class, false);
        if (null != attribute) {
            return ATTRIBUTE_PREFIXES.contains(attribute.getNamespacePrefix()) && isComponent(attribute.getParent());
        }

        XmlTag tag = PsiTreeUtil.getParentOfType(element, XmlTag.class, false);

        return null != tag && TAG_PREFIX.equals(tag.getNamespacePrefix()) && isComponent(tag);
    }

    @Override
    public SuppressQuickFix @NotNull [] getSuppressActions(@Nullable PsiElement element, @NotNull String toolId) {
        return SuppressQuickFix.EMPTY_ARRAY;
    }

    private static boolean isComponent(@Nullable XmlTag tag) {
        if (null == tag) {
            return false;
        }
        String name = tag.getLocalName();

        return !name.isEmpty() && Character.isUpperCase(name.charAt(0));
    }
}
