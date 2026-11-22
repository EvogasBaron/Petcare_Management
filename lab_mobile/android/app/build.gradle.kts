plugins {
    id("com.android.application")
}

android {
    namespace = "com.nt118.petcare"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nt118.petcare"
        minSdk = 26
        targetSdk = 35  // 35: vẫn cho phép tắt edge-to-edge bắt buộc của Android 16
        versionCode = 1
        versionName = "0.1.0-midterm"

        // Địa chỉ back-end. VM Kali (NAT) – emulator trên cùng máy gọi được.
        // Đổi thành IP Azure khi deploy thật.
        buildConfigField("String", "API_BASE_URL", "\"http://192.168.200.131:3000/api/\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    // UI
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // MVVM
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.7")
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.7")

    // Networking (REST/JSON)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Ảnh
    implementation("com.github.bumptech.glide:glide:4.16.0")

    testImplementation("junit:junit:4.13.2")
}
