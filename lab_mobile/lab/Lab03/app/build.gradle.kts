plugins {
    id("com.android.application")
}

android {
    namespace = "vn.edu.uit.lab03"
    compileSdk = 36

    defaultConfig {
        applicationId = "vn.edu.uit.lab03"
        minSdk = 24
        targetSdk = 25
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
        disable += "ExpiredTargetSdkVersion"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")

}
