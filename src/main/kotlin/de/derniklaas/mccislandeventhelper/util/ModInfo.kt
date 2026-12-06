package de.derniklaas.mccislandeventhelper.util

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import kotlin.jvm.optionals.getOrNull
import net.fabricmc.loader.api.FabricLoader
import net.fabricmc.loader.api.SemanticVersion
import net.fabricmc.loader.api.Version
import net.fabricmc.loader.api.metadata.ModMetadata

object ModInfo {
    private val metadata: ModMetadata? =
        FabricLoader.getInstance().getModContainer(MOD_ID).map { it.metadata }.getOrNull()

    private val semanticVersion: SemanticVersion? = metadata?.version as? SemanticVersion

    val version: Version? = semanticVersion

    val versionString: String = metadata?.version?.friendlyString ?: "dev"

    val target: String? = semanticVersion?.buildKey?.getOrNull()

    val homepage: String? = metadata?.contact?.get("homepage")?.getOrNull()
}
