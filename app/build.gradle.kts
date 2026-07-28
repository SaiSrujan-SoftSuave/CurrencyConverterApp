plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Firebase / FCM: parses google-services.json and wires Firebase config into the build.
    alias(libs.plugins.google.services)
}

android {
    namespace = "dev.example.currencyconverter"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "dev.example.currencyconverter"
        minSdk = 24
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
        // View-based demos (RecyclerView + Paging) use ViewBinding instead of findViewById.
        viewBinding = true
        // AIDL / IPC demo: AGP 8+ requires explicitly opting in to AIDL compilation.
        aidl = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)



    // Source: https://mvnrepository.com/artifact/androidx.room/room-runtime
    implementation("androidx.room:room-runtime:2.8.4")

    // Source: https://mvnrepository.com/artifact/androidx.room/room-common
    implementation("androidx.room:room-common:2.8.4")

    // Source: https://mvnrepository.com/artifact/org.jetbrains.kotlinx/kotlinx-coroutines-core
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")

    // Source: https://mvnrepository.com/artifact/androidx.room/room-ktx
    implementation("androidx.room:room-ktx:2.8.4")

    // Source: https://mvnrepository.com/artifact/com.squareup.retrofit2/retrofit
    implementation("com.squareup.retrofit2:retrofit:3.0.0")

    // Source: https://mvnrepository.com/artifact/com.squareup.okhttp3/okhttp
    implementation("com.squareup.okhttp3:okhttp:5.3.2")


    // Source: https://mvnrepository.com/artifact/com.squareup.retrofit2/converter-gson
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // Source: https://mvnrepository.com/artifact/androidx.compose.material/material-icons-core
    implementation("androidx.compose.material:material-icons-core:1.7.8")


    // =========================================================================
    //  Learning-topics dependencies (Deeplinking, FCM, LiveData/Flows, Paging)
    // =========================================================================

    // Navigation Compose — powers the demo launcher AND deep links (Deeplinking topic).
    implementation(libs.androidx.navigation.compose)

    // Paging 3 — same PagingSource feeds both the Compose list and the RecyclerView.
    implementation(libs.androidx.paging.runtime)   // View-based PagingDataAdapter
    implementation(libs.androidx.paging.compose)   // collectAsLazyPagingItems()

    // View system (RecyclerView demo lives alongside Compose).
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.fragment.ktx)

    // LiveData + Flow lifecycle integration (LiveData & Flows topic).
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)   // viewModel() in Compose
    implementation(libs.androidx.lifecycle.runtime.compose)     // collectAsStateWithLifecycle()
    implementation(libs.androidx.lifecycle.livedata.ktx)        // LiveData core APIs
    implementation("androidx.compose.runtime:runtime-livedata") // observeAsState() bridge (BOM-versioned)

    // Firebase Cloud Messaging (FCM & notifications topic).
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)

    // WorkManager (WorkManager topic).
    implementation(libs.androidx.work.runtime)
}