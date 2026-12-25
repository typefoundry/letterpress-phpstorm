package com.typefoundry.letterpress.phpstorm;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import com.intellij.psi.search.FilenameIndex;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.search.PsiSearchHelper;
import com.intellij.psi.search.UsageSearchContext;
import com.intellij.psi.util.PsiTreeUtil;
import com.jetbrains.php.PhpIndex;
import com.jetbrains.php.lang.psi.elements.PhpAttribute;
import com.jetbrains.php.lang.psi.elements.PhpClass;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An e-mail component of Letterpress by the name of its tag, as the registry of Letterpress finds it:
 * the class with {@code #[AsEmailComponent]} whose name is the tag (the short name of the class when the attribute has
 * none); without a class, the template {@code <name>.html.twig} of the directory of the anonymous components.
 */
final class ComponentResolver {
    static final String ATTRIBUTE = "\\Typefoundry\\Letterpress\\Component\\AsEmailComponent";

    /** An argument of the attribute: name: 'X', template: "Y", or the first ones without a name */
    private static final Pattern ARGUMENT = Pattern.compile("(?:(\\w+)\\s*:\\s*)?(['\"])((?:\\\\.|(?!\\2).)*)\\2");

    private ComponentResolver() {
    }

    /**
     * The classes of the component; its template when it has no class. Empty when there is no such component.
     */
    static List<PsiElement> resolve(Project project, String name) {
        Collection<PhpClass> classes = classes(project, name);
        if (!classes.isEmpty()) {
            return new ArrayList<>(classes);
        }
        PsiFile template = anonymousTemplate(project, name);

        return null != template ? List.of(template) : List.of();
    }

    private static Collection<PhpClass> classes(Project project, String name) {
        Set<PhpClass> classes = new LinkedHashSet<>();
        // The name of the class: #[AsEmailComponent] without a name
        for (PhpClass phpClass : PhpIndex.getInstance(project).getClassesByName(name)) {
            if (name.equals(componentName(phpClass))) {
                classes.add(phpClass);
            }
        }
        // #[AsEmailComponent(name: 'OrderSummary')] on a class of another name: the name is a string in the PHP files
        PsiSearchHelper.getInstance(project).processElementsWithWord(
                (element, offsetInElement) -> {
                    PhpClass phpClass = PsiTreeUtil.getParentOfType(element, PhpClass.class);
                    if (null != phpClass && null != PsiTreeUtil.getParentOfType(element, PhpAttribute.class) && name.equals(componentName(phpClass))) {
                        classes.add(phpClass);
                    }

                    return true;
                },
                GlobalSearchScope.allScope(project),
                name,
                UsageSearchContext.IN_STRINGS,
                true
        );

        return classes;
    }

    /**
     * The name of the tag of a class with #[AsEmailComponent]: its name argument, or the short name of the class;
     * null for another class.
     */
    static @Nullable String componentName(PhpClass phpClass) {
        for (PhpAttribute attribute : phpClass.getAttributes()) {
            if (!ATTRIBUTE.equals(attribute.getFQN())) {
                continue;
            }
            String name = argument(attribute.getText(), "name", 0);

            return null != name ? name : phpClass.getName();
        }

        return null;
    }

    /**
     * An argument of an attribute given as a string: by its name, or by its position.
     */
    static @Nullable String argument(String attributeText, String argumentName, int position) {
        int open = attributeText.indexOf('(');
        if (open < 0) {
            return null;
        }
        Matcher matcher = ARGUMENT.matcher(attributeText.substring(open + 1));
        int index = 0;
        while (matcher.find()) {
            String argument = matcher.group(1);
            if (null == argument ? index == position : argumentName.equals(argument)) {
                return matcher.group(3);
            }
            index++;
        }

        return null;
    }

    /**
     * The attribute of this FQN on the class, null without it.
     */
    static @Nullable PhpAttribute attribute(PhpClass phpClass, String fqn) {
        for (PhpAttribute attribute : phpClass.getAttributes()) {
            if (fqn.equals(attribute.getFQN())) {
                return attribute;
            }
        }

        return null;
    }

    /**
     * The template of a component class: its template argument, or {@code <name>.html.twig} of a components
     * directory; null for a component that renders its HTML in PHP (Section, Button…).
     */
    static @Nullable PsiFile componentTemplate(PhpClass phpClass) {
        PhpAttribute attribute = attribute(phpClass, ATTRIBUTE);
        String name = componentName(phpClass);
        if (null == attribute || null == name) {
            return null;
        }
        String template = argument(attribute.getText(), "template", 1);

        return template(phpClass.getProject(), null != template ? template : "components/" + name + ".html.twig");
    }

    /**
     * A Twig template by its path as Twig knows it ("emails/orders/receipt.html.twig", "@Email/x.html.twig"): the
     * file whose path ends with it, the namespace left out.
     */
    static @Nullable PsiFile template(Project project, String path) {
        String suffix = "/" + path.replaceFirst("^@[^/]+/", "").replaceFirst("^/+", "");
        String fileName = suffix.substring(suffix.lastIndexOf('/') + 1);
        for (VirtualFile file : FilenameIndex.getVirtualFilesByName(fileName, GlobalSearchScope.allScope(project))) {
            if (file.getPath().endsWith(suffix)) {
                return PsiManager.getInstance(project).findFile(file);
            }
        }

        return null;
    }

    /**
     * The tags of the component in the templates of the project, whatever the engine: {@code <Name},
     * {@code <twig:Name}, {@code <x-Name}.
     */
    static List<PsiElement> usages(Project project, String name) {
        Pattern tag = Pattern.compile("<(?:\\w+:|x-)?" + Pattern.quote(name) + "(?![\\w:-])");
        List<PsiElement> usages = new ArrayList<>();
        for (PsiFile psiFile : EmailLineMarkerProvider.candidates(project, name)) {
            Matcher matcher = tag.matcher(psiFile.getViewProvider().getContents());
            while (matcher.find()) {
                // The name, not the <: the target is shown as the tag
                PsiElement element = psiFile.findElementAt(matcher.start() + 1);
                if (null != element) {
                    usages.add(element);
                }
            }
        }

        return usages;
    }

    /**
     * {@code <name>.html.twig}, in a directory named components first ({@code emails/components} by default).
     */
    private static @Nullable PsiFile anonymousTemplate(Project project, String name) {
        Collection<VirtualFile> files = FilenameIndex.getVirtualFilesByName(name + ".html.twig", GlobalSearchScope.allScope(project));
        VirtualFile found = null;
        for (VirtualFile file : files) {
            if (null == found || file.getPath().contains("/components/") && !found.getPath().contains("/components/")) {
                found = file;
            }
        }

        return null != found ? PsiManager.getInstance(project).findFile(found) : null;
    }
}
