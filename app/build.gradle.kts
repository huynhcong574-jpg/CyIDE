plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "dev.cyide.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.cyide.app"
        minSdk = 32
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    // Optional real signing key (CI secrets). Falls back to the debug key so the APK is installable.
    val ciKeystore = System.getenv("CYIDE_KEYSTORE_PATH")
    signingConfigs {
        if (!ciKeystore.isNullOrBlank() && file(ciKeystore).exists()) {
            create("cyide") {
                storeFile = file(ciKeystore)
                storePassword = System.getenv("CYIDE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("CYIDE_KEY_ALIAS")
                keyPassword = System.getenv("CYIDE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("cyide") ?: signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
        viewBinding = true
    }

    // AGP generates its own dexopt baseline profile; exclude the checked-in copy
    // from the build inputs to avoid duplicate APK entries (file is left untouched).
    sourceSets {
        getByName("main") {
            assets.getFilter().exclude("dexopt/baseline.prof", "dexopt/baseline.profm")
        }
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/INDEX.LIST",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
                "assets/dexopt/baseline.prof",
                "assets/dexopt/baseline.profm"
            )
        }
        jniLibs {
            useLegacyPackaging = true
            pickFirsts += listOf("**/libc++_shared.so", "**/libandroidx.graphics.path.so")
        }
    }

    androidResources {
        noCompress += listOf("lua", "love", "so", "dex", "keystore")
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.animation)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)
    implementation(libs.androidsvg)

    implementation(libs.sora.editor)
    implementation(libs.sora.language.textmate)
    implementation(libs.sora.editor.lsp)
    implementation(libs.lsp4j)

    implementation(libs.arsclib)
    implementation(libs.utilcodex)
    implementation(libs.nanohttpd)
    implementation(libs.anrwatchdog)
    implementation(libs.apksig)

    // Integrated file manager (ex-RSFileExplorer)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.glide)
    implementation(libs.markwon.core)
    implementation(libs.commons.net)
    implementation(libs.jsch)
    implementation(libs.commons.compress)
    implementation(libs.xz)
}
