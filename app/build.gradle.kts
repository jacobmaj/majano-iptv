plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
    namespace = "com.majano.iptv"
    compileSdk = 35
    defaultConfig { applicationId = "com.majano.iptv"; minSdk = 23; targetSdk = 34; versionCode = System.getenv("VC")?.toIntOrNull() ?: (System.currentTimeMillis() / 60000L).toInt(); versionName = "3.7" }
    signingConfigs { create("majano") { storeFile = file("majano.jks"); storePassword = System.getenv("KS_PASS"); keyAlias = "majano"; keyPassword = System.getenv("KS_PASS") } }
    buildTypes { release { if (System.getenv("KS_PASS") != null) signingConfig = signingConfigs.getByName("majano"); isMinifyEnabled = false } }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.media3:media3-exoplayer:1.9.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.9.0")
    implementation("androidx.media3:media3-exoplayer-dash:1.9.0")
    implementation("androidx.media3:media3-ui:1.9.0")
    implementation("org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1") // decodifica AC3/EAC3/DTS/TrueHD... por software
    implementation("io.coil-kt:coil-compose:2.7.0")
}
