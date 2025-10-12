plugins {
    kotlin("jvm") version "2.1.20"
    kotlin("plugin.spring") version "2.1.20"
    id("org.springframework.boot") version "3.3.4"
    id("io.spring.dependency-management") version "1.1.5"
}

group = "pokerDice"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    // --- Módulos internos ---
    implementation(project(":modules:domain"))
    implementation(project(":modules:repositoryJbdi"))
    implementation(project(":modules:services"))
    implementation(project(":modules:http"))

    // --- Spring Boot principais ---
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-security:3.3.4")

    // --- Jackson + Kotlin reflection ---
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    // --- Base de dados ---
    implementation("org.jdbi:jdbi3-core:3.37.1")
    implementation("org.postgresql:postgresql:42.7.2")

    // --- Kotlin datetime ---
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.4.1")

    // --- Password encoder ---
    implementation("org.springframework.security:spring-security-core:6.3.0")

    // --- Dependências de teste ---
    testImplementation(kotlin("test"))
    testImplementation("org.springframework.boot:spring-boot-starter-test") {
        exclude(group = "org.junit.vintage")
    }
    testImplementation("org.springframework.boot:spring-boot-starter-webflux")
}

tasks.test {
    useJUnitPlatform()
    environment("SPRING_PROFILES_ACTIVE", "test")
}

kotlin {
    jvmToolchain(23)
}
    sourceSets {
        test{
            kotlin.srcDir("src/test/kotlin")
            resources.srcDir("src/test/resources")
        }
    }


/**
 * Docker related tasks
 */
tasks.register<Copy>("extractUberJar") {
    dependsOn(tasks.bootJar)

    // pega dinamicamente o JAR gerado pelo bootJar
    val bootJarFile = tasks.bootJar.get().archiveFile.get().asFile

    from(zipTree(bootJarFile))
    into("build/dependency")
}

/**
 * Tags das imagens Docker
 */
val dockerImageTagJvm = "poker-dice-jvm"
val dockerImageTagNginx = "poker-dice-nginx"
val dockerImageTagPostgresTest = "poker-dice-postgres-test"
val dockerImageTagUbuntu = "poker-dice-ubuntu"

/**
 * Build da imagem Docker do JVM
 */
tasks.register<Exec>("buildImageJvm") {
    dependsOn("extractUberJar")
    commandLine("docker", "build", "-t", dockerImageTagJvm, "-f", "tests/Dockerfile-jvm", ".")
}

/**
 * Build das outras imagens Docker
 */
tasks.register<Exec>("buildImageNginx") {
    commandLine("docker", "build", "-t", dockerImageTagNginx, "-f", "tests/Dockerfile-nginx", ".")
}

tasks.register<Exec>("buildImagePostgresTest") {
    commandLine(
        "docker",
        "build",
        "-t",
        dockerImageTagPostgresTest,
        "-f",
        "tests/Dockerfile-postgres-test",
        "modules/repositoryJbdi",
    )
}

tasks.register<Exec>("buildImageUbuntu") {
    commandLine("docker", "build", "-t", dockerImageTagUbuntu, "-f", "tests/Dockerfile-ubuntu", ".")
}

/**
 * Build de todas as imagens
 */
tasks.register("buildImageAll") {
    dependsOn("buildImageJvm")
    dependsOn("buildImageNginx")
    dependsOn("buildImagePostgresTest")
    dependsOn("buildImageUbuntu")
}

/**
 * Docker Compose up/down
 */
tasks.register<Exec>("allUp") {
    commandLine("docker", "compose", "up", "--force-recreate", "-d")
}

tasks.register<Exec>("allDown") {
    commandLine("docker", "compose", "down")
}
