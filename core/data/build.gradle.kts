plugins {
    id("geminiapp.android.library")
}

android {
    namespace = "com.example.geminiapp.data"
}

// AI の SDK は implementation にして、他のモジュールから直接使えないようにする
dependencies {
    implementation(libs.firebase.ai)
    implementation(libs.mlkit.genai.prompt)

    testImplementation(project(":core:testing"))
}
