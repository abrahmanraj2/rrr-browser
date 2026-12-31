// Nexa Multi Browser — root build configuration
// AGP 8.5.2 + Kotlin 2.0.20 + Gradle 8.7 (see gradle/wrapper/gradle-wrapper.properties)
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
    id("com.google.devtools.ksp") version "2.0.20-1.0.25" apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}
