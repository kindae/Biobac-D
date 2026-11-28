import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Identifiants AdMob : réels (gradle.properties) en release, de test en debug.
val testAds = mapOf(
    "app" to "ca-app-pub-3940256099942544~3347511713",
    "banner" to "ca-app-pub-3940256099942544/9214589741",
    "interstitial" to "ca-app-pub-3940256099942544/1033173712",
    "appOpen" to "ca-app-pub-3940256099942544/9257395921",
)

fun prop(name: String): String =
    (System.getenv(name.uppercase()) ?: findProperty(name) as String?).orEmpty().trim()

val realAds = mapOf(
    "app" to prop("admobAppId"),
    "banner" to prop("admobBannerId"),
    "interstitial" to prop("admobInterstitialId"),
    "appOpen" to prop("admobAppOpenId"),
).mapValues { (key, value) -> value.ifEmpty { testAds.getValue(key) } }

fun com.android.build.api.dsl.VariantDimension.ads(ids: Map<String, String>) {
    manifestPlaceholders["admobAppId"] = ids.getValue("app")
    buildConfigField("String", "BANNER_ID", "\"${ids.getValue("banner")}\"")
    buildConfigField("String", "INTERSTITIAL_ID", "\"${ids.getValue("interstitial")}\"")
    buildConfigField("String", "APP_OPEN_ID", "\"${ids.getValue("appOpen")}\"")
}

// Signature : fichier keystore.properties (local) ou variables d'environnement (CI).
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
fun signing(name: String): String? =
    System.getenv(name) ?: keystoreProps.getProperty(name)

android {
    namespace = "com.mcorp.biobac"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mcorp.biobac"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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
        debug {
            ads(testAds)
        }
        release {
            ads(realAds)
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
            if (!project.hasProperty("screenshots")) it.exclude("**/*ScreenshotTest*")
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
