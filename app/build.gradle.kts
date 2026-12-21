plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Release signing materials come from the environment only (GitHub Actions secrets).
// No fallback to the debug key: if they are missing the release APK stays unsigned
// and the workflow's "test -f app-release.apk" fails loudly.
val releaseStoreFile: String? = System.getenv("NAZLA_KEYSTORE_PATH")
val releaseStorePassword: String? = System.getenv("NAZLA_STORE_PASSWORD")
val releaseKeyAlias: String? = System.getenv("NAZLA_KEY_ALIAS")
val releaseKeyPassword: String? = System.getenv("NAZLA_KEY_PASSWORD")

android {
    namespace = "com.youssef.nazla"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.youssef.nazla"
        minSdk = 26
        targetSdk = 36
        versionCode = 51
        versionName = "1.6.39"
        // The update check talks to the GitHub release API. The property exists so a
        // test build can point at a local endpoint when the machine has no network.
        val updateUrl = (project.findProperty("updateUrl") as String?)
            ?: "https://api.github.com/repos/f0uri/nazla/releases/latest"
        buildConfigField("String", "UPDATE_URL", "\"$updateUrl\"")
        resourceConfigurations += listOf("ar", "en")
        // yt-dlp ships a Python runtime and ffmpeg for every ABI; phones need the ARM
        // ones only, so the x86 builds stay out of the APK.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        create("release") {
            if (releaseStoreFile != null) {
                storeFile = file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // -Pnazla.skipMinify=true is for low-RAM machines that cannot run R8.
            // CI never passes it, so the shipped artifact is always minified.
            val skipMinify = providers.gradleProperty("nazla.skipMinify").isPresent
            isMinifyEnabled = !skipMinify
            isShrinkResources = !skipMinify
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.maxHeapSize = "640m" }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            // NewPipeExtractor brings jsoup, nanojson and Rhino, and their licence files
            // collide with the ones already in the APK.
            excludes += "/META-INF/DEPENDENCIES"
            excludes += "/META-INF/LICENSE*"
            excludes += "/META-INF/NOTICE*"
            excludes += "/META-INF/*.kotlin_module"
            // Bouncycastle and jspecify both carry a Java 9 manifest; one of them is enough.
            excludes += "/META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        // NewPipeExtractor's jar carries a Kotlin module marker written by a newer compiler
        // than this project uses. The code inside it is Java, so the marker is noise; without
        // this the compiler refuses to read the jar at all.
        freeCompilerArgs.add("-Xskip-metadata-version-check")
    }
}


// Robolectric downloads its android-all runtime from Maven at test time, which the CI
// runners rate limit. Resolve it through Gradle instead and run the tests offline.
val robolectricDeps = configurations.create("robolectricDeps") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    add("robolectricDeps", "org.robolectric:android-all-instrumented:15-robolectric-12650502-i7")
}

val robolectricDir = layout.buildDirectory.dir("robolectric-runtime")

val copyRobolectricRuntime = tasks.register<Copy>("copyRobolectricRuntime") {
    from(robolectricDeps)
    into(robolectricDir)
}

// The screenshot harness renders screens on the JVM. It is not part of CI's release build.
tasks.withType<Test>().configureEach {
    dependsOn(copyRobolectricRuntime)
    systemProperty("robolectric.offline", "true")
    systemProperty("robolectric.dependency.dir", robolectricDir.get().asFile.absolutePath)
    if (name.contains("Release")) {
        exclude("**/shots/**")
    } else {
        systemProperty("roborazzi.test.record", "true")
    }
}

// The YouTube engine names its own HTTP client version. Every request this app makes goes
// through its own client, so the app's pinned version is the one that stays.
configurations.configureEach {
    resolutionStrategy.force("com.squareup.okhttp3:okhttp:${libs.versions.okhttp.get()}")
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)

    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.coroutines.android)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.okhttp)
    implementation(libs.exoplayer)
    implementation(libs.media3ui)
    implementation(libs.media3okhttp)
    implementation(libs.newpipe.extractor)

    coreLibraryDesugaring(libs.desugar.jdk.libs)

    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation(platform(libs.compose.bom))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.32.2")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.32.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    debugImplementation(libs.compose.ui.tooling)
}
