plugins {
    id("java")
    id("fabric-loom") version ("1.13-SNAPSHOT") apply (false)
    id("net.minecraftforge.gradle") version ("6.0.47") apply (false)
    id("net.neoforged.moddev") version ("2.0.137") apply (false)
    id("com.gradleup.shadow") version ("8.3.9") apply (false)
}

val minecraftVersion by extra { "1.21.11" }
val forgeVersion by extra { "61.0.1" }
val neoForgeVersion by extra { "21.11.21-beta" }
val fabricVersion by extra { "0.18.2" }
val fabricApiVersion by extra { "0.140.0+1.21.11" }
val modMenuVersion by extra { "17.0.1" }
val paperApiVersion by extra { "1.21.11-R0.1-20260511.115010-91" }
val voxelConfigVersion by extra { "1.0.2" }
val geckolibVersion by extra { "5.4.6" }
val alexsMobsVersion by extra { "2.3.0+1.21.11-neoforge" }
val voxelMapVersion by extra { "1.17.1" }

val fullVersion by extra { "${minecraftVersion}-${voxelMapVersion}" }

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
