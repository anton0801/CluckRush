plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    // On the classpath for the app module, which applies it only when google-services.json exists.
    alias(libs.plugins.google.services) apply false
}
