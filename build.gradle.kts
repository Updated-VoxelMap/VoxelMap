import groovy.json.JsonSlurper

plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

base {
    archivesName = "voxelmap-forge"
}

sourceSets {
    main {
        java.setSrcDirs(listOf("common/src/main/java", "server-common/src/main/java", "forge/src/main/java"))
        resources.setSrcDirs(listOf("common/src/main/resources", "forge/src/main/resources"))
    }
    test {
        java.setSrcDirs(listOf("common/src/test/java", "server-common/src/test/java"))
        resources.setSrcDirs(listOf("common/src/test/resources"))
    }
}

val langDir = layout.buildDirectory.dir("generated/lang")

val convertLang by tasks.registering {
    val source = file("common/src/main/resources/assets/voxelmap/lang")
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

tasks.processResources {
    dependsOn(convertLang)
    from(langDir)
    exclude("assets/voxelmap/lang/*.json")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.processTestResources {
    from(file("common/src/main/resources")) {
        include("assets/voxelmap/lang/*.json")
    }
}

tasks.named<JavaCompile>("compileTestJava") {
    javaCompiler.set(javaToolchains.compilerFor { languageVersion.set(JavaLanguageVersion.of(17)) })
    sourceCompatibility = "17"
    targetCompatibility = "17"
    options.release.set(17)
    options.annotationProcessorPath = files()
    doFirst {
        options.compilerArgs.removeIf { it.contains("jabel", ignoreCase = true) }
    }
}

tasks.test {
    useJUnitPlatform()
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}

tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    relocate("de.voxelmap.voxelconfig", "com.mamiyaotaru.voxelmap.shadow.voxelconfig")
    relocate("org.joml", "com.mamiyaotaru.voxelmap.shadow.joml")
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/maven/**", "module-info.class")
}

tasks.register("writeClasspath") {
    doLast {
        layout.buildDirectory.file("compile_classpath.txt").get().asFile.writeText(sourceSets.main.get().compileClasspath.asPath)
        layout.buildDirectory.file("test_classpath.txt").get().asFile.writeText(sourceSets.test.get().compileClasspath.asPath)
        layout.buildDirectory.file("processor_path.txt").get().asFile.writeText(sourceSets.main.get().annotationProcessorPath.asPath)
    }
}

tasks.register("writeLaunch") {
    dependsOn("classes", tasks.named("runClient").get().dependsOn, tasks.named("runServer").get().dependsOn)
    doLast {
        val java = javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(8)) }.get().executablePath.asFile.absolutePath
        for (side in listOf("client", "server")) {
            val rc = tasks.named<JavaExec>("run" + side.replaceFirstChar { it.uppercase() }).get()
            val cmd = listOf(java) + rc.allJvmArgs + listOf("-cp", rc.classpath.asPath, rc.mainClass.get()) + rc.args!!
            layout.buildDirectory.file("launch_$side.txt").get().asFile.writeText(cmd.joinToString("\n"))
        }
    }
}
