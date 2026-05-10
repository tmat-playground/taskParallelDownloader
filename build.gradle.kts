plugins {
    kotlin("jvm") version "2.3.10"
}

group = "me.tmat"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

val ktor_version: String by project

dependencies {
    testImplementation(kotlin("test"))
    implementation("io.ktor:ktor-client-core:${ktor_version}")
    implementation("io.ktor:ktor-client-cio:${ktor_version}")
}

kotlin {
    jvmToolchain(24)
}

tasks.test {
    useJUnitPlatform()
}