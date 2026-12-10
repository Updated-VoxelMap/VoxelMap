plugins {
    id("java")
    id("net.fabricmc.fabric-loom") version ("1.17-SNAPSHOT") apply (false)
    id("net.minecraftforge.gradle") version ("7.0.35") apply (false)
    id("net.neoforged.moddev") version ("2.0.144") apply (false)
    id("com.gradleup.shadow") version ("9.6.1") apply (false)
}

val minecraftVersion by extra { "26.2" }
val forgeVersion by extra { "65.1.2" }
val neoForgeVersion by extra { "26.2.0.67" }
val fabricVersion by extra { "0.19.3" }
val fabricApiVersion by extra { "0.158.0+26.2" }
val modMenuVersion by extra { "20.0.1" }
val paperApiVersion by extra { "26.2.build.135-stable" }
val voxelConfigVersion by extra { "1.0.2" }
val geckolibVersion by extra { "5.5.7" }
val alexsMobsVersion by extra { "2.3.0+26.2-fabric" }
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

    java.toolchain.languageVersion = JavaLanguageVersion.of(25)

    tasks.processResources {
        filesMatching("META-INF/neoforge.mods.toml") {
            expand(mapOf("version" to fullVersion))
        }
    }

    version = fullVersion
    group = "com.mamiyaotaru"

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(25)
    }

    tasks.withType<GenerateModuleMetadata>().configureEach {
        enabled = false
    }
}
