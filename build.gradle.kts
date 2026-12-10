plugins {
    id("java")
    id("fabric-loom") version ("1.7.3") apply (false)
    id("net.minecraftforge.gradle") version ("6.0.29") apply (false)
    id("net.neoforged.moddev") version ("2.0.32-beta") apply (false)
    id("com.gradleup.shadow") version ("8.3.9") apply (false)
}

val minecraftVersion by extra { "1.21.1" }
val forgeVersion by extra { "52.1.20" }
val neoForgeVersion by extra { "21.1.65" }
val fabricVersion by extra { "0.16.5" }
val fabricApiVersion by extra { "0.105.0+1.21.1" }
val modMenuVersion by extra { "11.0.3" }
val paperApiVersion by extra { "1.21.1-R0.1-20250328.161643-128" }
val voxelConfigVersion by extra { "1.0.2" }
val geckolibVersion by extra { "4.7.3" }
val alexsMobsVersion by extra { "2.3.0+1.21.1-neoforge" }
val voxelMapVersion by extra { "1.17.1" }

val fullVersion by extra { "1.21-${voxelMapVersion}" }

allprojects {
    apply(plugin = "java")
    apply(plugin = "maven-publish")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.jar {
    enabled = false
}

subprojects {
    apply(plugin = "maven-publish")

    repositories {
        mavenLocal()
        mavenCentral()
        maven {
            name = "papermc"
            url = uri("https://repo.papermc.io/repository/maven-public/")
        }
        maven {
            name = "Geckolib Maven"
            url = uri("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/")
        }
        maven {
            name = "Brokkonaut"
            url = uri("https://www.iani.de/nexus/content/groups/public/")
        }
        maven { url = uri("https://api.modrinth.com/maven") }
    }

    java.toolchain.languageVersion = JavaLanguageVersion.of(21)

    tasks.processResources {
        filesMatching("META-INF/neoforge.mods.toml") {
            expand(mapOf("version" to fullVersion))
        }
    }

    version = fullVersion
    group = "com.mamiyaotaru"

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    tasks.withType<GenerateModuleMetadata>().configureEach {
        enabled = false
    }
}
