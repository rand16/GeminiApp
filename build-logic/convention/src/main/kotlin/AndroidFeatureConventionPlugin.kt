import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** 画面を持つ機能モジュール（`:feature:*`）に共通の設定。 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("geminiapp.android.library")
        pluginManager.apply("geminiapp.android.compose")
        dependencies {
            add("implementation", project(":core:ui"))
            add("testImplementation", project(":core:testing"))
        }
    }
}
