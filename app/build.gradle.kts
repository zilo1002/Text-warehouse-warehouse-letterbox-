plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val cangxiaSigningStore = providers.environmentVariable("CANGXIA_KEYSTORE_PATH").orNull
val cangxiaSigningStorePassword = providers.environmentVariable("CANGXIA_KEYSTORE_PASSWORD").orNull
val cangxiaSigningAlias = providers.environmentVariable("CANGXIA_KEY_ALIAS").orNull
val cangxiaSigningKeyPassword = providers.environmentVariable("CANGXIA_KEY_PASSWORD").orNull
val cangxiaSigningConfigured = listOf(
    cangxiaSigningStore, cangxiaSigningStorePassword, cangxiaSigningAlias, cangxiaSigningKeyPassword,
).all { !it.isNullOrBlank() }

android {
    namespace = "com.zilo1002.cangxia"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.zilo1002.cangxia"
        minSdk = 26
        targetSdk = 34
        versionCode = 181
        versionName = "2.5.7.10"
        // 1.6.2 i18n: ship only the app's own languages (drops unused library translations).
        // values/ = English (fallback), values-zh = 简体中文, zh-rTW / zh-rHK = 繁體中文, ja, ko.
        resourceConfigurations += listOf("en", "zh", "zh-rTW", "zh-rHK", "ja", "ko")
    }

    buildTypes {
        release {
            // Releases from this baseline onward use the stable signing key configured in CI.
            // Never silently publish an unsigned or differently signed release APK.
            if (cangxiaSigningConfigured) {
                signingConfig = signingConfigs.create("cangxiaRelease").apply {
                    storeFile = file(cangxiaSigningStore!!)
                    storePassword = cangxiaSigningStorePassword
                    keyAlias = cangxiaSigningAlias
                    keyPassword = cangxiaSigningKeyPassword
                }
            }
            // 1.7.1: R8 drops unused code (mostly material-icons-extended): the APK goes from ~46 MB to a fraction, so
            // in-app updates download faster and the Gitee upload fits. 2.5.1: names are obfuscated now; the few
            // names that must survive (Room, name-persisted enums) are kept in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        // 1.6.2 i18n: Robolectric tests read the app's own string resources (messages now come from res/values*).
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.jvmArgs("--add-opens=java.base/java.io=ALL-UNNAMED")
            // Robolectric downloads its android-all jar at test runtime; repo1.maven.org
            // rate-limited CI with HTTP 429 (2026-12-26, 304 tests failed to initialise),
            // so fetch from Google's Maven Central mirror instead.
            it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            it.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
        }
    }
}

ksp {
    // Export Room's schema JSON per database version so upgrades can be verified.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.5")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // 1.6.2 large screens: window size classes and fold/hinge info (tablets, foldables, dual screens).
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.window:window:1.3.0")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    // 1.8.1: installs the libraries' baseline profiles at install time, so scrolling and opening screens are smooth from the first launch.
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")

    // Local-first storage: Room on device, no account, no cloud sync.
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.robolectric:robolectric:4.14.1")
    // 2.0.3: editor and share-card behaviour is exercised under Robolectric (typing, deleting, drawing).
    testImplementation(composeBom)
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
