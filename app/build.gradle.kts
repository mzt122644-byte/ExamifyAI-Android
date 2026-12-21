plugins {
id("com.android.application")
}

android {
namespace = "com.examifyai.mobile"
compileSdk = 35

defaultConfig {
    applicationId = "com.examifyai.mobile"
    minSdk = 23
    targetSdk = 35
    versionCode = 1
    versionName = "1.0"
}

}

dependencies {
implementation("com.tom-roush:pdfbox-android:2.0.27.0")
implementation("com.squareup.okhttp3:okhttp:4.12.0")
}
