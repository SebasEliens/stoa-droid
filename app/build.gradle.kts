plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dev.stoa.droid"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "dev.stoa.droid"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
        // On-device journey tests (scripts/device-check.sh) run the app with FakeLlm, never the real model.
        testInstrumentationRunner = "dev.stoa.droid.FakeLlmRunner"
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    // A new lint warning fails `check`. Existing ones live in lint-baseline.xml, which only shrinks.
    lint {
        warningsAsErrors = true
        baseline = file("lint-baseline.xml")
        // These fire when upstream ships a release, so they fail `main` without any code change.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }

    // Robolectric runs the real screen on the JVM and needs the merged assets (the corpus).
    testOptions.unitTests.isIncludeAndroidResources = true

    // The committed corpus ships as-is in the APK.
    sourceSets
        .getByName("main")
        .assets.directories
        .add(rootProject.file("corpus").path)
}

// S001-6 reads the approved permission list; a change to it must rerun the tests.
tasks.withType<Test>().configureEach { inputs.file("permissions.yaml") }

dependencies {
    implementation(project(":core:rag"))
    implementation(libs.litertlm.android)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.uiautomator)
}
