plugins {
    id("java")
    id("idea")
    id("dev.architectury.loom")
    id("com.gradleup.shadow")
}

val minecraftVersion: String by rootProject.extra
val fabricVersion: String by rootProject.extra
val fabricApiVersion: String by rootProject.extra
val modMenuVersion: String by rootProject.extra
val voxelConfigVersion: String by rootProject.extra
val jomlVersion: String by rootProject.extra

val fullVersion: String by rootProject.extra

base {
    archivesName.set("voxelmap-fabric")
}

val shade: Configuration by configurations.creating

configurations.named("localRuntime") {
    extendsFrom(shade)
}

dependencies {
    minecraft("com.mojang:minecraft:${minecraftVersion}")
    mappings(loom.officialMojangMappings())

    modImplementation("net.fabricmc:fabric-loader:${fabricVersion}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${fabricApiVersion}")
    modCompileOnly("maven.modrinth:modmenu:${modMenuVersion}")

    shade("de.voxelmap:voxelconfig-mc1.16.5:${voxelConfigVersion}")
    shade("org.joml:joml:${jomlVersion}")

    implementation(project.project(":server-common").sourceSets.getByName("main").output)
    implementation(project.project(":common").sourceSets.getByName("main").output)
}

tasks.named("compileTestJava").configure {
    enabled = false
}

tasks.named("test").configure {
    enabled = false
}

tasks.named("validateAccessWidener") {
    mustRunAfter(project(":common").tasks.named("genSourcesWithVineflower"))
}

loom {
    if (project(":common").file("src/main/resources/voxelmap.accesswidener").exists())
        accessWidenerPath.set(project(":common").file("src/main/resources/voxelmap.accesswidener"))

    @Suppress("UnstableApiUsage")
    mixin { useLegacyMixinAp = false }

    runs {
        named("client") {
            client()
            configName = "Fabric Client"
            ideConfigGenerated(true)
            runDir("run")
        }
        named("server") {
            server()
            configName = "Fabric Server"
            runDir("run-server")
        }
    }
}

tasks {
    processResources {
        from(project.project(":common").sourceSets.main.get().resources)
        inputs.property("version", fullVersion)

        filesMatching("fabric.mod.json") {
            expand(mapOf("version" to fullVersion))
        }
    }

    jar {
        archiveClassifier.set("slim")
    }

    shadowJar {
        archiveClassifier.set("dev-shadow")
        configurations = listOf(shade)
        relocate("de.voxelmap.voxelconfig", "com.mamiyaotaru.voxelmap.shadow.voxelconfig")
        relocate("org.joml", "com.mamiyaotaru.voxelmap.shadow.joml")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE

        from(project.project(":common").sourceSets.main.get().output.classesDirs)
        from(project.project(":server-common").sourceSets.main.get().output)
        from(rootDir.resolve("LICENSE.md"))
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "module-info.class")
    }

    remapJar {
        inputFile.set(shadowJar.flatMap { it.archiveFile })
        archiveClassifier.set("")
        destinationDirectory = rootDir.resolve("build").resolve("libs")
    }
}

publishing {
    publications {
        register("mavenJava", MavenPublication::class) {
            artifactId = base.archivesName.get()
            artifact(tasks.remapJar)
        }
    }

    repositories {
        maven("file://${System.getenv("local_maven")}")
    }
}
