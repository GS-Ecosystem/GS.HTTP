import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Единая загрузка local.properties для подписи и ссылок
val localProps = Properties().apply {
    val propertiesFile = rootProject.file("local.properties")
    if (propertiesFile.exists()) {
        propertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.proxy.gshttp"
    compileSdk = 35

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("proto-gs-key-for-gshttp.jks")
            storePassword = localProps.getProperty("RELEASE_STORE_PASSWORD")
            keyAlias = localProps.getProperty("RELEASE_KEY_ALIAS")
            keyPassword = localProps.getProperty("RELEASE_KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = "com.proxy.gshttp"
        minSdk = 24
        targetSdk = 35
        versionCode = 8
        versionName = "1.0.8"

        val urlGithub = localProps.getProperty("URL_GITHUB") ?: "https://github.com"
        val urlPrivacyRu = localProps.getProperty("URL_PRIVACY_RU") ?: "https://gs-ht.ru"
        val urlPrivacyEn = localProps.getProperty("URL_PRIVACY_EN") ?: "https://gs-ht.ru"
        val urlSite = localProps.getProperty("URL_SITE") ?: "https://gs-ht.ru"

        buildConfigField("String", "URL_GITHUB", "\"$urlGithub\"")
        buildConfigField("String", "URL_PRIVACY_RU", "\"$urlPrivacyRu\"")
        buildConfigField("String", "URL_PRIVACY_EN", "\"$urlPrivacyEn\"")
        buildConfigField("String", "URL_SITE", "\"$urlSite\"")


        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")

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
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }

    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        kotlinOptions {
            jvmTarget = "11"
        }
    }

    applicationVariants.all {
        val variant = this
        variant.outputs.all {
            val output = this as com.android.build.gradle.internal.api.BaseVariantOutputImpl
            output.outputFileName = "gshttp-v${variant.versionName}.apk"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom.get()))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    implementation("androidx.compose.material:material-icons-extended")

    libs.okhttp?.let { implementation(it) }

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    androidTestImplementation(platform(libs.androidx.compose.bom.get()))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
