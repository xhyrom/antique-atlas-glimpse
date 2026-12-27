import net.fabricmc.loom.api.LoomGradleExtensionAPI
import org.gradle.api.plugins.ExtraPropertiesExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.tasks.Jar
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    base
    id("fabric-loom") version "1.13.6" apply false
}

val modVersion: String = property("mod_version") as String
val archivesBaseName: String = property("archives_base_name") as String
val kaleidoVersion = "0.3.3+1.3.2"

group = "dev.xhyrom.glimpse"
version = modVersion

@Suppress("UNCHECKED_CAST")
val glimpseTargets = gradle.extensions.getByType(ExtraPropertiesExtension::class.java)
    .get("glimpseTargets") as List<Map<String, Any?>>

subprojects {
    apply(plugin = "java")

    group = rootProject.group
    version = rootProject.version

    repositories {
        maven("https://repo.sleeping.town/")
        mavenCentral()
    }

    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(17)
    }

    dependencies {
        add("testImplementation", "org.junit.jupiter:junit-jupiter:5.11.4")
        add("testRuntimeOnly", "org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

val targetProjects = glimpseTargets.map { target ->
    val minecraft = target["minecraft"] as String
    val loader = target["loader"] as String
    val targetPath = ":targets:$minecraft-$loader"
    val targetProject = project(targetPath)

    targetProject.version = "$modVersion+$minecraft"
    targetProject.pluginManager.apply("fabric-loom")
    targetProject.base {
        archivesName.set(archivesBaseName)
    }

    targetProject.extensions.configure<SourceSetContainer> {
        named("main") {
            java.srcDir(rootProject.file("common/src/main/java"))
            resources.srcDir(rootProject.file("common/src/main/resources"))
            java.srcDir(rootProject.file("versions/$minecraft/shared/src/main/java"))
            resources.srcDir(rootProject.file("versions/$minecraft/shared/src/main/resources"))
        }
        named("test") {
            java.srcDir(rootProject.file("versions/$minecraft/shared/src/test/java"))
        }
    }

    targetProject.dependencies.apply {
        add("minecraft", "com.mojang:minecraft:$minecraft")
        add("mappings", "net.fabricmc:yarn:${target["yarn"]}:v2")
        add("modImplementation", "net.fabricmc:fabric-loader:${target["fabricLoader"]}")
        add("modImplementation", "net.fabricmc.fabric-api:fabric-api:${target["fabricApi"]}")
        add("modImplementation", "folk.sisby:antique-atlas:${target["antiqueAtlas"]}")
        add("modImplementation", "folk.sisby:surveyor:${target["surveyor"]}")
        add("implementation", "folk.sisby:kaleido-config:$kaleidoVersion")
    }

    val mainSourceSet = targetProject.extensions.getByType<SourceSetContainer>().getByName("main")
    targetProject.extensions.configure<LoomGradleExtensionAPI>("loom") {
        mods {
            register("antique_atlas_glimpse") {
                sourceSet(mainSourceSet)
            }
        }
    }

    targetProject.tasks.named<Jar>("jar") {
        from(rootProject.file("LICENSE"))
    }

    targetProject.tasks.named<ProcessResources>("processResources") {
        inputs.property("version", targetProject.version)
        filesMatching("fabric.mod.json") {
            expand("version" to targetProject.version)
        }
    }

    targetProject
}

val collectJars = tasks.register<Copy>("collectJars") {
    group = "build"
    description = "Collects the built mod jars for all targets into build/libs"
    targetProjects.forEach { targetProject ->
        dependsOn("${targetProject.path}:remapJar")
        from(targetProject.layout.buildDirectory.dir("libs")) {
            include("*.jar")
            exclude("*-sources.jar", "*-dev.jar")
        }
    }
    into(layout.buildDirectory.dir("libs"))
}

tasks.named("build") {
    dependsOn(subprojects.map { "${it.path}:build" })
    dependsOn(collectJars)
}

tasks.named("check") {
    dependsOn(subprojects.map { "${it.path}:check" })
}
