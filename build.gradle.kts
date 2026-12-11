/*
 * EraJVM build.
 *
 * Single module, JDK 17. The core VM (`erajvm.vm`) intentionally declares no
 * dependencies beyond the Kotlin standard library, which the Kotlin JVM plugin
 * puts on the compile classpath. libGDX and other UI/runtime dependencies are
 * added by later changes (console-frontend, resources).
 */

plugins {
    // Apply the org.jetbrains.kotlin.jvm Plugin to add support for Kotlin.
    alias(libs.plugins.kotlin.jvm)
}

repositories {
    // Use Maven Central for resolving dependencies.
    mavenCentral()
}

dependencies {
    // Use the Kotlin Test integration.
    testImplementation("org.jetbrains.kotlin:kotlin-test")

    // Use the JUnit 5 integration.
    testImplementation(libs.junit.jupiter.engine)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // libGDX — added by the resources change (graphics/sound/fonts).
    implementation(libs.libgdx.core)
    testImplementation(libs.libgdx.backend.headless)
    // Native shared library required by the headless GL context used in tests.
    testImplementation("com.badlogicgames.gdx:gdx-platform:1.14.1:natives-desktop")
    // Native shared library required by gdx-freetype (FreeTypeFontGenerator) in tests.
    testImplementation("com.badlogicgames.gdx:gdx-freetype-platform:1.14.1:natives-desktop")
    // Mockito stubs Gdx.gl (headless backend leaves it null) for graphics tests.
    testImplementation("org.mockito:mockito-core:5.14.0")
    implementation(libs.libgdx.freetype)
    // Desktop backend (LWJGL3) for running the app as a windowed application.
    implementation(libs.libgdx.backend.lwjgl3)
    implementation(libs.libgdx.box2d)
    implementation("com.badlogicgames.gdx:gdx-platform:1.14.1:natives-desktop")
    implementation("com.badlogicgames.gdx:gdx-box2d-platform:1.14.1:natives-desktop")
}

// Apply a specific Java toolchain to ease working on different environments.
java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

tasks.named<Test>("test") {
    // Use JUnit Platform for unit tests.
    useJUnitPlatform()
}