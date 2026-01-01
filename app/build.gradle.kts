import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.flock"
    compileSdk {
        version = release(36)
        buildFeatures {
            compose = true
        }
    }

    defaultConfig {
        applicationId = "com.example.flock"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // Kotlin compilation settings (Moved OUTSIDE of compileOptions)
    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    buildFeatures {
        compose = true
    }
}
dependencies {
    // 1. Use the Version Catalog (libs) consistently
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // 2. Fix the Material Icons (Removed "-android" and "alpha" for stability)
    implementation("androidx.compose.material:material-icons-extended:1.7.0")

    // 3. Navigation and Maps
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.maps.android:maps-compose:6.1.2")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // 4. Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)

    // 5. Debug
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
//dependencies {

    //implementation("androidx.compose.ui:ui")
    //implementation("androidx.compose.material3:material3")
    //implementation("androidx.compose.ui:ui-tooling-preview")
    //debugImplementation("androidx.compose.ui:ui-tooling")
    //implementation(libs.androidx.core.ktx)
    //implementation(libs.androidx.lifecycle.runtime.ktx)
    //implementation(libs.androidx.activity.compose)
    //implementation(platform(libs.androidx.compose.bom))
    //implementation(libs.androidx.compose.ui)
    //implementation(libs.androidx.compose.ui.graphics)
    //implementation(libs.androidx.compose.ui.tooling.preview)
    //implementation(libs.androidx.compose.material3)
    //implementation("androidx.compose.material:material-icons-extended-android:1.7.0-alpha01")
    //implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    //implementation("com.google.android.gms:play-services-maps:19.2.0")
    //implementation("com.google.maps.android:maps-compose:6.12.2")
    //implementation("androidx.navigation:navigation-compose:2.9.6")
    //testImplementation(libs.junit)
    //androidTestImplementation(libs.androidx.junit)
    //androidTestImplementation(libs.androidx.espresso.core)
    //androidTestImplementation(platform(libs.androidx.compose.bom))
    //androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    //debugImplementation(libs.androidx.compose.ui.tooling)
    //debugImplementation(libs.androidx.compose.ui.test.manifest)
//}
