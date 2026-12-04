import groovy.json.JsonSlurper

plugins {
    id("java")
    id("gg.essential.loom")
    id("dev.architectury.architectury-pack200")
    id("com.gradleup.shadow")
}

val minecraftVersion: String by rootProject.extra
val forgeVersion: String by rootProject.extra
val mcpMappings: String by rootProject.extra
val voxelConfigVersion: String by rootProject.extra
val jomlVersion: String by rootProject.extra
val fullVersion: String by rootProject.extra

base {
    archivesName.set("voxelmap-forge")
}

java.toolchain.languageVersion = JavaLanguageVersion.of(8)

val shade: Configuration by configurations.creating

configurations.named("implementation") {
    extendsFrom(shade)
}

sourceSets {
    main {
        java.srcDir("../common/src/main/java")
        java.srcDir("../server-common/src/main/java")
        resources.srcDir("../common/src/main/resources")
        resources.srcDir("../server-common/src/main/resources")
        output.setResourcesDir(java.classesDirectory)
    }
    test {
        java.srcDir("../common/src/test/java")
        resources.srcDir("../common/src/test/resources")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${minecraftVersion}")
    mappings("de.oceanlabs.mcp:mcp_stable:${mcpMappings}")
    forge("net.minecraftforge:forge:${minecraftVersion}-${forgeVersion}")

    shade("de.voxelmap:voxelconfig-mc1.8.9:${voxelConfigVersion}")
    shade("org.joml:joml:${jomlVersion}")

    testImplementation(platform("org.junit:junit-bom:5.10.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

loom {
    runConfigs {
        named("client") {
            runDir("run")
        }
        named("server") {
            runDir("run-server")
        }
    }
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
    }
}

val langDir = layout.buildDirectory.dir("generated/lang")

val convertLang by tasks.registering {
    val source = rootProject.file("common/src/main/resources/assets/voxelmap/lang")
    inputs.dir(source)
    outputs.dir(langDir)
    doLast {
        val out = langDir.get().dir("assets/voxelmap/lang").asFile
        out.deleteRecursively()
        out.mkdirs()
        source.listFiles { f -> f.name.endsWith(".json") }!!.forEach { file ->
            @Suppress("UNCHECKED_CAST")
            val entries = JsonSlurper().parse(file, "UTF-8") as Map<String, Any?>
            val name = file.name.removeSuffix(".json").split("_", limit = 2).let { if (it.size == 2) it[0] + "_" + it[1].uppercase() else it[0] }
            val text = entries.entries.joinToString("\n", postfix = "\n") { (key, value) ->
                key + "=" + value.toString().replace("\n", "\\n")
            }
            out.resolve("$name.lang").writeText(text, Charsets.UTF_8)
        }
    }
}

tasks {
    processResources {
        dependsOn(convertLang)
        from(langDir)
        exclude("assets/voxelmap/lang/*.json")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        inputs.property("version", fullVersion)
        filesMatching("mcmod.info") {
            expand(mapOf("version" to fullVersion, "minecraftVersion" to minecraftVersion))
        }
    }

    jar {
        archiveClassifier.set("slim")
        destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
    }

    shadowJar {
        archiveClassifier.set("dev-shadow")
        destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
        configurations = listOf(shade)
        relocate("de.voxelmap.voxelconfig", "com.mamiyaotaru.voxelmap.shadow.voxelconfig")
        relocate("org.joml", "com.mamiyaotaru.voxelmap.shadow.joml")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/maven/**", "module-info.class")
    }

    named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
        input.set(shadowJar.flatMap { it.archiveFile })
        dependsOn(shadowJar)
        archiveClassifier.set("")
        destinationDirectory.set(rootDir.resolve("build").resolve("libs"))
    }

    assemble {
        dependsOn("remapJar")
    }

    processTestResources {
        from(rootProject.file("common/src/main/resources")) {
            include("assets/voxelmap/lang/*.json")
        }
    }

    test {
        useJUnitPlatform()
        javaLauncher.set(project.javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
    }
}

tasks.register<JavaExec>("runVm") {
    val rc = tasks.named<JavaExec>("runClient").get()
    dependsOn(rc.dependsOn)
    classpath = rc.classpath
    @Suppress("DEPRECATION")
    mainClass.set((rc as net.fabricmc.loom.task.AbstractRunTask).getMain())
    jvmArgs = rc.jvmArgs
    args = rc.args
    workingDir = file("run")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) })
    val cfg = net.fabricmc.loom.task.AbstractRunTask::class.java.getDeclaredField("config").apply { isAccessible = true }.get(rc) as net.fabricmc.loom.configuration.ide.RunConfig
    environment(cfg.envVariables)
}

tasks.register("writeLaunch") {
    dependsOn("classes", "downloadAssets")
    doLast {
        val java = javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) }.get().executablePath.asFile.absolutePath
        for (side in listOf("client", "server")) {
            val rc = tasks.named<JavaExec>("run" + side.replaceFirstChar { it.uppercase() }).get() as net.fabricmc.loom.task.AbstractRunTask
            val cmd = listOf(java) + rc.jvmArgs!! + listOf("-cp", rc.classpath.asPath, rc.getMain()) + rc.args!!
            layout.buildDirectory.file("launch_$side.txt").get().asFile.writeText(cmd.joinToString("\n"))
        }
    }
}

tasks.register("writeClasspath") {
    doLast {
        layout.buildDirectory.file("compile_classpath.txt").get().asFile.writeText(sourceSets.main.get().compileClasspath.asPath)
        layout.buildDirectory.file("test_classpath.txt").get().asFile.writeText(sourceSets.test.get().compileClasspath.asPath)
        layout.buildDirectory.file("processor_path.txt").get().asFile.writeText(sourceSets.main.get().annotationProcessorPath.asPath)
    }
}
