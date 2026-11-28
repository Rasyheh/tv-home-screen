// Root build: declare plugin versions once; modules apply what they need.
// kotlin-jvm here also pins the Kotlin version that AGP's built-in Kotlin uses in :app.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
