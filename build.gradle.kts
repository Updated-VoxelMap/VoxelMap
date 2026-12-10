plugins {
    id("java")
    id("fabric-loom") version ("1.7.3") apply (false)
    id("net.minecraftforge.gradle") version ("6.0.29") apply (false)
    id("org.spongepowered.mixin") version ("0.7.38") apply (false)
    id("com.gradleup.shadow") version ("8.3.9") apply (false)
}

val minecraftVersion by extra { "1.20.1" }
val forgeVersion by extra { "47.4.28" }
val fabricVersion by extra { "0.16.14" }
val fabricApiVersion by extra { "0.92.6+1.20.1" }
val modMenuVersion by extra { "7.2.2" }
val paperApiVersion by extra { "1.20.1-R0.1-20230921.165944-178" }
val voxelConfigVersion by extra { "1.0.2" }
val geckolibVersion by extra { "4.8.6" }
val alexsMobsVersion by extra { "2.3.0+1.20.1-forge" }
val originalAlexsMobsVersion by extra { "1.22.9" }
val citadelVersion by extra { "2.6.3" }
val voxelMapVersion by extra { "1.17.1" }

val fullVersion by extra { "1.20.1-${voxelMapVersion}" }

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

    java.toolchain.languageVersion = JavaLanguageVersion.of(17)

    version = fullVersion
    group = "com.mamiyaotaru"

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(17)
    }

    tasks.withType<GenerateModuleMetadata>().configureEach {
        enabled = false
    }
}
