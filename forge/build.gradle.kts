plugins {
    id("java")
    id("idea")
    id("dev.architectury.loom")
    id("com.gradleup.shadow")
}

val minecraftVersion: String by rootProject.extra
val forgeVersion: String by rootProject.extra
val voxelConfigVersion: String by rootProject.extra
val jomlVersion: String by rootProject.extra
val geckolibVersion: String by rootProject.extra

val fullVersion: String by rootProject.extra

base {
    archivesName.set("voxelmap-forge")
}

java.toolchain.languageVersion = JavaLanguageVersion.of(8)

val shade: Configuration by configurations.creating

configurations.named("compileOnly") {
    extendsFrom(shade)
}

configurations.named("localRuntime") {
    extendsFrom(shade)
}

dependencies {
    minecraft("com.mojang:minecraft:${minecraftVersion}")
    mappings(loom.officialMojangMappings())
    forge("net.minecraftforge:forge:${minecraftVersion}-${forgeVersion}")

    shade("de.voxelmap:voxelconfig-mc1.16.5:${voxelConfigVersion}")
    shade("org.joml:joml:${jomlVersion}")
    modCompileOnly("software.bernie.geckolib:geckolib-forge-1.16.5:${geckolibVersion}")
}

loom {
    accessWidenerPath.set(project(":common").file("src/main/resources/voxelmap.accesswidener"))

    forge {
        convertAccessWideners.set(true)
        extraAccessWideners.add("voxelmap.accesswidener")
        mixinConfigs("mixin.voxelmap.json", "mixin.voxelmap.forge.json")
    }

    runs {
        named("client") {
            client()
            configName = "Forge Client"
            runDir("run")
        }
        named("server") {
            server()
            configName = "Forge Server"
            runDir("run-server")
        }
    }
}

tasks {
    named<JavaCompile>("compileJava") {
        val commonMain = project(":common").sourceSets.main.get()
        val serverCommonMain = project(":server-common").sourceSets.main.get()
        source(commonMain.java.srcDirs)
        source(serverCommonMain.java.srcDirs)
    }

    processResources {
        val commonMain = project(":common").sourceSets.main.get()
        val serverCommonMain = project(":server-common").sourceSets.main.get()
        from(commonMain.resources.srcDirs) {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        }
        from(serverCommonMain.resources.srcDirs) {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        }

        inputs.property("version", fullVersion)
        filesMatching("META-INF/mods.toml") {
            expand(mapOf("version" to fullVersion))
        }
        val refmap = "${base.archivesName.get()}-forge-refmap.json"
        filesMatching(listOf("mixin.voxelmap.json", "mixin.voxelmap.forge.json")) {
            filter { line -> line.replace("\"package\":", "\"refmap\": \"$refmap\",\n  \"package\":") }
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
        from(rootDir.resolve("LICENSE.md"))
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/maven/**", "module-info.class")
    }

    remapJar {
        inputFile.set(shadowJar.flatMap { it.archiveFile })
        archiveClassifier.set("")
        destinationDirectory = rootDir.resolve("build").resolve("libs")
    }

    compileTestJava {
        enabled = false
    }

    test {
        enabled = false
    }
}
