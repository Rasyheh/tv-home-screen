import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 0.10.0 family calendar logic. Pure Kotlin/JVM like :prayer: no Android, no libraries, fast tests.
// The UI never works out dates or event days itself; it asks this module.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}
