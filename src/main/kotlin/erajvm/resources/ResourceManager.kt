package erajvm.resources

import erajvm.resources.csvtables.CsvResourceParser
import erajvm.resources.csvtables.ResourceTables
import erajvm.resources.fonts.FontManager
import erajvm.resources.graphics.GBufferManager
import erajvm.resources.graphics.TextureCache
import erajvm.resources.sound.SoundManager
import java.io.File
import java.util.LinkedHashMap

/**
 * Singleton resource manager holding all resource sub-managers for a loaded game.
 *
 * Holds `ResourceTables`, `TextureCache`, `GBufferManager`, `SoundManager`,
 * `FontManager`. Mirrors Emuera's `AppContents` resource container.
 *
 * `loadGame` reads GRAPHICS.CSV / SOUND.CSV / FONT.CSV from the game directory,
 * builds `ResourceTables`, and wires them into every sub-manager. `unloadGame`
 * disposes all cached textures, buffers, sounds and fonts.
 */
object ResourceManager {

    /** Tables loaded from the game's resource CSVs (null before loadGame). */
    private var tables: ResourceTables? = null

    /** Texture cache for sprite/background graphics. Recreated on each loadGame. */
    var textureCache: TextureCache = TextureCache()

    /** G* graphics buffer manager. */
    val gBufferManager: GBufferManager = GBufferManager()

    // ---------------- load / unload (6.1, 6.2, 6.3) ----------------

    /**
     * Loads all resource CSVs from [gameDir], builds [ResourceTables], and wires
     * them into `TextureCache`, `SoundManager` and `FontManager`.
     *
     * Missing CSVs are treated as empty tables (as Emuera treats absent files).
     * Safe to call repeatedly — unloads the previous game first.
     */
    fun loadGame(gameDir: File) {
        unloadGame()

        val graphicsRows = loadCsv(File(gameDir, "GRAPHICS.CSV"))
        val soundRows = loadCsv(File(gameDir, "SOUND.CSV"))
        val fontRows = loadCsv(File(gameDir, "FONT.CSV"))

        tables = CsvResourceParser.buildTables(graphicsRows, soundRows, fontRows)

        textureCache = TextureCache(tables)
        SoundManager.setTables(tables)
        FontManager.setTables(tables)
    }

    /** Disposes all textures, buffers, sounds, fonts and clears the tables. */
    fun unloadGame() {
        textureCache.dispose()
        gBufferManager.disposeAll()
        SoundManager.dispose()
        FontManager.dispose()
        tables = null
        textureCache = TextureCache()
    }

    // ---------------- exist checks (6.4) ----------------

    /** Returns true when graphic resource `id` is defined in GRAPHICS.CSV. */
    fun graphicExists(id: Int): Boolean = tables?.graphics?.containsKey(id) == true

    /** Returns true when sound resource `id` is defined in SOUND.CSV. */
    fun soundExists(id: Int): Boolean = tables?.sounds?.containsKey(id) == true

    /** Returns true when font resource `id` is defined in FONT.CSV. */
    fun fontExists(id: Int): Boolean = tables?.fonts?.containsKey(id) == true

    /** Returns the loaded [ResourceTables], or null if no game is loaded. */
    fun getTables(): ResourceTables? = tables

    private fun loadCsv(file: File): List<Map<String, String>> =
        if (file.exists()) CsvResourceParser.parseFile(file) else emptyList()
}
