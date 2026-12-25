plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "app.aced"
    // The Compose libraries need API 37.1 or newer to compile.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        // Never change the ID: Android would see a different app, without your history.
        applicationId = "app.aced"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets {
        // The exams are files of the app, for example b2-first/module.json.
        getByName("main").assets.directories.add("$rootDir/bank")

        // The sample files are shared with the tests of :core.
        getByName("test").resources.directories.add("$rootDir/core/src/test/resources")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

// The structure of the database is saved in git, to test updates against older versions.
room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
