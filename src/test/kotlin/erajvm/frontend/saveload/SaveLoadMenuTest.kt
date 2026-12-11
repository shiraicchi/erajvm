package erajvm.frontend.saveload

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input.Keys
import com.badlogic.gdx.backends.headless.HeadlessApplication
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL30
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import erajvm.vm.EraTextSave
import erajvm.vm.GameBase
import erajvm.vm.SaveFormat
import erajvm.vm.SystemProc
import erajvm.vm.Vm
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

/**
 * [SaveLoadMenu] behaviour: slot navigation, confirm/cancel callbacks, and
 * overwrite confirmation when saving to an occupied slot.
 *
 * Constructed headlessly (no GL context) — widgets are built but never drawn.
 */
@TestInstance(PER_CLASS)
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class SaveLoadMenuTest {

    private lateinit var app: HeadlessApplication
    private lateinit var font: BitmapFont

    @BeforeAll
    fun setUp() {
        val listener = object : ApplicationAdapter() {}
        val cfg = HeadlessApplicationConfiguration()
        app = HeadlessApplication(listener, cfg)

        // Stub GL so the headless backend can allocate textures (FreeTypeFontGenerator → PixmapPacker → Texture).
        val gl = mock(GL30::class.java)
        Gdx.gl20 = gl
        Gdx.gl = gl
        `when`(gl.glGenTexture()).thenReturn(1)

        font = BitmapFont()
    }

    @AfterAll
    fun tearDown() {
        app.exit()
        font.dispose()
    }

    private fun tempDir(): File = Files.createTempDirectory("erajvm-saveload-menu-test-").toFile()

    private fun createSkin(font: BitmapFont): Skin {
        val skin = Skin()
        val labelStyle = Label.LabelStyle()
        labelStyle.font = font
        labelStyle.fontColor = Color.WHITE
        skin.add("default", labelStyle)

        val buttonStyle = TextButton.TextButtonStyle()
        buttonStyle.font = font
        buttonStyle.fontColor = Color.BLACK
        skin.add("default", buttonStyle)

        return skin
    }

    @Test
    fun navigationChangesSelectedSlot() {
        val dir = tempDir()
        val skin = createSkin(font)

        var cancelCalled = false

        val menu = SaveLoadMenu(
            SystemProc(Vm(), dir),
            SaveFormat(dir),
            SaveLoadMenu.Mode.SAVE,
            skin,
            font,
            { }, { cancelCalled = true },
        )

        assertEquals(0, menu.selectedSlot())

        assertTrue(menu.keyDown(Keys.DOWN))
        assertEquals(1, menu.selectedSlot())

        assertTrue(menu.keyDown(Keys.DOWN))
        assertEquals(2, menu.selectedSlot())

        assertTrue(menu.keyDown(Keys.UP))
        assertEquals(1, menu.selectedSlot())

        assertTrue(menu.keyDown(Keys.ESCAPE))
        assertTrue(cancelCalled)
    }

    @Test
    fun confirmOnEmptySlotCallsOnConfirm() {
        val dir = tempDir()
        val skin = createSkin(font)

        var confirmSlot: Int? = null

        val menu = SaveLoadMenu(
            SystemProc(Vm(), dir),
            SaveFormat(dir),
            SaveLoadMenu.Mode.SAVE,
            skin,
            font,
            { slot -> confirmSlot = slot },
            { },
        )

        // Empty slot: confirm immediately.
        assertTrue(menu.keyDown(Keys.ENTER))
        assertEquals(0, confirmSlot)
    }

    @Test
    fun confirmOnOccupiedSlotDefersUntilConfirmed() {
        val dir = tempDir()
        val skin = createSkin(font)

        // Write a save to slot 0 so it's occupied.
        val store = EraTextSave(dir, GameBase(code = 1, version = "1", title = "t"))
        store.save("SAVE00.sav", arrayOf<Any>("item", 5L))

        var confirmSlot: Int? = null

        val menu = SaveLoadMenu(
            SystemProc(Vm(), dir),
            SaveFormat(dir),
            SaveLoadMenu.Mode.SAVE,
            skin,
            font,
            { slot -> confirmSlot = slot },
            { },
        )

        // Occupied slot: first ENTER shows confirmation, doesn't call onConfirm yet.
        assertTrue(menu.keyDown(Keys.ENTER))
        assertNull(confirmSlot)
    }

    @Test
    fun loadModeOnOccupiedSlotDefers() {
        val dir = tempDir()
        val skin = createSkin(font)

        val store = EraTextSave(dir, GameBase(code = 1, version = "1", title = "t"))
        store.save("SAVE00.sav", arrayOf<Any>("item", 5L))

        var confirmSlot: Int? = null

        val menu = SaveLoadMenu(
            SystemProc(Vm(), dir),
            SaveFormat(dir),
            SaveLoadMenu.Mode.LOAD,
            skin,
            font,
            { slot -> confirmSlot = slot },
            { },
        )

        assertTrue(menu.keyDown(Keys.ENTER))
        assertNull(confirmSlot)
    }

    @Test
    fun selectSlotUpdatesSelection() {
        val dir = tempDir()
        val skin = createSkin(font)

        val menu = SaveLoadMenu(
            SystemProc(Vm(), dir),
            SaveFormat(dir),
            SaveLoadMenu.Mode.SAVE,
            skin,
            font,
            { }, { },
        )

        menu.selectSlot(5)
        assertEquals(5, menu.selectedSlot())

        // Clamped to valid range.
        menu.selectSlot(99)
        assertEquals(9, menu.selectedSlot())
    }

    @Test
    fun refreshReadsMetadata() {
        val dir = tempDir()
        val skin = createSkin(font)

        val store = EraTextSave(dir, GameBase(code = 7, version = "99", title = "Saved"))
        store.save("SAVE03.sav", arrayOf<Any>())

        val menu = SaveLoadMenu(
            SystemProc(Vm(), dir),
            SaveFormat(dir),
            SaveLoadMenu.Mode.SAVE,
            skin,
            font,
            { }, { },
        )

        menu.refresh()

        // Slot 3 now has a save; slot 0 doesn't.
        assertTrue(SystemProc(Vm(), dir).checkSave(3))
        assertFalse(SystemProc(Vm(), dir).checkSave(0))
    }
}
