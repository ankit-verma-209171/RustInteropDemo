plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.codeitsolo.rustiteropdemo"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.codeitsolo.rustiteropdemo"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

// ---------- Rust library build (auto-runs before Android build) ----------

// Find the NDK inside the SDK directory
val sdkDir: String? = providers.gradleProperty("sdk.dir")
    .orElse(providers.environmentVariable("ANDROID_HOME"))
    .orElse(providers.provider { "${System.getProperty("user.home")}/Library/Android/sdk" })
    .get()
val ndkVersions = file("$sdkDir/ndk").listFiles()?.sortedDescending() ?: emptyList()
val ndkDir = ndkVersions.firstOrNull()?.absolutePath
    ?: error("Android NDK not found in $sdkDir/ndk/ — install it via SDK Manager")

val buildRustLibrary by tasks.registering(Exec::class) {
    description = "Builds the Rust library for Android using cargo-ndk"
    group = "rust"

    val cargoPath = "${System.getProperty("user.home")}/.cargo/bin/cargo"
    val rustSrcDir = rootProject.layout.projectDirectory.dir("rust_hello")
    val jniLibsDir = layout.projectDirectory.dir("src/main/jniLibs")

    workingDir = rustSrcDir.asFile

    commandLine(
        cargoPath, "ndk",
        "-t", "arm64-v8a",
        "-t", "x86_64",
        "-o", jniLibsDir.asFile.absolutePath,
        "build", "--release"
    )

    environment("ANDROID_NDK_HOME", ndkDir)

    // Gradle incremental build support:
    // only re-run if Rust source files change
    inputs.dir(rustSrcDir.dir("src"))
    inputs.file(rustSrcDir.file("Cargo.toml"))
    outputs.dir(jniLibsDir)
}

tasks.named("preBuild") {
    dependsOn(buildRustLibrary)
}

// -------------------------------------------------------------------------

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}