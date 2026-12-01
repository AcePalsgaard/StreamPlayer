plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dk.Android.Cpmonster.StreamPlayer"
    compileSdk = 37
    defaultConfig {
        applicationId = "dk.Android.Cpmonster.StreamPlayer"
        minSdk = 24
        targetSdk = 36
        versionCode = 60
        versionName = "2026.12"
    }

    buildFeatures {
        viewBinding = true
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
            ndk {
                debugSymbolLevel = "FULL"
            }
            optimization {
                enable = true // Enables code and resource optimizations.
            }
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    buildToolsVersion = "36.0.0"
}

dependencies {
    implementation("androidx.core:core-ktx:1.19.0")
    implementation("androidx.activity:activity-compose:1.13.0")

    // Core legacy dependencies
    implementation("androidx.preference:preference-ktx:1.2.1")
    implementation("androidx.media:media:1.8.0")

    // Core player (Media3 / ExoPlayer)
    implementation("androidx.media3:media3-exoplayer:1.11.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.0")
    implementation("androidx.media3:media3-exoplayer-dash:1.11.0")
    implementation("androidx.media3:media3-exoplayer-rtsp:1.11.0")
    implementation("androidx.media3:media3-datasource:1.11.0")
    implementation("androidx.media3:media3-datasource-okhttp:1.11.0")
    implementation("androidx.media3:media3-session:1.11.0")
    implementation("androidx.media3:media3-cast:1.11.0")
    implementation("androidx.mediarouter:mediarouter:1.8.1") // MediaRouteButton (already transitive via cast)

    // Jetpack Compose UI
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.datastore:datastore-preferences:1.2.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")


    // Networking and Parsing
    implementation("org.jsoup:jsoup:1.23.1")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")

    // Image Loading
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.14.11")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
}