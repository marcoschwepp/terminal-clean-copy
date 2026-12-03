import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.tasks.RunIdeTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm") version "2.5.0"
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = "dev.schweppe"
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        create(providers.gradleProperty("platformType"), providers.gradleProperty("platformVersion"))
    }
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
}

// 2025.3 runs on Java 21; newer IDEs run Java 21 bytecode as well.
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

/** The release notes of this version: the bullet list under "## [version]" in CHANGELOG.md, as HTML. */
fun changeNotesFor(version: String): String {
    val changelog = file("CHANGELOG.md").readText()
    val section = changelog.substringAfter("## [$version]", "").substringBefore("\n## [")
    val items = section.lines().filter { it.startsWith("- ") }.map { it.removePrefix("- ").trim() }
    return if (items.isEmpty()) "" else items.joinToString("", "<ul>", "</ul>") { "<li>$it</li>" }
}

intellijPlatform {
    pluginConfiguration {
        version = providers.gradleProperty("pluginVersion")
        // Computed while configuring - a provider lambda would capture the build script (configuration cache).
        changeNotes = changeNotesFor(providers.gradleProperty("pluginVersion").get())
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
    }

    // Marketplace signing: certificate chain, private key and its password come from the environment
    // (see README, "Publishing"). Without them `signPlugin` and `publishPlugin` fail, building does not.
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }

    // `./gradlew verifyPlugin`: the oldest supported PhpStorm and the newest release (verifyIdeVersions).
    pluginVerification {
        ides {
            providers.gradleProperty("verifyIdeVersions").get().split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach {
                create(IntelliJPlatformType.PhpStorm, it)
            }
        }
    }

    buildSearchableOptions = false
}

// `./gradlew runLocalIde -PlocalIdePath=…/PhpStorm.app`: try the plugin in an installed IDE instead of the sandbox one.
val localIdePath = providers.gradleProperty("localIdePath")
if (localIdePath.isPresent) {
    intellijPlatformTesting.runIde.register("runLocalIde") {
        localPath = file(localIdePath.get())
    }
}

tasks.withType<RunIdeTask>().configureEach {
    jvmArgumentProviders += CommandLineArgumentProvider { listOf("-Didea.log.debug.categories=#dev.schweppe.terminalcleancopy") }
}
