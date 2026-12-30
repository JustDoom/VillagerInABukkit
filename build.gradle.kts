plugins {
    `java-library`
    `maven-publish`
    id("com.gradleup.shadow") version "9.6.1"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24"
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

group = "com.imjustdoom.villagerinabucket"
if (!project.hasProperty("buildWithoutGitHash")) {
    fun getShortCommitHash(): Provider<String> = providers.exec {
        commandLine("git", "rev-parse", "--short", "HEAD")
    }.standardOutput.asText.map { it.trim().ifEmpty { "unknown" } }
    version = "${rootProject.version}-${getShortCommitHash().get()}"
}

repositories {
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
    maven {
        name = "jitpack"
        url = uri("https://jitpack.io")
    }
    maven {
        name = "worldguard"
        url = uri("https://maven.enginehub.org/repo/")
    }
}

dependencies {
    compileOnly("com.github.amnoah.betterreload:api:v1.0.0")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.22") {
        // Paper 26.4.1 ships newer versions than WorldEdit's strict "Mojang provides" constraints.
        exclude(group = "com.google.guava", module = "guava")
        exclude(group = "com.google.code.gson", module = "gson")
        exclude(group = "it.unimi.dsi", module = "fastutil")
    }
    compileOnly("com.github.GriefPrevention:GriefPrevention:16.18.7")
    implementation("org.bstats:bstats-bukkit:3.1.0")
    paperweight.paperDevBundle("26.4.1.build.+")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withJavadocJar()
}

tasks {
    javadoc {
        options.encoding = "UTF-8"
        (options as StandardJavadocDocletOptions).apply {
            links("https://jd.papermc.io/paper/26.4.1/")
            title = "${project.name} ${project.version} API"
            addStringOption("Xdoclint:none", "-quiet") // Suppress warnings for missing Javadoc
        }
    }

    shadowJar {
        dependencies {
            include(dependency("org.bstats:bstats-bukkit:3.1.0"))
            include(dependency("org.bstats:bstats-base:3.1.0"))
        }
        relocate("org.bstats", project.group.toString() + ".bstats")
        archiveFileName.set("${rootProject.name}-paper-${project.version}.jar")
    }

    processResources {
        val pluginName = rootProject.name
        val pluginVersion = project.version
        val pluginGroup = project.group

        filesMatching("**/plugin.yml") {
            expand(
                "name" to pluginName,
                "version" to pluginVersion,
                "group" to pluginGroup
            )
        }
    }

    runServer {
        minecraftVersion("26.4.1")
        downloadPlugins {
            modrinth("luckperms", "v5.5.71-bukkit")
        }
        dependsOn(shadowJar)
    }

    build {
        dependsOn(shadowJar)
        dependsOn(javadoc)
    }
}

publishing {
    repositories {
        maven {
            name = "imjustdoom"
            url = uri("https://repo.imjustdoom.com/releases")
            credentials {
                username = System.getenv("MAVEN_NAME")
                password = System.getenv("MAVEN_SECRET")
            }
            authentication {
                create<BasicAuthentication>("basic")
            }
        }
    }
    publications {
        create<MavenPublication>("maven") {
            groupId = project.group.toString()
            version = project.version.toString()
            from(components["java"])
        }
    }
}