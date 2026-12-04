plugins {
    id("java")
}

dependencies {
    compileOnly("com.google.code.gson:gson:2.8.0")
    compileOnly("com.google.guava:guava:21.0")
    testImplementation("com.google.code.gson:gson:2.8.0")
    testImplementation("com.google.guava:guava:21.0")
    testImplementation(platform("org.junit:junit-bom:5.10.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}
