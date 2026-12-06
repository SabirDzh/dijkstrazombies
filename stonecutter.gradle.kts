import java.util.Properties

plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "1.21.1-neoforge"

val activeNode = (stonecutter.active ?: error("No active Stonecutter version")).project
val versionPropsFile = rootDir.resolve("versions/$activeNode/gradle.properties")
val versionProps = Properties().apply {
    versionPropsFile.inputStream().use(::load)
}
extra["active_node"] = activeNode
extra["active_minecraft_version"] = versionProps.getProperty("minecraft_version")
extra["active_neo_version"] = versionProps.getProperty("neo_version")
