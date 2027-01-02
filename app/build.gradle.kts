plugins {
    id("com.android.application")
    id("com.google.android.gms.oss-licenses-plugin")
    id("androidx.room")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Records every library that reaches the published app, also the ones that other libraries bring in.
// A build with a library or a version that is not in gradle.lockfile fails. README.md says how to update it.
configurations.matching { it.name == "releaseRuntimeClasspath" }.configureEach {
    resolutionStrategy.activateDependencyLocking()
}

android {
    lint {
        // The severity of security problems.
        lintConfig = file("lint.xml")
    }
    namespace = "com.nagopy.android.foldlytics"
    // Compose needs 37.1, not only 37.
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.nagopy.android.foldlytics"
        minSdk = 29
        targetSdk = 36
        versionCode = 16
        versionName = "1.3.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "Foldlytics (Debug)")
        }
        release {
            optimization {
                enable = true
            }
        }
        // The release build, installable without the release key. Used by :acceptance only.
        create("acceptance") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    val roomVersion = "2.8.5"
    val workVersion = "2.12.0"

    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.window:window:1.5.1")
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    implementation("androidx.work:work-runtime-ktx:$workVersion")
    implementation("com.google.android.play:age-signals:0.0.6")
    implementation("com.google.android.gms:play-services-oss-licenses:17.5.3")
    ksp("androidx.room:room-compiler:$roomVersion")

    debugImplementation("androidx.compose.ui:ui-tooling")
    // Room testing 2.8.5 loads schemas with kotlinx.serialization 1.8.1 in the target process.
    debugImplementation(platform("org.jetbrains.kotlinx:kotlinx-serialization-bom:1.13.0"))

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.room:room-testing:$roomVersion")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // More security checks for Android lint, by Google. Nothing of it reaches the app.
    lintChecks("com.android.security.lint:lint:1.0.4")
}
