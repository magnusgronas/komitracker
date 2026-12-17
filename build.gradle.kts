plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlin.serialization)

}

group = "dev.gronas.komitracker"
version = "0.1.0-SNAPSHOT"

application {
    mainClass = "io.ktor.server.netty.EngineMain"
    val isDevelopment = project.findProperty("io.ktor.development")?.toString().toBoolean()
    applicationDefaultJvmArgs = listOf("-Dio.ktor.development=$isDevelopment")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(ktorLibs.htmx.html)
    implementation(ktorLibs.serialization.kotlinx.json)
    implementation(ktorLibs.server.config.yaml)
    implementation(ktorLibs.server.contentNegotiation)
    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.htmlBuilder)
    implementation(ktorLibs.server.htmx)
    implementation(ktorLibs.server.netty)
    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)
    implementation(libs.sqlite.jdbc)
    implementation(libs.kotlinx.kotlinxHtml)
    implementation(libs.logback.classic)

    testImplementation(kotlin("test"))
    testImplementation(ktorLibs.server.testHost)
}

tasks.register<JavaExec>("syncCards") {
    group = "application"
    description = "Download Tomokazu Komiya card images from TCGdex"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.gronas.komitracker.sync.TcgdexSyncKt")
}

tasks.register<JavaExec>("seedJpExclusives") {
    group = "application"
    description = "Seed Japanese-exclusive Tomokazu Komiya cards from jp-exclusives.json"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("dev.gronas.komitracker.sync.JpExclusivesSyncKt")
}
