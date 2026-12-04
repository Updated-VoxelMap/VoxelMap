plugins {
    id("java")
    id("gg.essential.loom") version ("0.10.0.+") apply (false)
    id("dev.architectury.architectury-pack200") version ("0.1.3") apply (false)
    id("com.gradleup.shadow") version ("8.3.9") apply (false)
}

val minecraftVersion by extra { "1.8.9" }
val forgeVersion by extra { "11.15.1.2318-1.8.9" }
val mcpMappings by extra { "22-1.8.9" }
val spigotApiVersion by extra { "1.8.8-R0.1-SNAPSHOT" }
val voxelConfigVersion by extra { "1.0.2" }
val jomlVersion by extra { "1.10.5" }
val voxelMapVersion by extra { "1.17.0" }

val fullVersion by extra { "1.8.9-${voxelMapVersion}" }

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
            url = uri("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
            content {
                includeGroup("org.spigotmc")
                includeGroup("org.bukkit")
            }
        }
        maven("https://nexus.gtnewhorizons.com/repository/public/") {
            content { includeGroup("com.github.GTNewHorizons") }
        }
    }

    java.toolchain.languageVersion = JavaLanguageVersion.of(17)

    version = fullVersion
    group = "com.mamiyaotaru"

    tasks.matching { it.name == "compileJava" || it.name == "compileTestJava" }.withType<JavaCompile>().configureEach {
        javaCompiler.set(javaToolchains.compilerFor { languageVersion.set(JavaLanguageVersion.of(17)) })
        options.encoding = "UTF-8"
        sourceCompatibility = "17"
        options.release.set(8)
        options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000"))
    }

    tasks.matching { it.name == "compileTestJava" }.withType<JavaCompile>().configureEach {
        options.release.set(17)
    }

    dependencies {
        "annotationProcessor"("com.github.GTNewHorizons:jabel-javac-plugin:1.0.2-GTNH")
        "compileOnly"("com.github.GTNewHorizons:jabel-javac-plugin:1.0.2-GTNH")
    }

    tasks.withType<GenerateModuleMetadata>().configureEach {
        enabled = false
    }
}
