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
    implementation("com.zaxxer:HikariCP:6.3.0")
    runtimeOnly("org.postgresql:postgresql:42.7.7")
    runtimeOnly("com.h2database:h2:2.3.232")
    testImplementation("org.postgresql:postgresql:42.7.7")
    testImplementation("junit:junit:4.13.2")
}

kotlin { jvmToolchain(21) }

// data/ по относительному пути создаётся в папке server
tasks.named<JavaExec>("run") { workingDir = projectDir }

application { mainClass.set("com.zamerpro.server.ApplicationKt") }
