plugins {
    id("idea")
    id("net.minecraftforge.gradle")
    id("com.gradleup.shadow")
    id("java-library")
}

val minecraftVersion: String by rootProject.extra
val forgeVersion: String by rootProject.extra
val voxelConfigVersion: String by rootProject.extra
val geckolibVersion: String by rootProject.extra
val alexsMobsVersion: String by rootProject.extra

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

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)

    maven { url = uri("https://maven.minecraftforge.net/") }
}

val shade: Configuration by configurations.creating

configurations.named("compileOnly") {
    extendsFrom(shade)
}

dependencies {
    implementation(minecraft.dependency("net.minecraftforge:forge:${minecraftVersion}-${forgeVersion}"))
    compileOnly(project.project(":common").sourceSets.main.get().output)
    compileOnly(project.project(":server-common").sourceSets.main.get().output)

    shade("de.voxelmap:voxelconfig-mc26.2:${voxelConfigVersion}")
    compileOnly("com.geckolib:geckolib-common-${minecraftVersion}:${geckolibVersion}")
    compileOnly("maven.modrinth:alexs-mobs-continued:${alexsMobsVersion}")
}

minecraft {
    accessTransformers = files("src/main/resources/META-INF/accesstransformer.cfg")

    runs {
        register("client") {
            workingDir.set(file("run"))
            args("--mixin.config=mixin.voxelmap.json", "--mixin.config=mixin.voxelmap.forge.json")

            mods {
                create("voxelmap") {
                    source(sourceSets.main.get())
                    source(project.project(":common").sourceSets.main.get())
                    source(project.project(":server-common").sourceSets.main.get())
                }
            }
        }

        register("server") {
            workingDir.set(file("run-server"))
            args("--mixin.config=mixin.voxelmap.json", "--mixin.config=mixin.voxelmap.forge.json")

            mods {
                create("voxelmap") {
                    source(sourceSets.main.get())
                    source(project.project(":common").sourceSets.main.get())
                    source(project.project(":server-common").sourceSets.main.get())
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
            exclude("META-INF/**")
        }

        inputs.property("version", fullVersion)
        filesMatching("META-INF/mods.toml") {
            expand(mapOf("version" to fullVersion))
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
        configurations.set(listOf(shade))
        relocate("de.voxelmap.voxelconfig", "com.mamiyaotaru.voxelmap.shadow.voxelconfig")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE

        manifest {
            attributes["MixinConfigs"] = "mixin.voxelmap.json,mixin.voxelmap.forge.json"
        }

        from(rootDir.resolve("LICENSE.md"))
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
