plugins {
    kotlin("jvm") version "2.1.20"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    api(project(":modules:domain"))
    testImplementation(kotlin("test"))
    implementation(project(":modules:repositoryJbdi"))
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.4.1")
    implementation("jakarta.inject:jakarta.inject-api:2.0.1")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(23)
}