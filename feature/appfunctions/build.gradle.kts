plugins {
    id("geminiapp.android.feature")
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.geminiapp.feature.appfunctions"
}

dependencies {
    implementation(libs.androidx.appfunctions)
    ksp(libs.androidx.appfunctions.compiler)
}
