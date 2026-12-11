package erajvm.frontend

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.Input.Keys
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import erajvm.config.Config
import erajvm.config.ConfigKey
import erajvm.config.ConfigObserver
import erajvm.frontend.console.ConsoleBuffer
import erajvm.frontend.console.ConsoleBufferWriter
import erajvm.frontend.saveload.SaveLoadMenu
import erajvm.gameflow.GameFlowManager
import erajvm.vm.SaveFormat
import erajvm.gameflow.GameState
import erajvm.gameflow.LoadBegin
import erajvm.gameflow.SaveBegin
import erajvm.vm.ConsoleOutput
import erajvm.vm.EraTextSave
import erajvm.vm.InputProvider
import erajvm.vm.SaveRead
import erajvm.vm.SaveWrite
import erajvm.vm.SystemProc
import erajvm.vm.Vm
import java.io.File

/**
 * EraJVM's libGDX entry point: an [ApplicationAdapter] owning the window, render
 * loop and shared render resources.
 *
 * Mirrors Emuera's `Program.cs` main entry point plus `EmueraConsole` lifecycle.
 * The desktop application is launched from `main`; tests drive `create`/`render`
 * /`resize`/`dispose` directly against a headless backend.
 *
 * A [`RenderContext`] may be injected for testing (e.g. with a mocked
 * `SpriteBatch` so no native buffer allocation is required headlessly).
 */
class EraJvmApplication(private val renderContextOverride: RenderContext? = null) : ApplicationAdapter() {

    private val config: Config by lazy { Config.load() }

    /** Render resources; initialized in [create], disposed in [dispose]. */
    internal var renderContext: RenderContext? = null

    /** The scrollback console buffer — VM PRINT / HTML_PRINT / PRINTBUTTON
     *  output lands here via [consoleOutput]. */
    internal val consoleBuffer = ConsoleBuffer()

    /** Console output seam wired to [consoleBuffer]; pass to [Vm] construction. */
    internal val consoleOutput: ConsoleOutput = ConsoleBufferWriter(consoleBuffer)

    /** VM input seam wired to [InputManager]; pass to [Vm] construction. */
    internal val inputProvider: InputProvider = FrontendInputProvider(InputManager())

    /** Where save slot files (SAVE00.sav, SAVE01.sav, …) live. */
    internal val saveDir: File = File(System.getProperty("user.home"), ".erajvm/saves")

    /** Save write seam using Emuera's text save format — byte-compatible with Emuera. */
    internal val vmSave: SaveWrite = EraTextSave(saveDir)

    /** Save read seam using Emuera's text save format — byte-compatible with Emuera. */
    internal val vmLoad: SaveRead = EraTextSave(saveDir)

    /** System procedure layer (SAVEGAME / LOADGAME menus), built over this app's Vm seams. */
    internal val systemProc by lazy {
        SystemProc(createVm(), saveDir)
    }

    /** Save/load dialogs wired to [systemProc]. */
    internal val saveLoadDialog by lazy {
        SaveLoadDialog(systemProc)
    }

    /** Game flow state machine: holds StateMachine, BeginHandlers, drives state transitions. */
    internal val gameFlow = GameFlowManager(createVm()).apply {
        transitionTable[GameState.NORMAL] = setOf(GameState.SAVE, GameState.LOAD)
        transitionTable[GameState.SAVE] = setOf(GameState.NORMAL)
        transitionTable[GameState.LOAD] = setOf(GameState.NORMAL)
        registerBeginHandler(GameState.SAVE, SaveBegin())
        registerBeginHandler(GameState.LOAD, LoadBegin())
    }

    /** Stage for the save/load menu overlay (created lazily to avoid native allocation headlessly). */
    internal val menuStage by lazy { Stage() }

    /** Bitmap font used by the save/load menu. */
    internal val menuFont by lazy { BitmapFont() }

    /** Builds a minimal Scene2D skin for the save/load menu (no texture atlas required). */
    private fun createMenuSkin(font: BitmapFont): Skin {
        val skin = Skin()
        val white = SolidColorDrawable(Color.WHITE)
        val gray = SolidColorDrawable(Color.GRAY)
        val lightGray = SolidColorDrawable(Color.LIGHT_GRAY)
        val black = SolidColorDrawable(Color.BLACK)

        val labelStyle = Label.LabelStyle()
        labelStyle.font = font
        labelStyle.fontColor = Color.WHITE
        skin.add("default", labelStyle)

        val buttonStyle = TextButton.TextButtonStyle()
        buttonStyle.up = lightGray
        buttonStyle.down = gray
        buttonStyle.font = font
        buttonStyle.fontColor = Color.BLACK
        skin.add("default", buttonStyle)

        return skin
    }

    /** Save menu UI — shown when game state is [GameState.SAVE]. */
    internal val saveMenu by lazy {
        SaveLoadMenu(
            systemProc,
            SaveFormat(saveDir),
            SaveLoadMenu.Mode.SAVE,
            createMenuSkin(menuFont),
            menuFont,
            { slot -> gameFlow.transition(GameState.NORMAL) },
            { gameFlow.transition(GameState.NORMAL) },
        ).also { menuStage.addActor(it) }
    }

    /** Load menu UI — shown when game state is [GameState.LOAD]. */
    internal val loadMenu by lazy {
        SaveLoadMenu(
            systemProc,
            SaveFormat(saveDir),
            SaveLoadMenu.Mode.LOAD,
            createMenuSkin(menuFont),
            menuFont,
            { slot -> gameFlow.transition(GameState.NORMAL) },
            { gameFlow.transition(GameState.NORMAL) },
        ).also { menuStage.addActor(it) }
    }

    /** Builds a [Vm] wired to all frontend seams (console, input, save/load). */
    internal fun createVm(): Vm = Vm(
        console = consoleOutput,
        save = vmSave,
        load = vmLoad,
        input = inputProvider,
    )

    private var windowWidth: Int = 760
    private var windowHeight: Int = 480

    override fun create() {
        windowWidth = config.getInt(ConfigKey.WindowX).coerceIn(320, 1920)
        windowHeight = config.getInt(ConfigKey.WindowY).coerceIn(240, 1080)

        renderContext = renderContextOverride ?: RenderContext(windowWidth, windowHeight)

        // React to runtime config changes (font size, window size, colors).
        config.addObserver(object : ConfigObserver {
            override fun onConfigChanged(key: ConfigKey, oldValue: Any?, newValue: Any?) {
                when (key) {
                    ConfigKey.FontSize -> {
                        // Font is recreated by FontManager on next render pass.
                    }
                    ConfigKey.WindowX, ConfigKey.WindowY -> {
                        windowWidth = config.getInt(ConfigKey.WindowX).coerceIn(320, 1920)
                        windowHeight = config.getInt(ConfigKey.WindowY).coerceIn(240, 1080)
                        renderContext?.resize(windowWidth, windowHeight)
                        Gdx.graphics.setWindowedMode(windowWidth, windowHeight)
                    }
                    ConfigKey.ForeColor, ConfigKey.BackColor -> {
                        // Apply the configured clear color each frame.
                        val fore = config.getInt(ConfigKey.ForeColor)
                        val back = config.getInt(ConfigKey.BackColor)
                        val r = ((fore shr 16) and 0xFF) / 255f
                        val g = ((fore shr 8) and 0xFF) / 255f
                        val b = (fore and 0xFF) / 255f
                        Gdx.gl.glClearColor(r, g, b, 1f)
                    }
                    else -> { /* no-op for unrelated keys */ }
                }
            }
        })

        Gdx.gl.glClearColor(0f, 0f, 0f, 1f)

        // Receive input events for quick save/load and menu navigation.
        // Guarded: headless test environments may not provide Gdx.input.
        try {
            Gdx.input.inputProcessor = inputAdapter
        } catch (_: Exception) {
            // Input unavailable — quick save/load and menu keys won't work here.
        }
    }

    /** Handles quick save/load hotkeys and save/load menu navigation. */
    private val inputAdapter = object : InputAdapter() {
        override fun keyDown(keycode: Int): Boolean {
            // Quick save (F5) / quick load (F9) to SAVE0 — available in any state.
            when (keycode) {
                Keys.F5 -> {
                    systemProc.saveGame(0, emptyArray())
                    return true
                }
                Keys.F9 -> {
                    systemProc.loadGame(0)
                    return true
                }
            }

            // Route menu navigation to the visible save/load menu.
            val menu = when (gameFlow.current) {
                GameState.SAVE -> saveMenu
                GameState.LOAD -> loadMenu
                else -> null
            }
            return menu != null && menu.keyDown(keycode)
        }
    }

    override fun render() {
        // Headless tests construct EraJvmApplication directly, so Gdx.graphics
        // may be null; default to zero delta then.
        val delta = try { Gdx.graphics?.deltaTime ?: 0f } catch (_: Exception) { 0f }

        // Advance the game loop: state machine, event scheduler, VM.
        gameFlow.update(delta)

        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        renderContext?.render()

        // Show the save/load menu overlay when in SAVE or LOAD state.
        val menu = when (gameFlow.current) {
            GameState.SAVE -> saveMenu
            GameState.LOAD -> loadMenu
            else -> null
        }
        if (menu != null) {
            menuStage.act(delta)
            menuStage.draw()
        }
    }

    override fun dispose() {
        renderContext?.dispose()
        renderContext = null
        try { menuStage.dispose() } catch (_: Exception) {}
        try { menuFont.dispose() } catch (_: Exception) {}
    }

    companion object {
        @JvmStatic
        fun main(args: Array<String>) {
            val cfg = Lwjgl3ApplicationConfiguration().apply {
                setTitle("EraJVM")
                setWindowedMode(760, 480)
                setResizable(true)
                useVsync(true)
            }
            Lwjgl3Application(EraJvmApplication(), cfg)
        }
    }
}

/** A trivial [Drawable] that renders nothing — widgets are functional but invisible until themed assets exist. */
private class SolidColorDrawable(private val color: Color) : Drawable {
    override fun draw(batch: com.badlogic.gdx.graphics.g2d.Batch, x: Float, y: Float, width: Float, height: Float) {}
    override fun getLeftWidth(): Float = 0f
    override fun setLeftWidth(leftWidth: Float) {}
    override fun getRightWidth(): Float = 0f
    override fun setRightWidth(rightWidth: Float) {}
    override fun getTopHeight(): Float = 0f
    override fun setTopHeight(topHeight: Float) {}
    override fun getBottomHeight(): Float = 0f
    override fun setBottomHeight(bottomHeight: Float) {}
    override fun getMinWidth(): Float = 0f
    override fun setMinWidth(minWidth: Float) {}
    override fun getMinHeight(): Float = 0f
    override fun setMinHeight(minHeight: Float) {}
}
