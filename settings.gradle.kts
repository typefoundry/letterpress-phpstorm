plugins {
    // Downloads the JDK of the toolchain when it is not installed: PhpStorm 2026.2 is built for Java 25
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "letterpress-phpstorm"
