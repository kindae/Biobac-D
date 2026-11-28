import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Identifiants de test officiels de Google, utilisés tant que admobAppId est vide.
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerId = "ca-app-pub-3940256099942544/9214589741"
val testInterstitialId = "ca-app-pub-3940256099942544/1033173712"

fun prop(name: String): String =
    (System.getenv(name.uppercase()) ?: findProperty(name) as String?).orEmpty().trim()

val admobAppId = prop("admobAppId")
val useRealAds = admobAppId.isNotEmpty()

// Signature : fichier keystore.properties (local) ou variables d'environnement (CI).
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun signing(name: String): String? =
    System.getenv(name) ?: keystoreProps.getProperty(name)

android {
    namespace = "com.kindae.biobacd"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kindae.biobacd"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "5.0"

        manifestPlaceholders["admobAppId"] = if (useRealAds) admobAppId else testAppId
        buildConfigField("String", "BANNER_ID", "\"${if (useRealAds) prop("admobBannerId") else testBannerId}\"")
        buildConfigField("String", "INTERSTITIAL_ID", "\"${if (useRealAds) prop("admobInterstitialId") else testInterstitialId}\"")
    }

    signingConfigs {
        if (signing("KEYSTORE_FILE") != null) {
            create("release") {
                storeFile = rootProject.file(signing("KEYSTORE_FILE")!!)
                storePassword = signing("KEYSTORE_PASSWORD")
                keyAlias = signing("KEY_ALIAS")
                keyPassword = signing("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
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
        viewBinding = true
        buildConfig = true
    }
    androidResources {
        noCompress += "webp"
        localeFilters += "fr"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Les captures d'écran (Robolectric) sont facultatives : ./gradlew test -Pscreenshots
            if (!project.hasProperty("screenshots")) it.exclude("**/ScreenshotTest*")
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.systemProperty("roborazzi.test.record", "true")
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            it.maxHeapSize = "2g"
        }
    }
    lint {
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.activity:activity-ktx:1.11.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("com.google.android.material:material:1.13.0")
    implementation("io.coil-kt:coil:2.7.0")
    implementation("com.google.android.gms:play-services-ads:24.7.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.50.0")
}
