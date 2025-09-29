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
    implementation(project(":modules:domain"))
    implementation(project(":modules:repository"))
    implementation(project(":modules:services"))
    implementation(project(":modules:http"))

}


tasks.test {
    useJUnitPlatform()
}
kotlin {
    jvmToolchain(23)
}