plugins {
    id("idea")
    id("net.minecraftforge.gradle")
    id("org.spongepowered.mixin")
    id("com.gradleup.shadow")
    id("java-library")
}

val minecraftVersion: String by rootProject.extra
val forgeVersion: String by rootProject.extra
val voxelConfigVersion: String by rootProject.extra
val jomlVersion: String by rootProject.extra
val geckolibVersion: String by rootProject.extra
val originalAlexsMobsVersion: String by rootProject.extra
val citadelVersion: String by rootProject.extra

val fullVersion: String by rootProject.extra

base {
    archivesName.set("voxelmap-forge")
}

sourceSets {
    all {
        val buildDir = layout.buildDirectory.dir("sourcesSets/${this.name}")
        output.setResourcesDir(buildDir)
        java.destinationDirectory.set(buildDir)
    }
}

val shade: Configuration by configurations.creating

configurations.named("compileOnly") {
    extendsFrom(shade)
}

dependencies {
    minecraft("net.minecraftforge:forge:${minecraftVersion}-${forgeVersion}")
    compileOnly(project.project(":common").sourceSets.main.get().output)
    compileOnly(project.project(":server-common").sourceSets.main.get().output)

    shade("de.voxelmap:voxelconfig-mc1.19.2:${voxelConfigVersion}")
    shade("org.joml:joml:${jomlVersion}")
    compileOnly("software.bernie.geckolib:geckolib-forge-1.19:${geckolibVersion}")
    compileOnly("maven.modrinth:alexs-mobs:${originalAlexsMobsVersion}")
    compileOnly("maven.modrinth:citadel:${citadelVersion}")
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
}

mixin {
    add(sourceSets.main.get(), "mixin.voxelmap.refmap.json")
}

reobf {
    create("shadowJar")
}

minecraft {
    mappings("official", minecraftVersion)

    accessTransformer(file("src/main/resources/META-INF/accesstransformer.cfg"))

    copyIdeResources = true

    runs {
        create("client") {
            workingDirectory(file("run"))
            ideaModule = "${rootProject.name}.${project.name}.main"
            taskName = "Client"
            args("--mixin.config=mixin.voxelmap.json", "--mixin.config=mixin.voxelmap.forge.json")
            property("mixin.env.remapRefMap", "true")
            property("mixin.env.refMapRemappingFile", "${projectDir}/build/createSrgToMcp/output.srg")

            mods {
                create("voxelmap") {
                    source(sourceSets.main.get())
                }
            }
        }

        create("server") {
            workingDirectory(file("run-server"))
            ideaModule = "${rootProject.name}.${project.name}.main"
            taskName = "Server"
            args("--mixin.config=mixin.voxelmap.json", "--mixin.config=mixin.voxelmap.forge.json")
            property("mixin.env.remapRefMap", "true")
            property("mixin.env.refMapRemappingFile", "${projectDir}/build/createSrgToMcp/output.srg")

            mods {
                create("voxelmap") {
                    source(sourceSets.main.get())
                }
            }
        }
    }
}

tasks {
    named<JavaCompile>("compileJava") {
        val commonMain = project(":common").sourceSets.main.get()
        val serverCommonMain = project(":server-common").sourceSets.main.get()
        source(commonMain.java.srcDirs)
        source(serverCommonMain.java.srcDirs)
    }

    processResources {
        val commonMain = project(":common").sourceSets.main.get()
        val serverCommonMain = project(":server-common").sourceSets.main.get()
        from(commonMain.resources.srcDirs) {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        }
        from(serverCommonMain.resources.srcDirs) {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        }

        from({ shade.map { zipTree(it) } }) {
            exclude("META-INF/**", "module-info.class")
        }

        inputs.property("version", fullVersion)
        filesMatching("META-INF/mods.toml") {
            expand(mapOf("version" to fullVersion))
        }
        filesMatching(listOf("mixin.voxelmap.json", "mixin.voxelmap.forge.json")) {
            filter { line -> line.replace("\"package\":", "\"refmap\": \"mixin.voxelmap.refmap.json\",\n  \"package\":") }
        }
    }

    jar {
        archiveClassifier.set("slim")
    }

    // Forge loads every mod as a JPMS module, and two modules may not contain
    // the same package. Other mods bundle VoxelConfig too, so our copy is
    // relocated into our own package.
    shadowJar {
        archiveClassifier.set("")
        destinationDirectory = rootDir.resolve("build").resolve("libs")
        finalizedBy("reobfShadowJar")
        configurations = listOf(shade)
        relocate("de.voxelmap.voxelconfig", "com.mamiyaotaru.voxelmap.shadow.voxelconfig")
        relocate("org.joml", "com.mamiyaotaru.voxelmap.shadow.joml")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE

        manifest {
            attributes["MixinConfigs"] = "mixin.voxelmap.json,mixin.voxelmap.forge.json"
        }

        from(rootDir.resolve("LICENSE.md"))
        from(layout.buildDirectory.file("tmp/compileJava/compileJava-refmap.json")) {
            rename { "mixin.voxelmap.refmap.json" }
        }
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "module-info.class")
    }

    assemble {
        dependsOn(shadowJar)
    }

    compileTestJava {
        enabled = false
    }

    test {
        enabled = false
    }
}
