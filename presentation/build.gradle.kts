plugins { id("com.android.library")
id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "com.geori.presentation"
 compileSdk = 36
 defaultConfig { minSdk = 26;
 testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 buildFeatures { compose = true }
}
dependencies { implementation(project(":domain"))
implementation(project(":application"))
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
implementation(platform("androidx.compose:compose-bom:2026.02.01"))
implementation("androidx.compose.material3:material3")
implementation("androidx.compose.ui:ui-tooling-preview")
implementation("androidx.activity:activity-compose:1.13.0")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
testImplementation("junit:junit:4.13.2")
testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
testImplementation(project(":test-support"))
androidTestImplementation("androidx.test.ext:junit:1.3.0")
androidTestImplementation("androidx.test:runner:1.7.0")
 }
