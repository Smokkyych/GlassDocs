plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.smokkych.glassdocs.engine.pdf"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        minSdk = 29
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:files"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.pdfium.android)
    implementation(libs.pdfbox.android)
    testImplementation(libs.junit)
}
