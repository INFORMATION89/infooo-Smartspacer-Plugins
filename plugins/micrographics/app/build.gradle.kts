plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.marco.smartspacer.micrographics"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "dev.marco.smartspacer.micrographics"
        minSdk = 29
        targetSdk = 36
        versionCode = 100
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The permanent release key (shared with the other Smartspacer plugins), given by the release
    // workflow from GitHub secrets: SIGNING_KEYSTORE is the key file's path, SIGNING_PASSWORD its
    // password. Without them (local and CI test builds), release builds use the debug key.
    signingConfigs {
        System.getenv("SIGNING_KEYSTORE")?.let { keystore ->
            create("release") {
                storeFile = file(keystore)
                storePassword = System.getenv("SIGNING_PASSWORD")
                keyAlias = "smartspacer-plugins"
                keyPassword = System.getenv("SIGNING_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // buildConfig: BuildConfig.DEBUG selects synthetic sample data in debug builds only
    buildFeatures { compose = true; buildConfig = true }

    testOptions {
        // The target-spec tests build SDK model objects that touch a few android.* stubs
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation("com.kieronquinn.smartspacer:sdk-plugin:1.1.2")
    implementation("androidx.core:core-ktx:1.18.0")

    // Settings screen: Compose, Material 3 and the shared presentation come from :settings-ui
    implementation(project(":settings-ui"))

    testImplementation("junit:junit:4.13.2")

    // Emulator checks of the official renderer and of how a host inflates the target
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}

// Some tests read sources and resources from disk, so such a change must rerun them
tasks.withType<Test>().configureEach {
    inputs.dir("src").withPathSensitivity(PathSensitivity.RELATIVE)
}
