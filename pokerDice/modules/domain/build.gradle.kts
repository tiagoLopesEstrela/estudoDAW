plugins {
    kotlin("jvm")
    id("org.springframework.boot") version "3.3.4"   // plugin do Spring Boot
    id("io.spring.dependency-management") version "1.1.6" // gerencia versões do Spring
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))
    api("org.springframework.security:spring-security-core:6.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.5.0")
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(23)
}