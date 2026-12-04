plugins {
    id("java")
    id("com.gradleup.shadow")
}

version = "1.7.10-1.17.0"

base {
    archivesName.set("voxelmap-bukkit")
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://nexus.gtnewhorizons.com/repository/public/") {
        content { includeGroup("com.github.GTNewHorizons") }
    }
}

sourceSets {
    main {
        java.srcDir("../server-common/src/main/java")
    }
}

java.toolchain.languageVersion = JavaLanguageVersion.of(17)

dependencies {
    compileOnly("org.bukkit:bukkit:1.7.10-R0.1-SNAPSHOT") {
        isTransitive = false
    }
    compileOnly("com.google.guava:guava:17.0")
    implementation("com.google.code.gson:gson:2.8.0")
    annotationProcessor("com.github.GTNewHorizons:jabel-javac-plugin:1.0.2-GTNH")
    compileOnly("com.github.GTNewHorizons:jabel-javac-plugin:1.0.2-GTNH")
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        sourceCompatibility = "17"
        options.release.set(8)
    }

    processResources {
        inputs.property("version", project.version)
        filesMatching("plugin.yml") {
            expand(mapOf("version" to project.version))
        }
    }

    jar {
        archiveClassifier.set("plain")
    }

    shadowJar {
        archiveClassifier.set("")
        relocate("com.google.gson", "com.mamiyaotaru.voxelmap.bukkit.shadow.gson")
        exclude("META-INF/maven/**", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "module-info.class")
        destinationDirectory.set(rootDir.resolve("build").resolve("libs"))
    }

    build {
        dependsOn(shadowJar)
    }
}
