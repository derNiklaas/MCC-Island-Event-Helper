package de.derniklaas.mccislandeventhelper.util

import de.derniklaas.mccislandeventhelper.MccIslandEventHelperClient.Companion.MOD_ID
import java.nio.file.Files
import java.nio.file.Path
import net.fabricmc.loader.api.FabricLoader

object ModFiles {
    private val directory: Path = FabricLoader.getInstance().configDir.resolve(MOD_ID)

    fun file(name: String): Path {
        Files.createDirectories(directory)
        return directory.resolve(name)
    }
}
