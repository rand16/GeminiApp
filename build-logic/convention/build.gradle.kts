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
        register("androidCompose") {
            id = "geminiapp.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
    }
}
