plugins {
    id("com.android.application") version "9.2.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21"
    id("com.google.devtools.ksp") version "2.3.9"
}

android {
    namespace = "io.github.yrmuq.utaru.mobile"
    compileSdk = 37

    defaultConfig {
        applicationId = namespace
        minSdk = 26
        targetSdk = 37
        versionCode = providers.gradleProperty("utaruVersionCode")
            .orElse(providers.environmentVariable("GITHUB_RUN_NUMBER")).getOrElse("1").toInt()
        versionName = providers.gradleProperty("utaruVersion").orNull?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: rootProject.file("VERSION").readText().trim().ifEmpty { "0.1.0" }
        ndk {
            abiFilters += providers.gradleProperty("abi").getOrElse("arm64-v8a").split(',')
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
        create("dev") {
            initWith(getByName("release"))
            applicationIdSuffix = ".dev"
            matchingFallbacks += "release"
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets["main"].assets.directories.add("../languages")

    packaging {
        val nonRuEmojiResources = buildSet {
            for (dir in listOf("emoji_sources/description", "emoji_sources/keyword")) {
                for (c in 'a'..'z') {
                    if (c != 'r') add("$dir/${c}*.json")
                }
                for (c in 'a'..'z') {
                    if (c != 'u') add("$dir/r${c}*.json")
                }
            }
        }
        resources.excludes += setOf("META-INF/INDEX.LIST", "META-INF/DEPENDENCIES") + nonRuEmojiResources
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.03.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.4.0")
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.commonmark:commonmark:0.25.0")
    implementation("org.commonmark:commonmark-ext-gfm-strikethrough:0.25.0")
    implementation("org.commonmark:commonmark-ext-gfm-tables:0.25.0")
    implementation("org.commonmark:commonmark-ext-task-list-items:0.25.0")
    implementation("androidx.emoji2:emoji2-bundled:1.7.0")
    implementation("net.fellbaum:jemoji:2.1.0") {
        exclude(group = "tools.jackson.core")
        exclude(group = "com.fasterxml.jackson.core")
        exclude(group = "org.jspecify")
    }
    implementation("net.fellbaum:jemoji-languages:2.1.0")
    implementation("com.google.firebase:firebase-messaging:25.0.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
