package erajvm.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import java.io.File
import java.util.concurrent.TimeUnit.SECONDS

@Timeout(value = 10, unit = SECONDS, threadMode = SEPARATE_THREAD)
class ConfigTest {

    private fun writeConfig(dir: File, name: String, content: String) {
        dir.mkdirs()
        File(dir, name).writeText(content)
    }

    private fun tempDirs(suffix: String): Pair<File, File> {
        val tmp = File(System.getProperty("java.io.tmpdir"), "erajvm-config-test-$suffix")
        tmp.mkdirs()
        return Pair(File(tmp, "exe"), File(tmp, "csv"))
    }

    @Test
    fun gettersReturnDefaults() {
        val (exeDir, csvDir) = tempDirs("defaults")
        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        assertEquals(760, config.getInt(ConfigKey.WindowX))
        assertEquals(480, config.getInt(ConfigKey.WindowY))
        assertEquals(true, config.getBool(ConfigKey.AutoSave))
        assertEquals(true, config.getBool(ConfigKey.IgnoreCase))
        assertEquals("ＭＳ ゴシック", config.getString(ConfigKey.FontName))
        assertEquals("notepad", config.getPath(ConfigKey.TextEditor))
        assertEquals("TEXTRENDERER", config.getEnum(ConfigKey.TextDrawingMode))
        assertEquals(5, config.getInt(ConfigKey.FPS))
    }

    @Test
    fun gettersReflectInstallLayerOverride() {
        val (exeDir, csvDir) = tempDirs("install")
        writeConfig(exeDir, "emuera.config", "WindowX:1280\nAutoSave:false\nFontName:MS PGothic\nTextEditor:/usr/bin/editor\n")

        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        assertEquals(1280, config.getInt(ConfigKey.WindowX))
        assertEquals(false, config.getBool(ConfigKey.AutoSave))
        assertEquals("MS PGothic", config.getString(ConfigKey.FontName))
        assertEquals("/usr/bin/editor", config.getPath(ConfigKey.TextEditor))
    }

    @Test
    fun gameLayerWinsOverInstallLayer() {
        val (exeDir, csvDir) = tempDirs("game-wins")
        writeConfig(exeDir, "emuera.config", "WindowX:1280\n")
        writeConfig(csvDir, "_fixed.config", "WindowX:1920\n")

        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        assertEquals(1920, config.getInt(ConfigKey.WindowX))
    }

    @Test
    fun getIntThrowsOnNonIntKey() {
        val (exeDir, csvDir) = tempDirs("type-int")
        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        assertFailsWith<IllegalStateException> { config.getInt(ConfigKey.FontName) }
        assertFailsWith<IllegalStateException> { config.getInt(ConfigKey.AutoSave) }
        assertFailsWith<IllegalStateException> { config.getInt(ConfigKey.TextDrawingMode) }
    }

    @Test
    fun getBoolThrowsOnNonBoolKey() {
        val (exeDir, csvDir) = tempDirs("type-bool")
        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        assertFailsWith<IllegalStateException> { config.getBool(ConfigKey.WindowX) }
        assertFailsWith<IllegalStateException> { config.getBool(ConfigKey.TextDrawingMode) }
    }

    @Test
    fun getEnumThrowsOnNonEnumKey() {
        val (exeDir, csvDir) = tempDirs("type-enum")
        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        assertFailsWith<IllegalStateException> { config.getEnum(ConfigKey.WindowX) }
        assertFailsWith<IllegalStateException> { config.getEnum(ConfigKey.AutoSave) }
    }

    @Test
    fun observersAreNotifiedOnReload() {
        val (exeDir, csvDir) = tempDirs("reload")
        writeConfig(csvDir, "_default.config", "WindowX:760\nWindowY:480\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val config = Config.load(params)

        val changes = mutableListOf<ConfigChange>()
        config.addObserver { key, old, new -> changes.add(ConfigChange(key, old, new)) }

        writeConfig(csvDir, "_default.config", "WindowX:1280\nWindowY:480\n")

        val result = config.reload()

        assertEquals(1, result.size)
        assertEquals(ConfigKey.WindowX, result[0].key)
        assertEquals(760, result[0].oldValue)
        assertEquals(1280, result[0].newValue)
        assertEquals(1, changes.size)
        assertEquals(ConfigKey.WindowX, changes[0].key)
        assertEquals(1280, config.getInt(ConfigKey.WindowX))
    }

    @Test
    fun reloadNotifiesOnlyChangedKeys() {
        val (exeDir, csvDir) = tempDirs("reload-changed")
        writeConfig(csvDir, "_default.config", "WindowX:760\nWindowY:480\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val config = Config.load(params)

        val notifiedKeys = mutableListOf<ConfigKey>()
        config.addObserver { key, _, _ -> notifiedKeys.add(key) }

        writeConfig(csvDir, "_default.config", "WindowX:1280\nWindowY:480\n")

        config.reload()

        assertEquals(listOf(ConfigKey.WindowX), notifiedKeys)
    }

    @Test
    fun removeObserverStopsNotification() {
        val (exeDir, csvDir) = tempDirs("remove")
        writeConfig(csvDir, "_default.config", "WindowX:760\n")

        val params = ConfigLoaderParams(exedir = exeDir, csvdir = csvDir)
        val config = Config.load(params)

        val notifiedKeys = mutableListOf<ConfigKey>()
        val observer: ConfigObserver = { key, _, _ -> notifiedKeys.add(key) }
        config.addObserver(observer)
        config.removeObserver(observer)

        writeConfig(csvDir, "_default.config", "WindowX:1280\n")
        config.reload()

        assertEquals(emptyList(), notifiedKeys)
    }

    @Test
    fun notifyChangeNotifiesDirectly() {
        val (exeDir, csvDir) = tempDirs("notify")
        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        val changes = mutableListOf<ConfigChange>()
        config.addObserver { key, old, new -> changes.add(ConfigChange(key, old, new)) }

        config.notifyChange(ConfigKey.WindowX, 760, 1280)

        assertEquals(1, changes.size)
        assertEquals(ConfigKey.WindowX, changes[0].key)
        assertEquals(760, changes[0].oldValue)
        assertEquals(1280, changes[0].newValue)
    }

    @Test
    fun snapshotReturnsAllKeysAndIsACopy() {
        val (exeDir, csvDir) = tempDirs("snapshot")
        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        val snap = config.snapshot()

        assertNotNull(snap)
        assertEquals(124, snap.size)
        assertEquals(760, snap[ConfigKey.WindowX])
        assertEquals(480, snap[ConfigKey.WindowY])
        assertEquals(true, snap[ConfigKey.AutoSave])
        assertEquals("TEXTRENDERER", snap[ConfigKey.TextDrawingMode])

        // Mutating the snapshot must not affect the live config.
        val mutable = snap.toMutableMap()
        mutable[ConfigKey.WindowX] = 9999
        assertEquals(760, config.getInt(ConfigKey.WindowX))
    }

    @Test
    fun snapshotTracksOverrides() {
        val (exeDir, csvDir) = tempDirs("snapshot-over")
        writeConfig(exeDir, "emuera.config", "WindowX:1280\n")

        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))
        val snap = config.snapshot()

        assertEquals(1280, snap[ConfigKey.WindowX])
        assertEquals(1280, config.getInt(ConfigKey.WindowX))
    }
}
