plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "app.lekhoni.keyboard"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.lekhoni.keyboard"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "AI_URL", "\"https://YOUR-WORKER.workers.dev\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
