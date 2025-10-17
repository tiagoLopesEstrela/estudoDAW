 plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}
rootProject.name = "pokerDice"

// Inclui os módulos com paths relativos
include("modules:domain")
include("modules:repository")
include("modules:services")
include("modules:http")
include("modules:host")
include("modules:repositoryJbdi")

// Define o diretório físico de cada módulo
project(":modules:domain").projectDir = file("modules/domain")
project(":modules:repository").projectDir = file("modules/repository")
project(":modules:services").projectDir = file("modules/services")
project(":modules:http").projectDir = file("modules/http")
project(":modules:host").projectDir = file("modules/host")
project(":modules:repositoryJbdi").projectDir = file("modules/repositoryJbdi")
