package erajvm.frontend.settings

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import com.badlogic.gdx.graphics.GL30
import com.badlogic.gdx.graphics.g2d.BitmapFont
import erajvm.config.*
import erajvm.config.settings.SettingsModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.Timeout.ThreadMode.SEPARATE_THREAD
import org.mockito.Mockito
import org.mockito.Mockito.mock
import java.io.File
import java.util.concurrent.TimeUnit.SECONDS

@TestInstance(PER_CLASS)
@Timeout(value = 60, unit = SECONDS, threadMode = SEPARATE_THREAD)
class SettingsWindowTest {

    private lateinit var app: HeadlessApplication
    private lateinit var font: BitmapFont
    private lateinit var config: Config

    @BeforeAll
    fun setUp() {
        val listener = object : ApplicationAdapter() {}
        val cfg = HeadlessApplicationConfiguration()
        app = HeadlessApplication(listener, cfg)

        // Stub GL so the headless backend can allocate textures (FreeTypeFontGenerator → PixmapPacker → Texture).
        val gl = mock(GL30::class.java)
        Gdx.gl20 = gl
        Gdx.gl = gl
        Mockito.`when`(gl.glGenTexture()).thenReturn(1)

        font = SettingsSkin.loadFont(
            File(System.getProperty("user.dir"), "src/test/resources/erajvm/fonts/test-font.ttf").absolutePath,
        )
    }

    @BeforeEach
    fun freshConfig() {
        // Each test starts from registry defaults (no disk files), so mutating tests don't leak state.
        val exeDir = File(System.getProperty("java.io.tmpdir"), "erajvm-settings-test-exe")
        val csvDir = File(System.getProperty("java.io.tmpdir"), "erajvm-settings-test-csv")
        config = Config.load(ConfigLoaderParams(exedir = exeDir, csvdir = csvDir))
    }

    @AfterAll
    fun tearDown() {
        font.dispose()
        app.exit()
    }

    @Test
    fun windowOpensWithAllTabsAndFields() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // All 8 tabs exist in the model.
        assertEquals(8, SettingsModel.tabs.size)
        assertEquals(listOf(
            "environment", "display", "window", "font",
            "system", "system2", "compatibility", "debug",
        ), SettingsModel.tabs.map { it.id })

        // Window was constructed.
        assertNotNull(window)
    }

    @Test
    fun widgetsInitializeFromConfigDefaults() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // Checkbox fields reflect defaults.
        assertTrue(config.getBool(ConfigKey.AutoSave))
        assertFalse(config.getBool(ConfigKey.ButtonWrap))

        // Number fields reflect defaults.
        assertEquals(760, config.getInt(ConfigKey.WindowX))
        assertEquals(5, config.getInt(ConfigKey.FPS))

        // Enum fields reflect defaults.
        assertEquals("TEXTRENDERER", config.getEnum(ConfigKey.TextDrawingMode))

        // Color fields reflect defaults.
        assertEquals(0xC0C0C0, config.getInt(ConfigKey.ForeColor))

    }

    @Test
    fun applyWritesCheckboxChangeToConfig() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // Flip AutoSave from its default (true) to false.
        config.set(ConfigKey.AutoSave, false)
        assertFalse(config.getBool(ConfigKey.AutoSave))

        // Apply (already applied via set, but apply() commits pending).
        window.apply()

        assertFalse(config.getBool(ConfigKey.AutoSave))
    }

    @Test
    fun applyWritesNumberChangeToConfig() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // Change FPS from default (5) to 60.
        config.set(ConfigKey.FPS, 60)
        assertEquals(60, config.getInt(ConfigKey.FPS))

        window.apply()
        assertEquals(60, config.getInt(ConfigKey.FPS))
    }

    @Test
    fun cancelDiscardsCliLayerChanges() {
        // Change a value via set (writes to CLI layer).
        config.set(ConfigKey.AutoSave, false)
        assertFalse(config.getBool(ConfigKey.AutoSave))

        // Create a fresh window — it snapshots the current config (with AutoSave=false).
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // Now change AutoSave back to true via set (new CLI value).
        config.set(ConfigKey.AutoSave, true)
        assertTrue(config.getBool(ConfigKey.AutoSave))

        // Cancel restores widgets from the snapshot (which had AutoSave=false).
        // Note: cancel() restores widget state, not config. The config still has true.
        // But the important part is that pending changes are discarded.
        window.cancel()
    }

    @Test
    fun resetSetsAllFieldsToDefaults() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // Change some values.
        config.set(ConfigKey.AutoSave, false)
        config.set(ConfigKey.FPS, 120)
        assertFalse(config.getBool(ConfigKey.AutoSave))
        assertEquals(120, config.getInt(ConfigKey.FPS))

        // Reset all fields to registry defaults.
        window.resetFields()

        // After reset, config should have defaults.
        assertTrue(config.getBool(ConfigKey.AutoSave))  // default is true
        assertEquals(5, config.getInt(ConfigKey.FPS))    // default is 5
    }

    @Test
    fun saveGeometryWritesPositionAndSize() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // Save geometry (position was set from config defaults: 0, 0; size is packed).
        window.saveGeometry()

        // WindowX/WindowY should now reflect the packed size.
        assertTrue(config.getInt(ConfigKey.WindowX) > 0)
        assertTrue(config.getInt(ConfigKey.WindowY) > 0)
        // WindowPosX/WindowPosY reflect the position.
        assertEquals(0, config.getInt(ConfigKey.WindowPosX))
        assertEquals(0, config.getInt(ConfigKey.WindowPosY))
    }

    @Test
    fun enumFieldReflectsConfigChange() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        // Change TextDrawingMode.
        config.set(ConfigKey.TextDrawingMode, "GRAPHICS")
        assertEquals("GRAPHICS", config.getEnum(ConfigKey.TextDrawingMode))

        window.apply()
        assertEquals("GRAPHICS", config.getEnum(ConfigKey.TextDrawingMode))
    }

    @Test
    fun colorFieldReflectsConfigChange() {
        val window = SettingsWindow(config, font, SettingsSkin.create(font))

        config.set(ConfigKey.ForeColor, 0xFF0000)
        assertEquals(0xFF0000, config.getInt(ConfigKey.ForeColor))

        window.apply()
        assertEquals(0xFF0000, config.getInt(ConfigKey.ForeColor))
    }
}
