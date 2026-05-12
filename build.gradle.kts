plugins {
    kotlin("jvm") version "2.3.10"
    application
}

group = "me.tmat"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

val ktor_version: String by project

dependencies {
    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-client-mock:${ktor_version}")
    implementation("io.ktor:ktor-client-core:${ktor_version}")
    implementation("io.ktor:ktor-client-cio:${ktor_version}")
    implementation("org.jetbrains.kotlinx:kotlinx-cli:0.3.6")
}

application {
    mainClass = "me.tmat.MainKt"
}

kotlin {
    jvmToolchain(24)
}

tasks.test {
    useJUnitPlatform()
}
