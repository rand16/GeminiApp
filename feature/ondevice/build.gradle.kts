plugins {
    id("geminiapp.android.feature")
}

android {
    namespace = "com.example.geminiapp.feature.ondevice"
}

dependencies {
    implementation(project(":core:data"))
    implementation(libs.androidx.lifecycle.viewmodel.compose)
}
