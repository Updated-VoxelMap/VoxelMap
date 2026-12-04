plugins {
    id("java")
    id("idea")
    id("dev.architectury.loom")
}

val minecraftVersion: String by rootProject.extra
val fabricVersion: String by rootProject.extra
val fabricApiVersion: String by rootProject.extra
val voxelConfigVersion: String by rootProject.extra
val jomlVersion: String by rootProject.extra
val geckolibVersion: String by rootProject.extra

repositories {

}

val geckolibFabric: Configuration by configurations.creating {
    isTransitive = false
}

dependencies {
    geckolibFabric("software.bernie.geckolib:geckolib-fabric-1.16.5:${geckolibVersion}")
}

val geckolibApiJar = provider {
    val jar = layout.buildDirectory.file("geckolib/geckolib-fabric-1.16.5-${geckolibVersion}-api.jar").get().asFile
    if (!jar.exists()) {
        jar.parentFile.mkdirs()
        ant.withGroovyBuilder {
            "zip"("destfile" to jar) {
                "zipfileset"("src" to geckolibFabric.singleFile, "excludes" to "software/bernie/geckolib3/renderer/geo/GeoProjectilesRenderer*")
            }
        }
    }
    jar
}

dependencies {
    minecraft("com.mojang:minecraft:${minecraftVersion}")
    mappings(loom.officialMojangMappings())

    modCompileOnly("net.fabricmc:fabric-loader:${fabricVersion}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${fabricApiVersion}")

    implementation("de.voxelmap:voxelconfig-mc1.16.5:${voxelConfigVersion}")
    implementation("org.joml:joml:${jomlVersion}")

    // Soft dependency: used only to build radar icons for GeckoLib-rendered mobs.
    // Never present at runtime unless the user has GeckoLib installed, so every
    // access goes through GeckolibCompat.
    modCompileOnly(files(geckolibApiJar))

    compileOnly("net.fabricmc:sponge-mixin:0.16.4+mixin.0.8.7")
    testImplementation("com.google.code.gson:gson:2.11.0")
    testImplementation(platform("org.junit:junit-bom:5.10.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("org.lwjgl:lwjgl:3.2.2:natives-linux")
    testRuntimeOnly("org.lwjgl:lwjgl-glfw:3.2.2:natives-linux")
//    compileOnly("io.github.llamalad7:mixinextras-common:0.5.0")
//    annotationProcessor("io.github.llamalad7:mixinextras-common:0.5.0")
}

sourceSets {

}

loom {
    accessWidenerPath = file("src/main/resources/voxelmap.accesswidener")

    @Suppress("UnstableApiUsage")
    mixin { useLegacyMixinAp = false }

    mods {
        val main by creating { // to match the default mod generated for Forge
            sourceSet("main")
        }
    }
}

tasks {
    jar {
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
        from(rootDir.resolve("LICENSE.md"))
    }
}

// This trick hides common tasks in the IDEA list.
tasks.configureEach {
    group = null
}

tasks.test {
    useJUnitPlatform()
}
