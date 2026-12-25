# Letterpress for PhpStorm

Ctrl+click (Go to Declaration) on an e-mail component of Letterpress in a Twig template opens it:

- `<OrderSummary>`, `</OrderSummary>`, `<twig:OrderSummary>` → the PHP class with `#[AsEmailComponent]` of that name
  (its `name:` argument, or the short name of the class when it has none), in the project or in `vendor/`;
- a component without a class → its template, `OrderSummary.html.twig`, from a `components` directory first.

Ctrl+click on the `href` of a stylesheet, `<Style href="emails/css/receipt.css" />` (or `<twig:Style …>`), opens the
CSS file, found as Letterpress finds it, as the templates are: the file whose path ends with the href, a Twig namespace
(`@Email/…`) left out.

An icon in the gutter of the first tag of a template (`<Html lang="ru">`, the root tag of a component), whatever its
engine (Twig, Blade, HTML), lists who uses it:

- the class with `#[AsEmail(template: '…')]` or `#[AsEmailComponent]` that names the template;
- the other files that name it (`render('…')`, `{% include '…' %}`);
- for a component: its tags in the templates.

On the PHP side only `#[AsEmail(template: '…')]` has an icon, to its template; `#[AsEmailComponent]` has none, its
template leads back to it.

The prefix of a prop of a component, `<Img dark:src="…">`, and the one of a tag,
`<twig:OrderSummary>`, are not XML namespaces: "Namespace 'mobile' is not bound" is not reported for them (on the tags
of the components only, with a capital letter).

The completion, the props and the documentation of the tags come from web-types (`bin/console letterpress:web-types`);
this plugin adds the navigation they cannot give for PHP.

## Install

PhpStorm 2026.2 or later. Settings → Plugins → ⚙ → Install Plugin from Disk… →
`build/distributions/letterpress-phpstorm-1.4.0.zip`, then restart the IDE.

## Build

```bash
./gradlew buildPlugin          # downloads PhpStorm 2026.2.4 (Linux, ~1 GB) and a JDK 25 the first time
./gradlew test
```

`-PlocalIde=<path of an installed PhpStorm>` builds against it instead of downloading one. Under WSL with a PhpStorm
of Windows it compiles (`buildPlugin -x test`), but the tests need a PhpStorm of the current OS.

PhpStorm 2026.2 runs on Java 25: the code is compiled by a JDK 25 (the Gradle toolchain, downloaded by foojay when
missing).
