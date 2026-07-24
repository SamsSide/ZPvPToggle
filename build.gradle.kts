plugins {
    kotlin("jvm") version "2.2.20"
    id("com.gradleup.shadow") version "8.3.0"
}

group = "zepsizola.me"
version = "1.9.1-crafted"

repositories {
    mavenCentral()
    // PaperMC repository for Paper API and Folia
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc-repo"
    }
    // Sonatype repository for additional dependencies if needed
    maven("https://oss.sonatype.org/content/groups/public/") {
        name = "sonatype"
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.2.build.+")
    // Bundle the Kotlin runtime into the shaded jar so the plugin is self-contained and no longer
    // depends on an external MCKotlin runtime plugin.
    implementation(kotlin("stdlib"))

    // bStats - this will be included in the JAR
    implementation("org.bstats:bstats-bukkit:3.0.2")

    // HikariCP for database connection pooling - will be included in the JAR
    implementation("com.zaxxer:HikariCP:4.0.3")

    // Database dependencies - using compileOnly to avoid bundling them
    compileOnly("org.xerial:sqlite-jdbc:3.43.0.0")
}

val targetJavaVersion = 25

kotlin {
    // Compile with a JDK 25 toolchain — required to read the Paper 26.2 API (Java 25 class files).
    jvmToolchain(targetJavaVersion)
    // The JDK 25 toolchain above is required to COMPILE against the Paper 26.2 API, but the emitted
    // bytecode level is deliberately lower: Kotlin 2.2.x cannot emit JVM 25 bytecode, and the shadow
    // 8.3 plugin's bundled ASM cannot process JVM 22/23/24 bytecode. Emit JVM 21 bytecode — the level
    // this plugin already shipped, fully loadable by the Java 25 server runtime and shadeable. Keep
    // both compile tasks aligned to avoid a JVM-target consistency error.
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
}

// Paper 26.2 publishes Gradle module metadata that requires JVM 25 consumers. Because we emit lower
// bytecode (above), our inferred target-JVM attribute drops below 25 and dependency resolution would
// reject paper-api. The lower bytecode runs on the Java 25 runtime without issue, so advertise JVM 25
// for dependency selection while still emitting the lower-target bytecode.
listOf("compileClasspath", "runtimeClasspath", "testCompileClasspath", "testRuntimeClasspath").forEach { name ->
    configurations.named(name).configure {
        attributes.attribute(
            org.gradle.api.attributes.java.TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE,
            25
        )
    }
}

tasks {
    build {
        dependsOn("shadowJar")
    }

    shadowJar {
        relocate("org.bstats", "zepsizola.me.zPvPToggle.bstats")
        relocate("com.zaxxer.hikari", "zepsizola.me.zPvPToggle.libs.hikari")
        archiveVersion.set(project.version.toString())
        archiveClassifier.set("")
        minimize {
            // Keep the entire Kotlin stdlib: the plugin relies on it at runtime and parts of it are
            // only reached reflectively, which minimize()'s static analysis cannot see.
            exclude(dependency("org.jetbrains.kotlin:.*:.*"))
        }
    }

    processResources {
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
