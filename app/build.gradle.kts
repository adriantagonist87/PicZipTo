plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "dev.piczipto.android"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "dev.piczipto.android"
        minSdk = 29
        targetSdk = 37
        versionCode = 10
        versionName = "1.4.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    val keyFile = rootProject.file(".signing/piczipto.p12")
    val passwordFile = rootProject.file(".signing/password")
    if (keyFile.isFile && passwordFile.isFile) {
        signingConfigs.create("localRelease") {
            storeFile = keyFile
            storePassword = passwordFile.readText().trim()
            keyAlias = "piczipto"
            keyPassword = storePassword
        }
    }
    if (providers.gradleProperty("systemJpegOnly").orNull == "true") {
        packaging.jniLibs.excludes.add("**/libpiczipto_encoder.so")
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("localRelease")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.02.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
