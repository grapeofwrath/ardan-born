import xyz.jpenilla.runpaper.task.RunServer
import java.security.MessageDigest
import java.net.URI

plugins {
    java
    id("xyz.jpenilla.run-paper") version "3.1.0"
}

group = "dev.grapeofwrath"
version = "1.10.0"

val paperVersion = "26.3.build.256-stable"
val minecraftVersion = "26.3"
// The playtest server runs Purpur, as the live server does.
val purpurBuild = "2661"
val purpurMd5 = "555bf273fec88a7d0912c4de918b1f3f"
val purpurJar = layout.buildDirectory.file("purpur/purpur-$minecraftVersion-$purpurBuild.jar")

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperVersion")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release = 25
    }

    processResources {
        filteringCharset = "UTF-8"
        // For the hash of the resource pack; players get it from the docs site.
        from("docs/static/pack") { into("pack") }
        val props = mapOf("version" to project.version, "apiVersion" to minecraftVersion)
        inputs.properties(props)
        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }

    runServer {
        // Downloads Paper and starts a local test server in ./run with the plugin loaded.
        minecraftVersion(minecraftVersion)
        jvmArgs("-Dcom.mojang.eula.agree=true")
    }

    val downloadPurpur by registering {
        description = "Downloads the Purpur server jar for the playtest server."
        val out = purpurJar
        val url = "https://api.purpurmc.org/v2/purpur/$minecraftVersion/$purpurBuild/download"
        val md5 = purpurMd5
        val build = purpurBuild
        outputs.file(out)
        doLast {
            val file = out.get().asFile
            file.parentFile.mkdirs()
            val bytes = URI(url).toURL().openStream().use { it.readBytes() }
            val got = MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
            check(got == md5) { "Purpur $build md5 is $got, expected $md5" }
            file.writeBytes(bytes)
        }
    }

    // Server for Claude's own playtests, in ./run-test, on Purpur. Start it with tools/playtest/server.
    register<RunServer>("runTestServer") {
        group = "run paper"
        description = "Runs the loopback-only Purpur playtest server in ./run-test."
        dependsOn(downloadPurpur)
        serverJar(purpurJar)
        minecraftVersion(minecraftVersion)
        runDirectory = layout.projectDirectory.dir("run-test")
        pluginJars(jar.flatMap { it.archiveFile })
        jvmArgs("-Dcom.mojang.eula.agree=true", "-Xmx1536m")
    }
}
