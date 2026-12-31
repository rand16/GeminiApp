plugins {
    id("geminiapp.android.library")
}

android {
    namespace = "com.example.geminiapp.testing"
}

// テストに必要なライブラリを、利用側のモジュールにもまとめて提供する
dependencies {
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.mockk)
}
