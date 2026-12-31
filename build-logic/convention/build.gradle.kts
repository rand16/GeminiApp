plugins {
    `kotlin-dsl`
}

dependencies {
    // 実行時は、ルートの build.gradle.kts で読み込んだ AGP を使う
    compileOnly(libs.android.gradle.api)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "geminiapp.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "geminiapp.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidFeature") {
            id = "geminiapp.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("androidCompose") {
            id = "geminiapp.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
    }
}
