plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.bahce.takip"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bahce.takip"
        minSdk = 26
        targetSdk = 35
        // Sürüm bilgisi: her yayında versionCode artar, versionName sürüm numarasıdır.
        versionCode = 20
        versionName = "0.19.0"
    }

    // Sabit debug imzası: her CI derlemesi aynı anahtarla imzalanır,
    // böylece yeni APK, eskisinin üzerine veri kaybı olmadan kurulabilir.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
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

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        // Robolectric testleri (yedek okuma, veritabanı migration) Android kaynaklarına erişir.
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            // Ekran görüntüsü testleri (Roborazzi) her çalışmada PNG yazar: app/build/outputs/roborazzi/
            it.systemProperty("roborazzi.test.record", "true")
            // Gölge ve yükseklik efektleri de çizilsin
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
        }
    }

    lint {
        // İlk aşama: lint raporu üretilir (CI artifact'ı), ama derlemeyi durdurmaz.
        // Rapordaki hatalar temizlenince abortOnError = true yapılacak.
        abortOnError = false
        htmlReport = true
        textReport = true
        textOutput = file("stdout")
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation("io.coil-kt:coil-compose:2.7.0")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.exifinterface:exifinterface:1.3.7")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.core:core-splashscreen:1.0.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    // Ekran görüntüsü testleri: Compose ekranları emülatörsüz, Robolectric ile PNG olarak çizilir
    testImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.43.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.43.0")
}
