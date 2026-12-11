plugins {
    java
}

group = "de.atlas"
version = "1.0.0"

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    // Paper 26.4 – bei einem Update auf 26.5 usw. einfach die Zahl anpassen
    compileOnly("io.papermc.paper:paper-api:26.4.build.+")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.jar {
    archiveFileName.set("AtlasAdvent-${project.version}-mc26.4.jar")
}
