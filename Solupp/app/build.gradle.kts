plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)

    id("com.google.android.gms.oss-licenses-plugin")
    id("kotlin-parcelize")
}


android {
    namespace = "mob.alarm.solupp"
    compileSdk = 37  // ✅ Fixed: use simple assignment, not version block

    defaultConfig {
        applicationId = "mob.alarm.solupp"
        minSdk = 29
        targetSdk = 37  // ✅ Added targetSdk
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }



    // release signing config
    signingConfigs {
        create("release") {
            storeFile = file("../solupp-release.jks")
            storePassword = ";lkj;lkj"     // REPLACE with your actual password
            keyAlias = "solupp"
            keyPassword = ";lkj;lkj"       // REPLACE with your actual password
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
        }
        release {
            isDebuggable = false
            isMinifyEnabled = true
            isShrinkResources = true

            //use release signing config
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
    }

    // ✅ Fixed sourceSets for Kotlin DSL
    sourceSets {
        named("main") {
            assets.srcDirs("src/main/assets")
        }
    }
}


dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // google fonts
    implementation(libs.androidx.compose.ui.text.google.fonts)

    // ConstraintLayout
    implementation(libs.androidx.constraintlayout.compose)

    // Coil (images)
    implementation(libs.coil3.coil.compose)

    // Media3 ExoPlayer for video
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)

    // Datastore preferences
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore)

    // DataStore Preferences

    // RoomDB
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines.android)

    // Koin for Android
    implementation(libs.koin.android)

    // Koin for Jetpack Compose
    implementation(libs.koin.androidx.compose)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.accompanist.permissions)
    implementation(libs.kotlinx.serialization.json)
//    implementation(libs.kotlinx.serialization)



    implementation(libs.androidx.compose.foundation.layout)

    //Icons
    implementation(libs.androidx.compose.material.icons.extended)

    //Time
    implementation(libs.kotlinx.datetime)

    implementation(libs.material.color.scheme)

    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.splashscreen)

//    implementation("androidx.compose.foundation:foundation:1.10.6")

    implementation(libs.androidx.window)
    implementation(libs.androidx.window.core)

    // Pager 3 (for preloading lazyColumn items)
    implementation(libs.androidx.paging.runtime.ktx)
    implementation(libs.androidx.paging.compose)

    // JIT Lag optimization with profiles
    implementation(libs.androidx.profileinstaller)



    implementation(libs.androidx.media)

    implementation("dev.zt64.compose.pipette:compose-pipette:1.0.0")

    // reordarable list
    implementation(libs.reorderable)
    implementation(libs.font.awesome)
    implementation(libs.simple.icons)

    implementation(libs.play.services.oss.licenses)

    implementation("com.github.davidmigloz:number-keyboard:5.0.2")


    // CameraX
    implementation("androidx.camera:camera-core:1.6.2")
    implementation("androidx.camera:camera-camera2:1.6.2")
    implementation("androidx.camera:camera-lifecycle:1.6.2")
    implementation("androidx.camera:camera-view:1.6.2")

    // ML Kit text recognition (bundled - works offline)
    implementation("com.google.mlkit:text-recognition:16.0.1")


//    cyrillic text recognition is not supported
//    // Unbundled — downloaded on demand via Play Services
//    implementation("com.google.android.gms:play-services-mlkit-text-recognition-chinese:16.0.1")
//    implementation("com.google.android.gms:play-services-mlkit-text-recognition-japanese:16.0.1")
//    implementation("com.google.android.gms:play-services-mlkit-text-recognition-korean:16.0.1")
//    implementation("com.google.android.gms:play-services-mlkit-text-recognition-devanagari:16.0.1")
//


    implementation("androidx.glance:glance-appwidget:1.2.0")


}