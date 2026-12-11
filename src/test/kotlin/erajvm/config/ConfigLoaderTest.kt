package erajvm.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import java.io.File

class ConfigLoaderTest {

    private fun writeConfig(dir: File, name: String, content: String) {
        dir.mkdirs()
        File(dir, name).writeText(content)
    }

    private fun tempDirs(suffix: String): Pair<File, File> {
        val tmp = File(System.getProperty("java.io.tmpdir"), "erajvm-test-$suffix")
        tmp.mkdirs()
        return Pair(File(tmp, "exe"), File(tmp, "csv"))
    }

    @Test
    fun defaultsAreLoaded() {
        val (exeDir, csvDir) = tempDirs("defaults")
        // No config files written - only defaults should be present
        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertNotNull(layers.defaults[ConfigKey.WindowX])
        assertEquals(760, layers.defaults[ConfigKey.WindowX])
        assertEquals(124, layers.defaults.size)
    }

    @Test
    fun systemLayerOverridesDefaults() {
        val (exeDir, csvDir) = tempDirs("system")
        writeConfig(csvDir, "_default.config", "WindowX:1024\nWindowY:768\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(1024, layers.system[ConfigKey.WindowX])
        assertEquals(768, layers.system[ConfigKey.WindowY])
        assertEquals(1024, layers.merged()[ConfigKey.WindowX])
        assertEquals(768, layers.merged()[ConfigKey.WindowY])
    }

    @Test
    fun installLayerOverridesSystem() {
        val (exeDir, csvDir) = tempDirs("install")
        writeConfig(csvDir, "_default.config", "WindowX:1024\n")
        writeConfig(exeDir, "emuera.config", "WindowX:1280\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(1024, layers.system[ConfigKey.WindowX])
        assertEquals(1280, layers.install[ConfigKey.WindowX])
        assertEquals(1280, layers.merged()[ConfigKey.WindowX])
    }

    @Test
    fun gameLayerOverridesInstall() {
        val (exeDir, csvDir) = tempDirs("game")
        writeConfig(csvDir, "_default.config", "WindowX:1024\n")
        writeConfig(exeDir, "emuera.config", "WindowX:1280\n")
        writeConfig(csvDir, "_fixed.config", "WindowX:1920\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(1024, layers.system[ConfigKey.WindowX])
        assertEquals(1280, layers.install[ConfigKey.WindowX])
        assertEquals(1920, layers.game[ConfigKey.WindowX])
        assertEquals(1920, layers.merged()[ConfigKey.WindowX])
    }

    @Test
    fun fixedConfigFallsBackToFixedConfigWithoutUnderscore() {
        val (exeDir, csvDir) = tempDirs("fixedfallback")
        writeConfig(csvDir, "fixed.config", "WindowX:1600\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(1600, layers.game[ConfigKey.WindowX])
        assertEquals(1600, layers.merged()[ConfigKey.WindowX])
    }

    @Test
    fun defaultConfigFallsBackToDefaultConfigWithoutUnderscore() {
        val (exeDir, csvDir) = tempDirs("defaultfallback")
        writeConfig(csvDir, "default.config", "WindowX:1440\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(1440, layers.system[ConfigKey.WindowX])
        assertEquals(1440, layers.merged()[ConfigKey.WindowX])
    }

    @Test
    fun missingFilesAreSkipped() {
        val (exeDir, csvDir) = tempDirs("missing")
        // No config files written at all

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(0, layers.system.size)
        assertEquals(0, layers.install.size)
        assertEquals(0, layers.game.size)
        assertEquals(0, layers.cli.size)
        // Defaults should still be present
        assertEquals(124, layers.defaults.size)
    }

    @Test
    fun invalidValuesAreSkipped() {
        val (exeDir, csvDir) = tempDirs("invalid")
        writeConfig(csvDir, "_default.config", "WindowX:notanumber\nWindowY:768\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertNull(layers.system[ConfigKey.WindowX])
        assertEquals(768, layers.system[ConfigKey.WindowY])
        // Default should apply for WindowX
        assertEquals(760, layers.merged()[ConfigKey.WindowX])
    }

    @Test
    fun boolValuesAreParsed() {
        val (exeDir, csvDir) = tempDirs("bool")
        writeConfig(csvDir, "_default.config", "IgnoreCase:false\nAutoSave:true\nUseMouse:1\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(false, layers.system[ConfigKey.IgnoreCase])
        assertEquals(true, layers.system[ConfigKey.AutoSave])
        assertEquals(true, layers.system[ConfigKey.UseMouse])
    }

    @Test
    fun enumValuesAreParsedAsStrings() {
        val (exeDir, csvDir) = tempDirs("enum")
        writeConfig(csvDir, "_default.config", "TextDrawingMode:GRAPHICS\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals("GRAPHICS", layers.system[ConfigKey.TextDrawingMode])
    }

    @Test
    fun japaneseKeyNamesAreRecognized() {
        val (exeDir, csvDir) = tempDirs("japanese")
        writeConfig(csvDir, "_default.config", "ウィンドウ幅:1024\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(1024, layers.system[ConfigKey.WindowX])
    }

    @Test
    fun cliLayerIsEmptyByDefault() {
        val (exeDir, csvDir) = tempDirs("cli")
        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val layers = ConfigLoader.loadAll(params)

        assertEquals(0, layers.cli.size)
    }
}
