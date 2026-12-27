import groovy.json.JsonSlurper
import org.gradle.api.plugins.ExtraPropertiesExtension

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        maven("https://repo.sleeping.town/")
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "antique-atlas-glimpse"

@Suppress("UNCHECKED_CAST")
val glimpseTargets = JsonSlurper().parse(file("gradle/targets.json")) as List<Map<String, Any?>>
gradle.extensions.getByType(ExtraPropertiesExtension::class.java).set("glimpseTargets", glimpseTargets)

include(":common")

for (target in glimpseTargets) {
    val minecraft = target["minecraft"] as String
    val loader = target["loader"] as String
    val targetPath = ":targets:$minecraft-$loader"
    include(targetPath)
    project(targetPath).projectDir = file("versions/$minecraft/$loader")
}
