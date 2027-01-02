import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.chaniug.bingdaily"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.chaniug.bingdaily"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "1.2.2"
    }

    // 正式签名统一配置：存在 BINGDAILY_KEYSTORE_PATH 环境变量时，debug 与 release
    // 均使用同一正式证书——本地日常用 debug 包快速装机（不打包 release），可直接覆盖
    // 安装到手机上的正式签名版本，无需卸载；无环境变量时回退默认 debug 签名。
    signingConfigs {
        val ksPath = System.getenv("BINGDAILY_KEYSTORE_PATH")
        if (!ksPath.isNullOrBlank()) {
            create("releaseCustom") {
                storeFile = file(ksPath)
                storePassword = System.getenv("BINGDAILY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("BINGDAILY_KEY_ALIAS")
                keyPassword = System.getenv("BINGDAILY_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (signingConfigs.names.contains("releaseCustom")) {
                signingConfig = signingConfigs.getByName("releaseCustom")
            }
        }
        release {
            // R8 全量混淆与资源收缩：GitHub Release 出包要求最小体积（本地日常装机走 debug）。
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (signingConfigs.names.contains("releaseCustom")) {
                signingConfigs.getByName("releaseCustom")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // 只保留 App 实际使用的语言资源，剔除 AndroidX/Compose 自带的几十种翻译
    androidResources {
        localeFilters += listOf("zh", "zh-rCN", "en")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
        disable += setOf("GradleDependency", "NewerVersionAvailable", "UnusedResources")
    }
}

// Compose BOM 2026.06.01 与 material3 1.5.0-alpha16 硬绑定；
// 固定 foundation 版本，防止传递依赖顶到跨 minor 版本引发运行期 AbstractMethodError。
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "androidx.compose.foundation") {
            useVersion("1.11.4")
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.20.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.work:work-runtime-ktx:2.11.0")
    implementation("androidx.datastore:datastore-preferences:1.3.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3:1.5.0-alpha16")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.palette:palette-ktx:1.0.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.1")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.1")
}

// AGP 9 内置 Kotlin：编译器选项改在顶层 kotlin {} 块配置（kotlinOptions 已废弃）。
kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}
