plugins { id("com.android.library") }
android {
 namespace = "com.geori.adapters.platform"
 compileSdk = 36
 defaultConfig { minSdk = 26;
 testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }

}
dependencies {
implementation("androidx.credentials:credentials:1.6.0")
implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
implementation("com.google.android.libraries.identity.googleid:googleid:1.2.1")
 implementation("androidx.appcompat:appcompat:1.7.1")
implementation("androidx.media3:media3-exoplayer:1.11.1")
 implementation(project(":domain"))
implementation(project(":application"))
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
testImplementation("junit:junit:4.13.2")
androidTestImplementation("androidx.test.ext:junit:1.3.0")
androidTestImplementation("androidx.test:runner:1.7.0")
 }
