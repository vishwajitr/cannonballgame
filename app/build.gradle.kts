import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Firebase needs app/google-services.json, which is kept out of git. Without it the game runs with Firebase off.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
    // The battery test has its own application id, which Firebase does not know.
    tasks.matching { it.name == "processBenchmarkGoogleServices" }.configureEach { enabled = false }
}

// Release signing: ~/.cannonball-signing/keystore.properties (storeFile, storePassword, keyAlias, keyPassword).
// Without it the release build is left unsigned.
val keystoreProps = Properties().apply {
    val text = providers.fileContents(layout.projectDirectory.file(
        System.getProperty("user.home") + "/.cannonball-signing/keystore.properties")).asText.orNull
    if (text != null) load(text.reader())
}

// Google's public TEST ad ids. Debug builds always use them, so testing can never click real ads.
val testAds = mapOf(
    "APP_ID" to "ca-app-pub-3940256099942544~3347511713",
    "BANNER_ID" to "ca-app-pub-3940256099942544/9214589741",
    "INTERSTITIAL_ID" to "ca-app-pub-3940256099942544/1033173712",
    "REWARDED_ID" to "ca-app-pub-3940256099942544/5224354917",
    "APP_OPEN_ID" to "ca-app-pub-3940256099942544/9257395921",
)
val adUnits = listOf("BANNER_ID", "INTERSTITIAL_ID", "REWARDED_ID", "APP_OPEN_ID")
// Real ids for release builds: CANNON_ADMOB_* in ~/.gradle/gradle.properties, never committed.
// App open is optional: without a real id that format stays off in a release.
val releaseAds = testAds.mapValues { (key, test) ->
    providers.gradleProperty("CANNON_ADMOB_$key").getOrElse(if (key == "APP_OPEN_ID") "" else test)
}

android {
    namespace = "com.vishwajit.cannonballtowertumble"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.vishwajit.cannontumble" // Fixed by the Play and Firebase apps; the code package keeps its older name.
        minSdk = 29
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        manifestPlaceholders["crashReports"] = "false"
        manifestPlaceholders["admobAppId"] = testAds.getValue("APP_ID")
        adUnits.forEach { buildConfigField("String", "ADMOB_$it", "\"${testAds[it]}\"") }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { buildConfig = true }
    signingConfigs {
        if (keystoreProps.isNotEmpty()) create("release") {
            storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }
    buildTypes {
        create("benchmark") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".benchmark"
            matchingFallbacks += "debug"
        }
        release {
            manifestPlaceholders["crashReports"] = "true"
            manifestPlaceholders["admobAppId"] = releaseAds.getValue("APP_ID")
            adUnits.forEach { buildConfigField("String", "ADMOB_$it", "\"${releaseAds[it]}\"") }
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// Only two template tests are Kotlin. Firebase ships newer Kotlin metadata than the compiler in AGP accepts.
kotlin { compilerOptions { freeCompilerArgs.add("-Xskip-metadata-version-check") } }

// Shipping test ad ids would earn nothing, so say so when a release is built with them.
tasks.matching { it.name == "bundleRelease" || it.name == "assembleRelease" }.configureEach {
    val missing = releaseAds.filter { "3940256099942544" in it.value }.keys.map { "CANNON_ADMOB_$it" }
    doLast {
        if (missing.isNotEmpty()) logger.warn("WARNING: release built with Google's TEST ads; set $missing in ~/.gradle/gradle.properties")
    }
}

dependencies {
    implementation("com.github.stephengold:jbullet:1.0.3")
    implementation("javax.vecmath:vecmath:1.5.2")
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.play.review)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.config)
    implementation(libs.firebase.crashlytics)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}