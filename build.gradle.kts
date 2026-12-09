
plugins {
    id("org.gradle.java-library")
    jacoco
}

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("com.guardsquare", "proguard-gradle", "7.2.2")
    }
}

repositories {
    mavenLocal()
    mavenCentral()

    maven { url = uri("https://jitpack.io") }
}

allprojects {
    java {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

group = "com.deeme"
version = "2.2.0"
description = "DmPlugin"

dependencies {
    api("eu.darkbot.DarkBotAPI", "darkbot-impl", "0.9.12")
    api("eu.darkbot", "DarkBot", "66ae03e7ca")
    implementation(files("private.jar"))

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.3")
    testImplementation("org.mockito:mockito-core:4.10.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.11.3")
}

jacoco {
    toolVersion = "0.8.11"
}

tasks.test {
    useJUnitPlatform()
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required.set(true)
        csv.required.set(true)
        html.required.set(true)
    }
}

tasks.register<proguard.gradle.ProGuardTask>("proguard") {
    dependsOn("uberJar")
    configuration("proguard.conf")
    dontnote()
    dontwarn()

    injars("./build/libs/DmPlugin-2.2.0.jar")
    outjars("DmPlugin.jar")
}

tasks.register<Jar>("uberJar") {
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    archiveFileName.set("DmPlugin.jar")
    from(sourceSets.main.get().output)

    dependsOn(configurations.runtimeClasspath)
    from({
        configurations.runtimeClasspath.get().filter { it.name.equals("private.jar") }.map { zipTree(it) }
    })
}

tasks.register<Copy>("copyFile") {
    dependsOn("uberJar")
    from(layout.buildDirectory.file("DmPlugin.jar"))
    into("DmPlugin.jar")
}

tasks.register<Exec>("signFile") {
    dependsOn("copyFile")
    commandLine("cmd", "/c", "sign.bat")
}