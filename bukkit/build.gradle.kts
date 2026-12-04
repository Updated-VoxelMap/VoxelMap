plugins {
    id("java")
    id("com.gradleup.shadow")
}

val spigotApiVersion: String by rootProject.extra
val fullVersion: String by rootProject.extra

base {
    archivesName.set("voxelmap-bukkit")
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:${spigotApiVersion}") {
        isTransitive = false
    }
    compileOnly("com.google.guava:guava:21.0")
    implementation(project(":server-common"))
    implementation("com.google.code.gson:gson:2.8.0")
}

tasks {
    processResources {
        inputs.property("version", fullVersion)
        filesMatching("plugin.yml") {
            expand(mapOf("version" to fullVersion))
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
