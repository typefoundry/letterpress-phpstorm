package com.typefoundry.letterpress.phpstorm;

import com.intellij.codeInsight.daemon.RelatedItemLineMarkerInfo;
import com.intellij.codeInsight.daemon.RelatedItemLineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.IconLoader;
import com.intellij.openapi.util.NotNullLazyValue;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.search.PsiSearchHelper;
import com.intellij.psi.search.UsageSearchContext;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.psi.xml.XmlTag;
import com.intellij.psi.xml.XmlTokenType;
import com.jetbrains.php.lang.psi.elements.PhpAttribute;
import com.jetbrains.php.lang.psi.elements.PhpClass;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.Icon;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The icon in the gutter of a Letterpress template, on its first tag ({@code <Html lang="ru">}, the root tag of a
 * component): who uses the template. It is put on the HTML of the file, whatever the template engine around it
 * (Twig, Blade, plain HTML…):
 * - the PHP classes whose attribute names the template ({@code #[AsEmail(template: '…')]}, {@code #[AsEmailComponent(template: '…')]});
 * - any other file that names it in a string ({@code render('…')}, {@code {% include '…' %}}, {@code @include('…')});
 * - for the template of a component: its class, and its tags in the templates.
 */
public final class EmailLineMarkerProvider extends RelatedItemLineMarkerProvider {
    static final Icon ICON = IconLoader.getIcon("/icons/letterpress.svg", EmailLineMarkerProvider.class);

    /** The first tag of a Letterpress template: a component, capitalized, with a prefix or not (twig:Html, x-Html) */
    private static final Pattern COMPONENT_TAG = Pattern.compile("(?:[\\w-]+[:\\-])?[A-Z][A-Za-z0-9_]*");

    @Override
    protected void collectNavigationMarkers(@NotNull PsiElement element, @NotNull java.util.Collection<? super RelatedItemLineMarkerInfo<?>> result) {
        // The < of the first tag of the HTML of the file: one marker on its line
        if (null == element.getNode() || XmlTokenType.XML_START_TAG_START != element.getNode().getElementType()) {
            return;
        }
        if (!(element.getParent() instanceof XmlTag tag) || !COMPONENT_TAG.matcher(tag.getName()).matches()) {
            return;
        }
        PsiFile file = element.getContainingFile();
        if (null == file || null == file.getVirtualFile() || PsiTreeUtil.findChildOfType(file, XmlTag.class) != tag) {
            return;
        }

        result.add(NavigationGutterIconBuilder.create(ICON)
                .setTargets(NotNullLazyValue.lazy(() -> targets(file.getOriginalFile())))
                .setTooltipText("Letterpress: who uses the template")
                .setEmptyPopupText("The template is used nowhere")
                .setCellRenderer(() -> new TargetRenderer())
                .createLineMarkerInfo(element));
    }

    /**
     * The users of the template: the classes and the files that name it, then, for a component, its class and its tags.
     */
    static List<PsiElement> targets(PsiFile template) {
        Project project = template.getProject();
        VirtualFile file = template.getVirtualFile();
        Set<PsiElement> targets = new LinkedHashSet<>();
        Set<String> components = new LinkedHashSet<>();

        // The path of the template in a string, anywhere: PHP, Twig, Blade…
        String fileName = file.getName();
        Pattern string = Pattern.compile("(['\"])([^'\"\\n]*" + Pattern.quote(fileName) + ")\\1");
        for (PsiFile candidate : candidates(project, word(fileName))) {
            Matcher matcher = string.matcher(candidate.getViewProvider().getContents());
            while (matcher.find()) {
                if (!names(matcher.group(2), file)) {
                    continue;
                }
                PsiElement element = candidate.findElementAt(matcher.start(2));
                if (null == element || element.getContainingFile().getVirtualFile().equals(file)) {
                    continue;
                }
                PhpAttribute attribute = PsiTreeUtil.getParentOfType(element, PhpAttribute.class);
                PhpClass phpClass = null != attribute ? PsiTreeUtil.getParentOfType(attribute, PhpClass.class) : null;
                if (null != phpClass) {
                    targets.add(phpClass);
                    String component = ComponentResolver.componentName(phpClass);
                    if (null != component) {
                        components.add(component);
                    }
                } else {
                    targets.add(element);
                }
            }
        }

        // A component by the name of its file: OrderSummary.html.twig, OrderSummary.blade.php
        String name = word(fileName);
        if (COMPONENT_TAG.matcher(name).matches()) {
            List<PsiElement> resolved = ComponentResolver.resolve(project, name);
            for (PsiElement component : resolved) {
                if (component instanceof PhpClass phpClass) {
                    PsiFile componentTemplate = ComponentResolver.componentTemplate(phpClass);
                    if (null != componentTemplate && file.equals(componentTemplate.getVirtualFile())) {
                        targets.add(phpClass);
                        components.add(name);
                    }
                } else if (component instanceof PsiFile anonymous && file.equals(anonymous.getVirtualFile())) {
                    components.add(name);
                }
            }
            // An anonymous component of another engine (components/Note.html, Note.blade.php): the file itself
            if (resolved.isEmpty() && file.getPath().contains("/components/")) {
                components.add(name);
            }
        }

        // The template of a component with a class (or of an e-mail): its classes only, the icon goes straight to them
        List<PsiElement> classes = targets.stream().filter(target -> target instanceof PhpClass).toList();
        if (!classes.isEmpty()) {
            return classes;
        }

        // An anonymous component: its tags in the other templates
        for (String component : components) {
            for (PsiElement usage : ComponentResolver.usages(project, component)) {
                if (!file.equals(usage.getContainingFile().getVirtualFile())) {
                    targets.add(usage);
                }
            }
        }

        return new ArrayList<>(targets);
    }

    /**
     * The files of the project with this word, in any context: the strings of PHP, of the templates.
     */
    static List<PsiFile> candidates(Project project, String word) {
        List<PsiFile> files = new ArrayList<>();
        PsiManager manager = PsiManager.getInstance(project);
        PsiSearchHelper.getInstance(project).processCandidateFilesForText(
                GlobalSearchScope.projectScope(project),
                UsageSearchContext.ANY,
                true,
                word,
                virtualFile -> {
                    PsiFile psiFile = manager.findFile(virtualFile);
                    if (null != psiFile) {
                        files.add(psiFile);
                    }

                    return true;
                }
        );

        return files;
    }

    /**
     * The name of a file up to its first dot: receipt.html.twig → receipt.
     */
    private static String word(String fileName) {
        int dot = fileName.indexOf('.');

        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    /**
     * Whether a path of a string ("emails/orders/receipt.html.twig", "@Email/orders/receipt.html.twig") is this file.
     */
    private static boolean names(String path, VirtualFile file) {
        String suffix = "/" + path.replaceFirst("^@[^/]+/", "").replaceFirst("^/+", "");

        return file.getPath().endsWith(suffix);
    }

    /**
     * A target in the list: the class, or the file and the line.
     */
    private static final class TargetRenderer extends com.intellij.ide.util.DefaultPsiElementCellRenderer {
        @Override
        public String getElementText(PsiElement element) {
            if (element instanceof PhpClass phpClass) {
                return phpClass.getName();
            }
            PsiFile file = element.getContainingFile();
            int line = null != file.getViewProvider().getDocument() ? file.getViewProvider().getDocument().getLineNumber(element.getTextOffset()) + 1 : 0;

            return file.getName() + ":" + line;
        }

        @Override
        public @Nullable String getContainerText(PsiElement element, String name) {
            PsiFile file = element.getContainingFile();

            return null != file.getVirtualFile() && null != file.getVirtualFile().getParent() ? file.getVirtualFile().getParent().getPath() : null;
        }
    }
}
