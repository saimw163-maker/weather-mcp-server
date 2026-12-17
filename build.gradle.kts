plugins {
    kotlin("jvm") version "2.3.21"
    application
    kotlin("plugin.serialization") version "2.3.21"
    id("io.gitlab.arturbosch.detekt") version "1.23.7"
}

repositories {
    mavenCentral()
}

dependencies {
    // MCP SDK (includes Ktor 3.0.2)
    implementation("io.modelcontextprotocol:kotlin-sdk-server:0.13.0")
    implementation("io.ktor:ktor-client-core:3.4.3")
    implementation("io.ktor:ktor-client-cio:3.4.3")
    implementation("io.ktor:ktor-client-content-negotiation:3.4.3")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.4.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("ch.qos.logback:logback-classic:1.5.6")

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.0")
    testImplementation("io.ktor:ktor-client-mock:3.4.3")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("io.github.saimw163maker.weathermcp.MainKt")
}

tasks.test {
    useJUnitPlatform()
}

detekt {
    config.setFrom(file("detekt.yml"))
    buildUponDefaultConfig = true
}
