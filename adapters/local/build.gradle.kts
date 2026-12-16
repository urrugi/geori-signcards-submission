plugins { id("com.android.library"); id("com.google.devtools.ksp") }
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
android {
 namespace = "com.geori.adapters.local"
 compileSdk = 36
 defaultConfig { minSdk = 26;
 testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }

}
dependencies { implementation("androidx.datastore:datastore-preferences:1.2.1")
implementation("androidx.room:room-runtime:2.8.5")
implementation("androidx.room:room-ktx:2.8.5")
ksp("androidx.room:room-compiler:2.8.5")
 implementation(project(":domain"))
implementation(project(":application"))
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
testImplementation("junit:junit:4.13.2")
testImplementation("org.json:json:20250517")
androidTestImplementation("androidx.test.ext:junit:1.3.0")
androidTestImplementation("androidx.test:runner:1.7.0")
 }

tasks.withType<Test>().configureEach { systemProperty("catalog.fixture", rootProject.file("prototype/assets/native-content.json").absolutePath) }

tasks.withType<Test>().configureEach { systemProperty("catalog.native.fixture", rootProject.file("adapters/local/src/main/assets/catalog.json").absolutePath) }
