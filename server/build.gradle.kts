plugins {
    kotlin("jvm") version "2.2.0"
    application
}

val ktorVersion = "3.2.3"

dependencies {
    implementation("io.ktor:ktor-server-core:$ktorVersion")
    implementation("io.ktor:ktor-server-netty:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-serialization-gson:$ktorVersion")
    implementation("ch.qos.logback:logback-classic:1.5.18")
    testImplementation("junit:junit:4.13.2")
}

kotlin { jvmToolchain(21) }

application { mainClass.set("com.zamerpro.server.ApplicationKt") }
