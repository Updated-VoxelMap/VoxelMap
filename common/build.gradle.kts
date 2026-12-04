plugins {
    id("java")
    id("idea")
    id("fabric-loom")
}

val minecraftVersion: String by rootProject.extra
val fabricVersion: String by rootProject.extra
val fabricApiVersion: String by rootProject.extra
val voxelConfigVersion: String by rootProject.extra
val jomlVersion: String by rootProject.extra
val geckolibVersion: String by rootProject.extra
val originalAlexsMobsVersion: String by rootProject.extra
val citadelVersion: String by rootProject.extra

repositories {

}

dependencies {
    minecraft("com.mojang:minecraft:${minecraftVersion}")
    mappings(loom.officialMojangMappings())

    modCompileOnly("net.fabricmc:fabric-loader:${fabricVersion}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${fabricApiVersion}")

    implementation("de.voxelmap:voxelconfig-mc1.18.2:${voxelConfigVersion}")
    implementation("org.joml:joml:${jomlVersion}")

    // Soft dependency: used only to build radar icons for GeckoLib-rendered mobs.
    // Never present at runtime unless the user has GeckoLib installed, so every
    // access goes through GeckolibCompat.
    compileOnly("software.bernie.geckolib:geckolib-forge-1.18:${geckolibVersion}")
    compileOnly("maven.modrinth:alexs-mobs:${originalAlexsMobsVersion}")
    compileOnly("maven.modrinth:citadel:${citadelVersion}")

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
