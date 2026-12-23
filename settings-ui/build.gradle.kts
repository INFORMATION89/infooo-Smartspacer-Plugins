plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.marco.smartspacer.settings"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    // Same versions as the original Transit GO / Uber Eats settings screens. Compose and
    // Material are api: the public composables expose their types (Modifier, Shape, ImageVector).
    api(platform("androidx.compose:compose-bom:2026.12.00"))
    api("androidx.compose.material3:material3:1.5.0")
    api("androidx.compose.material:material-icons-extended")
    api("androidx.activity:activity-compose:1.13.1")
    api("androidx.core:core-ktx:1.18.0")
    // Blurred, translucent header over the list (backdrop blur on Android 12+, a tint before)
    implementation("dev.chrisbanes.haze:haze:2.3.0")
    implementation("dev.chrisbanes.haze:haze-blur:2.3.0")
    // Official renderer; also provides the SmartspaceTarget model used by SmartspacerPreview
    api("com.kieronquinn.smartspacer:sdk-client:1.2")

    testImplementation("junit:junit:4.13.2")
}
