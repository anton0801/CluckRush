import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    // Wires up Firebase from app/google-services.json, so FCM can issue the push token.
    alias(libs.plugins.google.services)
}

// Same upload key as the published Flutter build (key.properties + key.jks in the project root).
val keystoreProperties = Properties().apply {
    rootProject.file("key.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "com.cold.viper.hazel.xanth"
    compileSdk = 36

    defaultConfig {
        // Must stay identical to the Play Store listing so this build installs as an update.
        applicationId = "com.cold.viper.hazel.xanth"
        minSdk = 24
        targetSdk = 36
        // The last Flutter release was versionCode 29.
        versionCode = 31
        versionName = "32.30.30"
    }

    signingConfigs {
        create("release") {
            val isCI = "true" == System.getenv("CI")

            if (isCI) {
                val keystorePath = System.getenv("CM_KEYSTORE_PATH")
                    ?: throw GradleException("CM_KEYSTORE_PATH не установлен в CI!")

                storeFile = file(keystorePath)
                storePassword = System.getenv("CM_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CM_KEY_ALIAS")
                keyPassword = System.getenv("CM_KEY_PASSWORD")
            }
        }
    }

//    signingConfigs {
//        create("release") {
//            if (keystoreProperties.isNotEmpty()) {
//                keyAlias = keystoreProperties.getProperty("keyAlias")
//                keyPassword = keystoreProperties.getProperty("keyPassword")
//                storeFile = file(keystoreProperties.getProperty("storeFile"))
//                storePassword = keystoreProperties.getProperty("storePassword")
//            }
//        }
//    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    lint {
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.ui.tooling.preview)
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)


    implementation(libs.appsflyer)
    // AppsFlyer reads the Google Play install referrer through this; it is not a transitive dependency.
    implementation(libs.installreferrer)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.play.services.ads.identifier)
}
