import org.gradle.api.tasks.SourceSetContainer
import org.gradle.jvm.tasks.Jar

plugins {
    `java-library`
    id("net.neoforged.moddev") version "2.0.140"
}

group = providers.gradleProperty("mod_group").get()
version = providers.gradleProperty("mod_version").get()

val modId = providers.gradleProperty("mod_id").get()
val neoVersion = rootProject.extra["active_neo_version"] as String

evaluationDependsOn(":core")
evaluationDependsOn(":mc-bridge")

val coreMain = project(":core").extensions.getByType<SourceSetContainer>().getByName("main")
val bridgeMain = project(":mc-bridge").extensions.getByType<SourceSetContainer>().getByName("main")

base {
    archivesName.set(modId)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(21)
}

neoForge {
    version = neoVersion

    runs {
        create("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        create("gameTestServer") {
            type = "gameTestServer"
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
    }

    mods {
        create(modId) {
            sourceSet(sourceSets.main.get())
            sourceSet(bridgeMain)
            sourceSet(coreMain)
        }
    }

    unitTest {
        enable()
        testedMod = mods.named(modId)
    }
}

dependencies {
    implementation(project(":mc-bridge"))
    implementation(project(":core"))

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.assertj:assertj-core:3.26.3")
}

tasks.named<Jar>("jar") {
    from(coreMain.output)
    from(bridgeMain.output)
}

tasks.test {
    useJUnitPlatform()
}
