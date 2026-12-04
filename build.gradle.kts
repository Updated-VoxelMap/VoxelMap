plugins {
    id("java")
    id("fabric-loom") version ("1.7.3") apply (false)
    id("net.minecraftforge.gradle") version ("6.0.29") apply (false)
    id("org.spongepowered.mixin") version ("0.7.38") apply (false)
    id("com.gradleup.shadow") version ("8.3.9") apply (false)
}

val minecraftVersion by extra { "1.19.2" }
val forgeVersion by extra { "43.5.2" }
val fabricVersion by extra { "0.16.14" }
val fabricApiVersion by extra { "0.77.0+1.19.2" }
val modMenuVersion by extra { "4.2.0-beta.2" }
val paperApiVersion by extra { "1.19.2-R0.1-20221206.184705-189" }
val voxelConfigVersion by extra { "1.0.2" }
val jomlVersion by extra { "1.10.5" }
val geckolibVersion by extra { "3.1.40" }
val originalAlexsMobsVersion by extra { "1.21.1" }
val citadelVersion by extra { "1.12.6" }
val voxelMapVersion by extra { "1.17.0" }

val fullVersion by extra { "1.19.2-${voxelMapVersion}" }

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
