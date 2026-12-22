import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Release channel. "beta" = Yummi Beta: its own app id, beta server (Supabase) and beta website,
// installed next to the production app. CI sets YUMMI_CHANNEL; local builds are production.
val yummiBeta = System.getenv("YUMMI_CHANNEL") == "beta"

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// BuildChannel.BETA for the shared code (server address, website, Firebase app).
val generateBuildChannel by tasks.registering {
    val beta = yummiBeta
    val out = layout.buildDirectory.dir("generated/channel/kotlin")
    inputs.property("beta", beta)
    outputs.dir(out)
    doLast {
        val file = out.get().file("io/github/stableboy1/cookbook/BuildChannel.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            "package io.github.stableboy1.cookbook\n\n" +
                "/** Generated from YUMMI_CHANNEL (see composeApp/build.gradle.kts). */\n" +
                "internal object BuildChannel {\n    const val BETA = $beta\n}\n",
        )
    }
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    // iOS is scaffolded for milestone 4; it is not built in CI yet.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    // The iPhone/iPad web app (PWA), served at seppes-cookbook.pages.dev/app.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("cookbook")
        browser {
            commonWebpackConfig {
                outputFileName = "cookbook.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateBuildChannel)
        }
        named("wasmJsMain") {
            languageSettings.optIn("kotlin.js.ExperimentalWasmJsInterop")
            languageSettings.optIn("kotlin.io.encoding.ExperimentalEncodingApi")
        }
        androidMain.dependencies {
            implementation(libs.sqlite.bundled)
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.firebase.messaging)
            implementation(libs.mlkit.text.recognition)
        }
        androidUnitTest.dependencies {
            implementation(libs.kotlin.test.junit)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(libs.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.material.icons.extended)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.navigation.compose)
            implementation(libs.room.runtime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.storage)
            implementation(libs.supabase.compose.auth)
        }
        iosMain.dependencies {
            implementation(libs.sqlite.bundled)
            implementation(libs.ktor.client.darwin)
        }
        wasmJsMain.dependencies {
            implementation(libs.sqlite.web)
            implementation(libs.navigationevent.compose)   // swipe back
            implementation(libs.ktor.client.js)
            implementation(libs.kotlinx.browser)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "io.github.stableboy1.cookbook.resources"
    generateResClass = always
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
    add("kspWasmJs", libs.room.compiler)
}

android {
    namespace = "io.github.stableboy1.cookbook"
    compileSdk = 36

    defaultConfig {
        applicationId = if (yummiBeta) "io.github.stableboy1.cookbook.beta" else "io.github.stableboy1.cookbook"
        manifestPlaceholders["appLabel"] = if (yummiBeta) "Yummi Beta" else "@string/app_name"
        manifestPlaceholders["authScheme"] = if (yummiBeta) "yummibeta" else "yummi"
        manifestPlaceholders["appIcon"] = if (yummiBeta) "@mipmap/ic_launcher_beta" else "@mipmap/ic_launcher"
        minSdk = 26
        targetSdk = 36
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "0.1." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }

    signingConfigs {
        // A fixed key, committed on purpose: every build is signed the same way,
        // so a new APK installs over the old one and keeps your recipes.
        // Only for sideloading; never used for a store release.
        create("sideload") {
            storeFile = rootProject.file("keystore/sideload.jks")
            storePassword = "cookbook"
            keyAlias = "cookbook"
            keyPassword = "cookbook"
        }
        // The real key: CI decrypts it with the SIGNING_PASSWORD secret (see android.yml).
        val releaseKey = rootProject.file("keystore/release.jks")
        val releasePassword = System.getenv("SIGNING_PASSWORD")
        if (releaseKey.exists() && !releasePassword.isNullOrEmpty()) {
            create("release") {
                storeFile = releaseKey
                storePassword = releasePassword
                keyAlias = "cookbook"
                keyPassword = releasePassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("sideload")
            applicationIdSuffix = ".debug"
        }
        getByName("release") {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("sideload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        jniLibs {
            // Cloudflare Pages takes files up to 25 MiB: libraries are compressed in the APK, and
            // page scanning (ML Kit) is only for ARM, so all real phones (see canReadPageText).
            useLegacyPackaging = true
            excludes += "lib/x86*/libmlkit_google_ocr_pipeline.so"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Web app only: Compose 1.12.2, which fixes the on-screen keyboard in iPad/iPhone Safari 27
// ("Adapted backing text input focus behaviour for iOS Safari 27.0", and the 1.12.0 fix for the
// hidden software keyboard in mobile browsers). Android stays on 1.10.3: Compose 1.12 needs
// compile SDK 37 and a newer Android Gradle plugin, a bigger change for later.
val webComposeVersion = "1.12.2"
configurations.matching { it.name.startsWith("wasmJs") }.configureEach {
    resolutionStrategy.eachDependency {
        val group = requested.group
        val upgraded = group in setOf(
            "org.jetbrains.compose.runtime", "org.jetbrains.compose.ui", "org.jetbrains.compose.foundation",
            "org.jetbrains.compose.animation",
        )
        if (upgraded && requested.version?.startsWith("1.10.") == true) {
            useVersion(webComposeVersion)
            because("iOS Safari 27 keyboard fixes")
        }
    }
}
// The Compose plugin (1.10.3) unpacks its own Skia runtime for the web page; it must match the
// Skia that Compose 1.12.2 is built against, or the page fails to start.
configurations.matching { it.name == "COMPOSE_SKIKO_JS_WASM_RUNTIME" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.skiko" && requested.name == "skiko-js-wasm-runtime") {
            useVersion("0.150.2")
            because("must match the skiko used by Compose $webComposeVersion")
        }
    }
}
