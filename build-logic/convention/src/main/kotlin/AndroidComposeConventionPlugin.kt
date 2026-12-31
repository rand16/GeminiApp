import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType

/** Compose を使うモジュールの設定。Android のプラグインの後に適用する。 */
class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        extensions.getByType<CommonExtension>().buildFeatures.compose = true
        dependencies {
            add("implementation", platform(library("androidx-compose-bom")))
            add("implementation", library("androidx-compose-material3"))
            add("implementation", library("androidx-compose-ui"))
            add("implementation", library("androidx-compose-ui-tooling-preview"))
            add("debugImplementation", library("androidx-compose-ui-tooling"))
        }
    }
}
