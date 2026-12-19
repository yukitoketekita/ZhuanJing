plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "app.zhuanjing.wallpaper"
 compileSdk { version = release(37) { minorApiLevel = 2 } }
 buildToolsVersion = "37.0.0"
 defaultConfig { applicationId = "app.zhuanjing.wallpaper"; minSdk = 26; targetSdk = 37; versionCode = 5; versionName = "0.2.3" }
 buildFeatures { compose = true }
 testOptions { unitTests.isIncludeAndroidResources = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }

 buildTypes { release { isMinifyEnabled = false } }
 packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2026.12.00"))
 implementation("androidx.activity:activity-compose:1.13.1")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.foundation:foundation")
 implementation("androidx.core:core-ktx:1.20.0")
 implementation("androidx.exifinterface:exifinterface:1.4.2")
 testImplementation("androidx.compose.ui:ui-test-junit4")
 debugImplementation("androidx.compose.ui:ui-test-manifest")
 testImplementation("junit:junit:4.13.2")
 testImplementation("org.json:json:20261213")
 testImplementation("org.robolectric:robolectric:4.18.1")
}


tasks.withType<Test>().configureEach { systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2") }
