import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.0"
}

group = "com.typefoundry.letterpress"
version = "1.4.0"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        // The IDE the plugin is built and tested against: PhpStorm, with its PHP and Twig plugins. -PlocalIde=<path>
        // takes an installed one instead of downloading it
        val localIde = providers.gradleProperty("localIde").orNull
        if (null != localIde) {
            local(localIde)
        } else {
            phpstorm("2026.2.4")
        }
        bundledPlugin("com.jetbrains.php")
        bundledPlugin("com.jetbrains.twig")
        testFramework(TestFrameworkType.Platform)
    }
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.opentest4j:opentest4j:1.3.0")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// The tests run on the Java of the IDE; an IDE installed for another OS (Windows under WSL) has a java.exe that
// cannot run here: the JDK of the toolchain then
if (null != providers.gradleProperty("localIde").orNull) {
    tasks.test {
        javaLauncher = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }
    }
}

intellijPlatform {
    buildSearchableOptions = false
    pluginConfiguration {
        ideaVersion {
            sinceBuild = "262"
        }
    }
}
