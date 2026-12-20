# ============================================================
# BotCraft — Gradle settings (Kotlin DSL)
# pluginManagement подключает Fabric Loom из репозитория FabricMC.
# Версии — в gradle.properties.
# ============================================================

pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "botcraft"
