plugins { id("com.android.application")
id("com.google.dagger.hilt.android")
id("com.google.devtools.ksp")
id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "com.geori.app"
 compileSdk = 36
 defaultConfig { minSdk = 26; applicationId = "com.geori.signcards"
targetSdk = 36
versionCode = 1
versionName = "0.1.0"
// Account mode is retired. Local backend credentials must never enter this APK.
buildConfigField("String","SUPABASE_URL", "\"\"")
buildConfigField("String","SUPABASE_PUBLISHABLE_KEY", "\"\"")
buildConfigField("String","GOOGLE_WEB_CLIENT_ID", "\"\"")
buildConfigField("boolean","APPLE_ENABLED","false")
 testInstrumentationRunnerArguments["timeout_msec"] = "120000"
 testInstrumentationRunner = "com.geori.app.GeoriTestRunner" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 buildFeatures { compose = true; buildConfig = true }
}
dependencies { implementation("androidx.work:work-runtime-ktx:2.12.0")
implementation("com.android.billingclient:billing:8.3.0")
androidTestImplementation("androidx.work:work-testing:2.12.0")
implementation(project(":domain"))
implementation(project(":application"))
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
implementation(project(":presentation"))
implementation(project(":adapters:local"))
implementation(project(":adapters:remote"))
implementation(project(":adapters:platform"))
implementation("com.google.dagger:hilt-android:2.60.1")
ksp("com.google.dagger:hilt-compiler:2.60.1")
implementation("androidx.appcompat:appcompat:1.7.1")
implementation(platform("androidx.compose:compose-bom:2026.02.01"))
implementation("androidx.compose.material3:material3")
implementation("androidx.compose.ui:ui-tooling-preview")
implementation("androidx.activity:activity-compose:1.13.0")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
testImplementation("junit:junit:4.13.2")
androidTestImplementation("androidx.test.ext:junit:1.3.0")
androidTestImplementation("androidx.test:runner:1.7.0")
androidTestImplementation(project(":test-support"))
androidTestImplementation("com.google.dagger:hilt-android-testing:2.60.1")
kspAndroidTest("com.google.dagger:hilt-compiler:2.60.1")
androidTestImplementation(platform("androidx.compose:compose-bom:2026.02.01"))
androidTestImplementation("androidx.compose.ui:ui-test-junit4")
debugImplementation("androidx.compose.ui:ui-test-manifest")
 }

// Every release build requires current, independently reviewed learning bundles.
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(rootProject.tasks.named("verifyContentPublication"),rootProject.tasks.named("verifyCoreCoverage"))
}
