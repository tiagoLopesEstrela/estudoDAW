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

    implementation("org.springframework:spring-webmvc:6.2.10")
    implementation("org.slf4j:slf4j-api:2.0.16")
    implementation("jakarta.inject:jakarta.inject-api:2.0.1")
    implementation("jakarta.servlet:jakarta.servlet-api:6.0.0") // 👈 ADICIONA ISTO
}

tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(23)
}