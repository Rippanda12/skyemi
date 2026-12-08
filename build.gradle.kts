plugins {
    id("net.fabricmc.fabric-loom") version "1.19-SNAPSHOT"
}

version = "${property("mod_version")}+${property("minecraft_version")}"
base.archivesName = property("mod_id") as String

repositories {
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    implementation("net.fabricmc:fabric-loader:${property("loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")
    implementation("maven.modrinth:pf-emi:${property("emi_version")}")

    implementation("org.msgpack:msgpack-core:0.9.12")
    include("org.msgpack:msgpack-core:0.9.12")
}

loom {
    runConfigs.all { runDir = "run" }
}

java {
    toolchain { languageVersion = JavaLanguageVersion.of(25) }
}

tasks.processResources {
    val props = mapOf("version" to project.version.toString(), "minecraft" to project.property("minecraft_version").toString())
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}
