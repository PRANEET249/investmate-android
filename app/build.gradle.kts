import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-kapt")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.readText(Charsets.UTF_8).removePrefix("\uFEFF").reader().use { load(it) }
}

val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.readText(Charsets.UTF_8).removePrefix("\uFEFF").reader().use { load(it) }
}

android {
    namespace = "com.investmate.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.investmate.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        create("release") {
            val rawPath = keystoreProperties.getProperty("storeFile")?.trim()?.replace("\"", "")
            if (!rawPath.isNullOrBlank()) {
                val resolved = rootProject.file(rawPath)
                storeFile = resolved
                storePassword = keystoreProperties.getProperty("storePassword")?.trim() ?: ""
                keyAlias = keystoreProperties.getProperty("keyAlias")?.trim() ?: ""
                keyPassword = keystoreProperties.getProperty("keyPassword")?.trim() ?: ""
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"http://10.0.2.2:8080\"")
            buildConfigField("Boolean", "IS_PRODUCTION_RELEASE", "false")
            manifestPlaceholders["admobAppId"] = localProperties.getProperty(
                "ADMOB_APP_ID_DEBUG",
                "ca-app-pub-3940256099942544~3347511713"
            )
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${localProperties.getProperty("PROD_API_BASE_URL", "https://api.investmate.in")}\""
            )
            buildConfigField("Boolean", "IS_PRODUCTION_RELEASE", "true")
            manifestPlaceholders["admobAppId"] = localProperties.getProperty(
                "ADMOB_APP_ID_RELEASE",
                "ca-app-pub-3940256099942544~3347511713"
            )
            signingConfig = signingConfigs.getByName("release")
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
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation("androidx.work:work-runtime:2.9.1")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    implementation(platform("androidx.compose:compose-bom:2024.01.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.2.0")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    kapt("androidx.room:room-compiler:$roomVersion")

    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")

    // Google Mobile Ads SDK (compileSdk 34 compatible)
    implementation("com.google.android.gms:play-services-ads:23.6.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.01.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    minHeapSize = "128m"
    maxHeapSize = "384m"
    maxParallelForks = 1
    jvmArgs("-Djava.net.preferIPv4Stack=true", "-XX:TieredStopAtLevel=1")
}
