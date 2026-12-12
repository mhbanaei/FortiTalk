import java.util.Properties
import org.gradle.api.GradleException

plugins {
    id("com.android.application") version "8.5.2"
    id("org.jetbrains.kotlin.android") version "2.0.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("com.google.devtools.ksp") version "2.0.21-1.0.28"
    id("io.gitlab.arturbosch.detekt") version "1.23.6"
}

configurations.all {
    exclude(group = "androidx.lifecycle", module = "lifecycle-runtime-compose")
    exclude(group = "androidx.lifecycle", module = "lifecycle-runtime-compose-android")
    resolutionStrategy.eachDependency {
        val req = requested
        if (req.group.startsWith("androidx.lifecycle") && req.name != "lifecycle-runtime-compose") {
            useVersion("2.6.1")
        }
        if (req.group == "androidx.lifecycle" && (req.name == "lifecycle-runtime-compose" || req.name == "lifecycle-runtime-compose-android")) {
            useVersion("2.8.3")
        }
        if (req.group == "androidx.annotation" && req.name == "annotation") {
            useVersion("1.8.1")
        }
        if (req.group == "androidx.compose.ui" && (req.name == "ui" || req.name == "ui-text" || req.name == "ui-util" || req.name == "ui-graphics" || req.name == "ui-unit" || req.name == "ui-geometry")) {
            useVersion("1.4.3")
        }
        if (req.group == "androidx.activity" && req.name == "activity-ktx") {
            useVersion("1.7.0")
        }
        if (req.group.startsWith("androidx.lifecycle")) {
            if (req.name == "lifecycle-runtime-compose" || req.name == "lifecycle-runtime-compose-android") useVersion("2.8.3")
            else useVersion("2.6.1")
        }
        if (req.group == "androidx.compose.animation" && (req.name == "animation" || req.name == "animation-core" || req.name == "animation-graphics")) {
            useVersion("1.3.3")
        }
        if (req.group == "androidx.compose.runtime" && req.name == "runtime") {
            useVersion("1.6.8")
        }
        if (req.group == "androidx.emoji2" && req.name == "emoji2") {
            useVersion("1.3.0")
        }
        if (req.group == "androidx.profileinstaller" && req.name == "profileinstaller") {
            useVersion("1.3.1")
        }
        if (req.group == "com.android.tools.lint" && req.name == "lint-gradle") {
            useVersion("31.7.2")
        }
    }
}



android {
    namespace = "ts.fortytwo.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ts.fortytwo.app"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "09211405-1627"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "UPDATE_URL", "\"\"")
    }

    signingConfigs {
        if (rootProject.file("keystore.properties").exists()) {
            create("release") {
                val props = Properties()
                props.load(rootProject.file("keystore.properties").inputStream())
                storeFile = rootProject.file(props.getProperty("storeFile"))
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    tasks.whenTaskAdded {
        if (name == "assembleRelease" || name == "bundleRelease") {
            if (!rootProject.file("keystore.properties").exists()) {
                doFirst {
                    throw GradleException("keystore.properties not found. Release builds require signing. Copy keystore.properties.example and fill in details.")
                }
            }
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
    sourceSets.getByName("main").java.srcDirs("../thirdparty/ts3j/src/main/java", "../thirdparty/tsproto/src/main/kotlin")
    kotlinOptions {
        jvmTarget = "17"
    }

    splits {
        abi { isEnable = false }
        density { isEnable = false }
    }

    lint {
        abortOnError = false
        warningsAsErrors = false
        checkDependencies = false
        checkReleaseBuilds = false
    }

    detekt {
        config.setFrom("$rootDir/config/detekt/detekt.yml")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.compose.ui)
    implementation("androidx.compose.foundation:foundation:1.4.3")
    implementation("androidx.navigation:navigation-compose:2.6.0")
    implementation("androidx.compose.foundation:foundation-layout:1.4.3")
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // ts3j (Apache-2.0) sources vendored in thirdparty/ts3j + its 4 deps as jars
    // tsproto (PocketTS, GPL-3.0) sources vendored in thirdparty/tsproto — see LICENSE-PocketTS-GPL3.txt there
    implementation(files("../libs/bcprov-jdk15on-1.67.jar", "../libs/dnsjava-2.1.8.jar", "../libs/ini4j-0.5.1.jar", "../libs/commons-lang-2.6.jar"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    reports {
        html.required.set(true)
        xml.required.set(true)
    }
}
