plugins {
    kotlin("jvm") version "2.1.20"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
    implementation(project(":modules:services"))
    implementation(project(":modules:domain"))
    implementation("org.springframework:spring-webmvc:6.1.13")
    implementation("jakarta.platform:jakarta.jakartaee-api:9.1.0")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(23)
}