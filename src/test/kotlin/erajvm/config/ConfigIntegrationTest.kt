package erajvm.config

import erajvm.config.settings.SettingsModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import java.io.File

@Timeout(value = 30, unit = java.util.concurrent.TimeUnit.SECONDS, threadMode = SEPARATE_THREAD)
class ConfigIntegrationTest {

    private fun loadSampleAsSystem(): ConfigLayers {
        val tmp = File(System.getProperty("java.io.tmpdir"), "erajvm-integration-sample")
        tmp.mkdirs()
        val exeDir = File(tmp, "exe")
        val csvDir = File(tmp, "csv")
        csvDir.mkdirs()
        // Copy the sample config into the csv dir as _default.config (system layer)
        val sampleStream = javaClass.classLoader.getResourceAsStream("erajvm/config/sample-emuera.cnf")
            ?: error("sample-emuera.cnf not found on test classpath")
        File(csvDir, "_default.config").writeText(sampleStream.bufferedReader().use { it.readText() })
        return ConfigLoader.loadAll(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))
    }

    // --- 6.1 Load Emuera-style config; verify all keys parsed -----------------

    @Test
    fun loadEmueraStyleConfigParsesAllKeys() {
        val layers = loadSampleAsSystem()

        // Japanese key names resolved (ウィンドウ幅 → WindowX), then overridden by English
        assertEquals(800, layers.system[ConfigKey.WindowX])
        assertEquals(600, layers.system[ConfigKey.WindowY])
        assertEquals(false, layers.system[ConfigKey.AutoSave])
        assertEquals("GRAPHICS", layers.system[ConfigKey.TextDrawingMode])
        assertEquals(60, layers.system[ConfigKey.FPS])
        assertEquals(5000, layers.system[ConfigKey.MaxLog])
        assertEquals(true, layers.system[ConfigKey.IgnoreCase])

        // Value containing a colon, split on first colon only
        assertEquals("C:\\tools\\editor.exe", layers.system[ConfigKey.TextEditor])

        // Trailing-backslash line continuation joined across lines
        assertEquals("hello world", layers.system[ConfigKey.ReplaceContinuationBR])

        // Merged view reflects the system layer over defaults
        assertEquals(800, layers.merged()[ConfigKey.WindowX])
        assertEquals(600, layers.merged()[ConfigKey.WindowY])
    }

    @Test
    fun invalidIntValueFallsBackToDefault() {
        val tmp = File(System.getProperty("java.io.tmpdir"), "erajvm-integration-invalid")
        tmp.mkdirs()
        val exeDir = File(tmp, "exe")
        val csvDir = File(tmp, "csv")
        csvDir.mkdirs()
        File(csvDir, "_default.config").writeText("WindowX:notanumber\n")
        val layers = ConfigLoader.loadAll(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        // Invalid value skipped → default applies
        assertNull(layers.system[ConfigKey.WindowX])
        assertEquals(760, layers.merged()[ConfigKey.WindowX])
    }

    // --- 6.2 Game config override precedence (end-to-end through Config) -----

    @Test
    fun gameConfigOverridesInstallOverridesSystemOverridesDefaults() {
        val tmp = File(System.getProperty("java.io.tmpdir"), "erajvm-integration-precedence")
        tmp.mkdirs()
        val exeDir = File(tmp, "exe")
        val csvDir = File(tmp, "csv")
        exeDir.mkdirs()
        csvDir.mkdirs()

        File(csvDir, "_default.config").writeText("WindowX:760\nWindowY:480\nFPS:5\n")
        File(exeDir, "emuera.config").writeText("WindowX:1280\nFPS:30\n")
        File(csvDir, "_fixed.config").writeText("WindowX:1920\n")

        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))

        // Defaults → system → install → game: game wins for WindowX
        assertEquals(1920, config.getInt(ConfigKey.WindowX))
        // WindowY only set in system layer
        assertEquals(480, config.getInt(ConfigKey.WindowY))
        // FPS overridden by install layer
        assertEquals(30, config.getInt(ConfigKey.FPS))
        // Unset keys fall back to defaults (SkipFrame default is 3)
        assertEquals(3, config.getInt(ConfigKey.SkipFrame))
    }

    // --- 6.4 Snapshot contains correct keys for save format ------------------

    @Test
    fun snapshotKeysMatchRegistryExactly() {
        val tmp = File(System.getProperty("java.io.tmpdir"), "erajvm-integration-snapshot")
        tmp.mkdirs()
        val config = Config.load(ConfigLoaderParams(
            exedir = File(tmp, "exe"), csvdir = File(tmp, "csv")
        ))

        val snap = config.snapshot()

        // Exactly the registered keys, none missing, none extra
        assertEquals(ConfigKeyRegistry.size, snap.size)
        assertEquals(ConfigKeyRegistry.all.map { it.code }.toSet(), snap.keys.toSet())

        // Every value is non-null and type-consistent with its metadata
        for (meta in ConfigKeyRegistry.all) {
            val value = snap[meta.code]
            assertNotNull(value, "snapshot missing value for ${meta.code.name}")
            when (meta.type) {
                ConfigType.BOOL -> assertTrue(value is Boolean,
                    "${meta.code.name} expected Boolean, got ${value.javaClass.simpleName}")
                ConfigType.INT -> assertTrue(value is Int || value is Long,
                    "${meta.code.name} expected Int/Long, got ${value.javaClass.simpleName}")
                ConfigType.STR, ConfigType.PATH -> {
                    // Some STR defaults (StainDefault, ExpLvDef, ...) are lists.
                    assertTrue(value is String || value is List<*>,
                        "${meta.code.name} expected String/List, got ${value.javaClass.simpleName}")
                }
                ConfigType.ENUM -> {
                    assertTrue(value is String, "${meta.code.name} expected String, got ${value.javaClass.simpleName}")
                    meta.enumValues?.let { assertTrue(value in it,
                        "${meta.code.name} value '$value' not in ${it}") }
                }
            }
        }
    }

    @Test
    fun snapshotReflectsOverridesForSaveFormat() {
        val tmp = File(System.getProperty("java.io.tmpdir"), "erajvm-integration-snapshot-over")
        tmp.mkdirs()
        val exeDir = File(tmp, "exe")
        val csvDir = File(tmp, "csv")
        exeDir.mkdirs()
        csvDir.mkdirs()
        File(exeDir, "emuera.config").writeText("WindowX:1920\nAutoSave:false\n")

        val config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))
        val snap = config.snapshot()

        // Save file should capture overridden values, not defaults
        assertEquals(1920, snap[ConfigKey.WindowX])
        assertEquals(false, snap[ConfigKey.AutoSave])
        // Unchanged keys still present at their defaults
        assertEquals(480, snap[ConfigKey.WindowY])
    }
}
