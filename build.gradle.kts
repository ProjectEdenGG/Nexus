@file:Suppress("SpellCheckingInspection")

val parchmentVersion: String by project
val edenApiVersion: String by project

plugins {
    `java-library`
    `maven-publish`
    id("io.freefair.lombok") version "9.5.0"
    id("com.gradleup.shadow") version "9.3.0"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.21"
}

repositories {
    mavenLocal {
        content {
            includeGroup("gg.projecteden")
            includeGroup("net.coreprotect")
            includeModule("tech.blastmc.holograms", "HologramsAPI")
        }
    }
    mavenCentral()
    maven { url = uri("https://maven.projecteden.gg/releases") }
    maven { url = uri("https://maven.projecteden.gg/snapshots") }
    maven { url = uri("https://jitpack.io") }
    maven { url = uri("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") }
    maven { url = uri("https://repo.papermc.io/repository/maven-public/") }
    maven { url = uri("https://repo.onarandombox.com/content/groups/public/") }
    maven { url = uri("https://repo.aikar.co/content/groups/aikar/") }
    maven {
        url = uri("https://ci.athion.net/job/FastAsyncWorldEdit/ws/mvn/")
        content { includeGroup("com.fastasyncworldedit") }
    }
    maven {
        url = uri("https://repo.inventivetalent.org/content/groups/public/")
        content { includeGroup("org.inventivetalent") }
    }
    maven { url = uri("https://repo.codemc.io/repository/maven-public/") }
    maven { url = uri("https://repo.codemc.io/repository/maven-releases/") }
    maven { url = uri("https://repo.codemc.io/repository/maven-snapshots/") }
    maven { url = uri("https://maven.citizensnpcs.co/repo") }
    maven { url = uri("https://repo.md-5.net/content/groups/public/") }
    maven { url = uri("https://repo.viaversion.com") }
    maven { url = uri("https://maven.enginehub.org/repo/") }
    maven { url = uri("https://eldonexus.de/repository/maven-public/") }
    maven { url = uri("https://oss.sonatype.org/content/repositories/snapshots") }
    maven { url = uri("https://nexus.neetgames.com/repository/maven-releases/") }
    maven { url = uri("https://repo.phoenix616.dev/") }
//    maven { url = uri("https://ci.ender.zone/plugin/repository/everything/") }
//    maven { url = uri("https://ci.ender.zone/plugin/repository/project/") }
    maven { url = uri("https://s01.oss.sonatype.org/content/repositories/snapshots/") }
    maven { url = uri("https://repo.repsy.io/mvn/quantiom/minecraft") }
    maven { url = uri("https://nexus.neetgames.com/repository/maven-public") }
    maven { url = uri("https://maven.playpro.com/") }
    maven { url = uri("https://mvn.lib.co.nz/public") }
//    maven { url = uri("https://repo.magmaguy.com/releases") }

//    maven("https://repo.mineinabyss.com/releases") // PlayerAnimator
}

dependencies {
    paperweight.paperDevBundle(parchmentVersion, "gg.projecteden.parchment")
    compileOnly("gg.projecteden.parchment:parchment-api:${parchmentVersion}")
    implementation("gg.projecteden:eden-common:${edenApiVersion}")
    implementation("gg.projecteden:eden-db:${edenApiVersion}")
    implementation("gg.projecteden:eden-discord:${edenApiVersion}")
    implementation("org.objenesis:objenesis:3.2")
    implementation("org.checkerframework:checker-qual:3.32.0")
    implementation("com.github.ProjectEdenGG:norm:0843afb4e5")
    implementation("dev.morphia.morphia:core:1.6.2-SNAPSHOT")
    implementation("it.sauronsoftware.cron4j:cron4j:2.2.5")
    implementation("com.github.instagram4j:instagram4j:2.0.7")
    implementation("org.twitter4j:twitter4j-core:4.1.2")
    implementation("com.google.api-client:google-api-client:2.2.0")
    implementation("com.google.oauth-client:google-oauth-client-jetty:1.34.1")
    implementation("com.google.apis:google-api-services-sheets:v4-rev20221216-2.0.0")
    implementation("com.github.mpkorstanje:simmetrics-core:4.1.1")
    implementation("org.jetbrains:annotations:24.0.1")
    implementation("net.jthink:jaudiotagger:3.0.1")
    implementation("fr.skytasul:glowingentities:2.0.0")
    implementation("tech.blastmc.lights:LxGoAPI:1.0.10-SNAPSHOT")
    implementation("de.sfuhrm:sudoku:5.0.1")
    implementation(platform("com.intellectualsites.bom:bom-newest:1.56")) // Ref: https://github.com/IntellectualSites/bom
    compileOnly("mysql:mysql-connector-java:8.0.33")
    compileOnly("org.slf4j:slf4j-api:2.0.5")
    compileOnly("gg.projecteden.crates:api:1.0.7-SNAPSHOT")
    compileOnly("tech.blastmc.holograms:HologramsAPI:1.3.0-SNAPSHOT")
    compileOnly("fr.moribus:ImageOnMap:4.3.1-EDEN")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7")
    compileOnly("net.luckperms:api:5.5")
    compileOnly("com.sk89q.worldguard:worldguard-core:7.0.6-SNAPSHOT")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.6-SNAPSHOT")
    compileOnly("org.mvplugins.multiverse.core:multiverse-core:5.2.0-SNAPSHOT")
    compileOnly("org.mvplugins.multiverse.inventories:multiverse-inventories:5.1.0-SNAPSHOT")
    compileOnly("com.dumptruckman.minecraft:JsonConfiguration:1.1")
    compileOnly("net.minidev:json-smart:2.4.10")
    compileOnly("de.tr7zw:item-nbt-api-plugin:2.15.1")
    compileOnly("com.comphenix.protocol:ProtocolLib:4.7.0")
    compileOnly("com.github.koca2000:NoteBlockAPI:1.4.4")
    compileOnly("com.github.BlueMap-Minecraft:BlueMapAPI:v1.3.1")
    compileOnly("com.arcaniax:HeadDatabase-API:1.3.2")
    compileOnly("com.viaversion:viaversion-api:5.2.2-SNAPSHOT")
    compileOnly("com.github.jikoo.OpenInv:openinvapi:5.1.5")
    compileOnly("world.bentobox:bentobox:1.20.1-SNAPSHOT")
    compileOnly("nl.pim16aap2:BigDoors:0.1.8.39")
    compileOnly("net.coreprotect:coreprotect:23.0")
//    compileOnly("com.magmaguy:BetterStructures:1.7.0")
    compileOnly("com.fastasyncworldedit:FastAsyncWorldEdit-Core")
    compileOnly("com.fastasyncworldedit:FastAsyncWorldEdit-Bukkit") { isTransitive = false }
    compileOnly("com.griefcraft:lwc:2.3.2-dev")
    compileOnly("com.intellectualsites.plotsquared:plotsquared-core")
    compileOnly("com.intellectualsites.plotsquared:plotsquared-bukkit") { isTransitive = false }
    compileOnly("net.citizensnpcs:citizensapi:2.0.37-SNAPSHOT")
    compileOnly("net.citizensnpcs:citizens-main:2.0.37-SNAPSHOT") {
        exclude("*", "*")
    }
    compileOnly("me.libraryaddict.disguises:libsdisguises:11.0.18") {
        exclude("org.spigotmc", "spigot-api")
        exclude("org.spigotmc", "spigot")
    }
    compileOnly("com.gmail.nossr50.mcMMO:mcMMO:2.3.001-SNAPSHOT@jar") {
        exclude("com.sk89q.worldedit", "worldedit-core")
        exclude("com.sk89q.worldedit.worldedit-libs", "core")
    }
    compileOnly("world.bentobox:aoneblock:1.17.0-SNAPSHOT")
    compileOnly(files("libs/BuycraftX.jar"))
    compileOnly(files("libs/nuvotifier-universal-2.3.4.jar"))

    compileOnly("org.projectlombok:lombok:1.18.36")
    annotationProcessor("org.projectlombok:lombok:1.18.36")

    compileOnly("com.github.Gecolay.GSit:core:3.5.1")

//    implementation("com.ticxo:PlayerAnimator:R1.2.7")
}

group = "gg.projecteden"
description = "Nexus"
version = "2.0.0"

paperweight.reobfArtifactConfiguration = io.papermc.paperweight.userdev.ReobfArtifactConfiguration.MOJANG_PRODUCTION

publishing {
    publications.create<MavenPublication>("maven") {
        from(components["java"])
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

tasks {
    assemble {
        dependsOn(shadowJar)
    }

    compileJava {
        options.encoding = Charsets.UTF_8.name()
        options.release.set(25)
        options.compilerArgs.add("-parameters")
        options.compilerArgs.add("-proc:full")
        options.compilerArgs.addAll(
            listOf(
                "-Xlint:-unchecked",
                "-Xlint:-deprecation",
                "-Xlint:-removal",
                "-Xlint:-dep-ann"
            )
        )
    }

    javadoc { options.encoding = Charsets.UTF_8.name() }

    processResources {
        filteringCharset = Charsets.UTF_8.name()

        filesMatching("plugin.yml") {
            expand("version" to project.version)
        }
    }

    shadowJar {
        exclude("**/*.png")
        exclude("**/*.txt")
        exclude("lombok/**")
        exclude("**/*.lombok")
        exclude("META-INF/**")
        exclude("kotlin/**")

        minimize {}
    }

    shadowJar {
        archiveClassifier.set("")
        exclude("gg/projecteden/api/interfaces/**")
    }
}