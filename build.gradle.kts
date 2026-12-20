// ============================================================
// BotCraft — сборочный скрипт (Fabric Loom, Kotlin DSL)
// Все версии — из gradle.properties.
// Baritone подключается ТОЛЬКО при baritone_enabled=true (этап E2-E3),
// иначе MVP собирается без него (собственный SimpleWalkNavigator).
// ============================================================

plugins {
    // VERIFY: актуальная версия Loom под MC 1.21.x — https://fabricmc.net/develop/
    id("fabric-loom") version "1.16-SNAPSHOT"
}

val modVersion: String by project
val mavenGroup: String by project
val archivesBaseName: String by project
val minecraftVersion: String = project.property("minecraft_version").toString()
val yarnMappings: String = project.property("yarn_mappings").toString()
val loaderVersion: String = project.property("loader_version").toString()
val fabricApiVersion: String = project.property("fabric_version").toString()
val baritoneEnabled: Boolean = project.property("baritone_enabled").toString().toBoolean()
val javaVersionProp: String = project.property("java_version").toString()

version = modVersion
group = mavenGroup

base {
    archivesName.set(archivesBaseName)
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    if (baritoneEnabled) {
        // VERIFY: координаты self-build Baritone под 1.21.11 (официального релиза нет)
        maven("https://jitpack.io")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings("net.fabricmc:yarn:$yarnMappings:v2")
    modImplementation("net.fabricmc:fabric-loader:$loaderVersion")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    if (baritoneEnabled) {
        // VERIFY: раскомментировать после сборки Baritone под 1.21.11
        // modImplementation("com.github.cabaletta:baritone:<branch>")
    }
}

processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersionProp.toInt())
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
    withSourcesJar()
}
