# Android Studio Project Setup Instructions (Version Catalog)

Based on your screenshot, your project uses `libs.versions.toml`. Here is how to add the dependencies properly.

### 1. Update `gradle/libs.versions.toml`

Open the `libs.versions.toml` file from your Gradle Scripts.
Add these versions to the `[versions]` block:
```toml
retrofit = "2.9.0"
okhttp = "4.11.0"
cookiejar = "v1.0.1"
navigationCompose = "2.7.6"
```

Add these libraries to the `[libraries]` block:
```toml
retrofit-core = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
okhttp-core = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
okhttp-logging = { group = "com.squareup.okhttp3", name = "logging-interceptor", version.ref = "okhttp" }
cookiejar = { group = "com.github.franmontiel", name = "PersistentCookieJar", version.ref = "cookiejar" }
navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }
```

### 2. Update `build.gradle.kts (Module :app)`

Open `build.gradle.kts (Module :app)` and add these to your `dependencies { ... }` block:
```kotlin
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp.core)
    implementation(libs.okhttp.logging)
    implementation(libs.cookiejar)
    implementation(libs.navigation.compose)
    implementation(libs.material.icons.extended)
```
Then click **Sync Now**.

### 3. Update `settings.gradle.kts` (For the CookieJar)

Open `settings.gradle.kts` and add JitPack to your repositories:
```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven(url = "https://jitpack.io") // <-- ADD THIS LINE
    }
}
```
Click **Sync Now** again.

### 4. Update `AndroidManifest.xml`

Open `app/src/main/AndroidManifest.xml`.
Add the Internet permission above the `<application>` tag, and add `android:usesCleartextTraffic="true"` inside the `<application>` tag (since we'll connect to the local HTTP server, not HTTPS):

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <!-- ADD THIS PERMISSION -->
    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:usesCleartextTraffic="true" 
        ...
```

### 5. Copy the Generated Kotlin Files

Copy all the Kotlin files (`Models.kt`, `Network.kt`, `RouteRushApp.kt`, `AuthScreens.kt`, `SearchAndListScreens.kt`, `SeatAndPaymentScreens.kt`) into:
`app/src/main/java/com/example/routerush/`

Also copy the `MainActivity.kt` provided, which will replace your existing one to set `RouteRushApp()` as the entry point!
