plugins {
    id("java")
    id("dev.architectury.loom") version ("1.7.416") apply (false)
    id("com.gradleup.shadow") version ("8.3.9") apply (false)
}

val minecraftVersion by extra { "1.16.5" }
val forgeVersion by extra { "36.2.42" }
val fabricVersion by extra { "0.16.14" }
val fabricApiVersion by extra { "0.42.0+1.16" }
val modMenuVersion by extra { "1.16.23" }
val paperApiVersion by extra { "1.16.5-R0.1-SNAPSHOT" }
val voxelConfigVersion by extra { "1.0.2" }
val jomlVersion by extra { "1.10.5" }
val geckolibVersion by extra { "3.0.106" }
val voxelMapVersion by extra { "1.17.1" }

val fullVersion by extra { "1.16.5-${voxelMapVersion}" }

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
