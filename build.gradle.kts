import net.fabricmc.loom.task.RemapJarTask
import org.gradle.api.tasks.compile.JavaCompile

plugins {
    java
    id("fabric-loom") version "1.13.6"
    id("me.modmuss50.mod-publish-plugin") version "1.1.0"
}

val modVersion: String = property("mod_version") as String
val minecraftVersion = "1.21.1"

group = "dev.xhyrom.glimpse"
version = "$modVersion+$minecraftVersion"

base {
    archivesName.set("antique_atlas_glimpse")
}

repositories {
    maven("https://repo.sleeping.town/")
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings("net.fabricmc:yarn:1.21.1+build.3:v2")
    modImplementation("net.fabricmc:fabric-loader:0.16.14")
    modImplementation("net.fabricmc.fabric-api:fabric-api:0.115.6+1.21.1")
    modImplementation("folk.sisby:antique-atlas:3.1.2+1.21")
    modImplementation("folk.sisby:surveyor:1.1.2+1.21")
    implementation("folk.sisby:kaleido-config:0.3.3+1.3.2")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

loom {
    mods {
        register("antique_atlas_glimpse") {
            sourceSet(sourceSets["main"])
        }
    }
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(17)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.jar {
    from("LICENSE")
}

publishMods {
    type = STABLE
    changelog = getLatestChangelog()
    version = "$modVersion+$minecraftVersion"

    val modrinthToken = providers.gradleProperty("modrinth.token")
        .orElse(providers.environmentVariable("MODRINTH_TOKEN"))
    val modrinthProjectId = providers.gradleProperty("modrinth.projectId")
        .orElse(providers.environmentVariable("MODRINTH_PROJECT_ID"))
    val curseforgeToken = providers.gradleProperty("curseforge.token")
        .orElse(providers.environmentVariable("CURSEFORGE_TOKEN"))
    val curseforgeProjectId = providers.gradleProperty("curseforge.projectId")
        .orElse(providers.environmentVariable("CURSEFORGE_PROJECT_ID"))
    val githubToken = providers.gradleProperty("github.token")
        .orElse(providers.environmentVariable("GITHUB_TOKEN"))
        .orElse(providers.environmentVariable("GH_TOKEN"))

    val remapJarFile = tasks.named<RemapJarTask>("remapJar").flatMap { it.archiveFile }

    modrinth("modrinth") {
        accessToken.set(modrinthToken)
        projectId.set(modrinthProjectId)
        file.set(remapJarFile)
        version.set("$modVersion+$minecraftVersion")
        displayName = "Antique Atlas: Glimpse $modVersion+$minecraftVersion"
        minecraftVersions.add(minecraftVersion)
        modLoaders.add("fabric")
        modLoaders.add("quilt")
        requires("antique-atlas-4")
        requires("surveyor")
        requires("fabric-api")
        optional("antique-atlas-caverns")
    }

    curseforge("curseforge") {
        accessToken.set(curseforgeToken)
        projectId.set(curseforgeProjectId)
        clientRequired.set(true)
        serverRequired.set(false)
        file.set(remapJarFile)
        version.set("$modVersion+$minecraftVersion")
        displayName = "Antique Atlas: Glimpse $modVersion+$minecraftVersion"
        minecraftVersions.add(minecraftVersion)
        modLoaders.add("fabric")
        requires("antique-atlas-4")
        requires("surveyor")
        requires("fabric-api")
        optional("antique-atlas-caverns")
    }

    github("github") {
        accessToken.set(githubToken)
        repository.set("xhyrom/antique-atlas-glimpse")
        commitish.set("develop")
        file.set(remapJarFile)
        version.set("$modVersion+$minecraftVersion")
        tagName.set("v$modVersion")
        displayName = "Antique Atlas: Glimpse $modVersion for Minecraft $minecraftVersion"
    }
}

fun getLatestChangelog(): String {
    val lines = rootProject.rootDir.resolve("CHANGELOG.md").readLines()
    val changelogLines = mutableListOf<String>()
    var inSegment = false

    for (line in lines) {
        if (line.startsWith("## ")) {
            if (inSegment) break
            inSegment = true
        }
        if (inSegment) {
            changelogLines += line
        }
    }

    return changelogLines.joinToString("\n").trim()
}

tasks.register("viewLatestChangelog") {
    group = "documentation"
    description = "Print the topmost single version section from the full CHANGELOG.md file."

    doLast {
        println(getLatestChangelog())
    }
}
