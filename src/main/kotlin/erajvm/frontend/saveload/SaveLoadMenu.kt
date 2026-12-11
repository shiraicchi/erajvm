package erajvm.frontend.saveload

import com.badlogic.gdx.Input.Keys
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.scenes.scene2d.utils.Drawable
import erajvm.vm.SaveFormat
import erajvm.vm.SaveMeta
import erajvm.vm.SystemProc
import java.io.File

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

/**
 * EraJVM's save/load menu: a libGDX Scene2D [Table] listing save slots with
 * their metadata and handling keyboard/mouse selection plus overwrite/load
 * confirmation.
 *
 * Mirrors Emuera's SAVEGAME / LOADGAME menus (`beginSaveGame` /
 * `beginLoadGame` in `Process.SystemProc.cs`): the slot list is shown, the
 * player picks a slot, and an overwrite confirmation is shown when saving to
 * an occupied slot.
 *
 * The menu is stateless with respect to rendering: the caller (`EraJvmApplication`)
 * decides when to show it (game state `SAVE` / `LOAD`) and drives [keyDown]
 * from its own input handler. Callbacks report the user's choice.
 *
 * @param systemProc save/load operations (checkSave, saveGame, loadGame, deleteSave)
 * @param saveFormat reads slot metadata ([SaveFormat.readMetadata])
 * @param mode `SAVE` or `LOAD`
 * @param skin Scene2D skin for Label, TextButton, Table styles
 * @param font shared bitmap font
 * @param onConfirm invoked with the chosen slot when the user confirms
 * @param onCancel invoked when the user backs out
 * @param slotCount number of slots to list (default 10, SAVE00–SAVE09)
 */
class SaveLoadMenu(
    private val systemProc: SystemProc,
    private val saveFormat: SaveFormat,
    private val mode: Mode,
    skin: Skin,
    private val font: BitmapFont,
    private val onConfirm: (slot: Int) -> Unit,
    private val onCancel: () -> Unit,
    private val slotCount: Int = 10,
) : Table(skin) {

    enum class Mode { SAVE, LOAD }

    private var selectedSlot = 0
    private var confirmSlot: Int? = null
    private val slotMetas = mutableMapOf<Int, SaveMeta?>()

    private val slotButtons = mutableListOf<TextButton>()
    private val metaLabels = mutableListOf<Label>()

    private val confirmTable = Table()
    private val confirmLabel = Label("", skin)
    private val confirmYes = TextButton("Yes", skin)
    private val confirmNo = TextButton("No", skin)

    init {
        pad(10f)
        defaults().space(4f)

        // Title.
        val titleLabel = Label(if (mode == Mode.SAVE) "SAVE GAME" else "LOAD GAME", skin)
        titleLabel.style.fontColor = Color.WHITE
        add(titleLabel).colspan(2).row()

        // Column headers.
        add(Label("No.", skin)).width(50f)
        add(Label("Save data", skin)).expandX().fillX()
        row()

        // Slot rows.
        for (i in 0 until slotCount) {
            val btn = TextButton("${i + 1}.", skin)
            btn.userObject = i
            btn.addListener(object : ClickListener() {
                override fun clicked(event: InputEvent, x: Float, y: Float) {
                    selectedSlot = i
                    refresh()
                }
            })
            add(btn).width(50f)

            val meta = Label("Empty", skin)
            metaLabels.add(meta)
            add(meta).expandX().fillX()
            row()

            slotButtons.add(btn)
        }

        row()

        // Button bar.
        val bar = Table()
        bar.defaults().space(8f)

        val action = TextButton(if (mode == Mode.SAVE) "Save" else "Load", skin)
        action.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                attemptConfirm(selectedSlot)
            }
        })
        bar.add(action)

        val del = TextButton("Delete", skin)
        del.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                systemProc.deleteSave(selectedSlot)
                refresh()
            }
        })
        bar.add(del)

        val back = TextButton("Back", skin)
        back.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                onCancel()
            }
        })
        bar.add(back)

        add(bar).colspan(2)

        // Confirmation overlay (hidden by default).
        confirmTable.setVisible(false)
        confirmLabel.style.fontColor = Color.WHITE
        confirmTable.defaults().space(8f)
        confirmTable.add(confirmLabel).colspan(2).padTop(8f).row()
        confirmTable.add(confirmYes).padRight(4f)
        confirmTable.add(confirmNo)
        confirmYes.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                confirmSlot?.let { slot ->
                    confirmSlot = null
                    confirmTable.setVisible(false)
                    doConfirm(slot)
                }
            }
        })
        confirmNo.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent, x: Float, y: Float) {
                confirmSlot = null
                confirmTable.setVisible(false)
            }
        })
        add(confirmTable).colspan(2)

        refresh()
    }

    /** Re-reads metadata for every slot and refreshes the displayed labels. */
    fun refresh() {
        for (i in 0 until slotCount) {
            slotMetas[i] = saveFormat.readMetadata(i)
            val hasSave = slotMetas[i] != null && systemProc.checkSave(i)
            metaLabels[i].setText(when {
                hasSave -> slotMetas[i]!!.comment.takeIf { it.isNotEmpty() } ?: "Save"
                else -> "Empty"
            })
            slotButtons[i].color = if (i == selectedSlot) Color.YELLOW else Color.WHITE
        }
    }

    /** Selects [slot] (0-based) and refreshes. */
    fun selectSlot(slot: Int) {
        selectedSlot = slot.coerceIn(0, slotCount - 1)
        refresh()
    }

    /** Returns the currently selected slot (0-based). */
    fun selectedSlot(): Int = selectedSlot

    /**
     * Handles a key press. Returns true when the key was consumed by the menu.
     * The caller should invoke this from its own `keyDown` when the menu is visible.
     */
    fun keyDown(keycode: Int): Boolean {
        if (confirmSlot != null) return true

        return when (keycode) {
            Keys.UP -> { selectSlot((selectedSlot - 1 + slotCount) % slotCount); true }
            Keys.DOWN -> { selectSlot((selectedSlot + 1) % slotCount); true }
            Keys.ENTER -> { attemptConfirm(selectedSlot); true }
            Keys.ESCAPE -> { onCancel(); true }
            else -> false
        }
    }

    private fun attemptConfirm(slot: Int) {
        val hasSave = slotMetas[slot] != null && systemProc.checkSave(slot)
        val needsConfirm = hasSave && (mode == Mode.SAVE || mode == Mode.LOAD)

        if (needsConfirm) {
            confirmSlot = slot
            confirmLabel.setText(when (mode) {
                Mode.SAVE -> "Overwrite slot ${slot + 1}?"
                Mode.LOAD -> "Load slot ${slot + 1}?"
            })
            confirmTable.setVisible(true)
        } else {
            doConfirm(slot)
        }
    }

    private fun doConfirm(slot: Int) {
        when (mode) {
            Mode.SAVE -> systemProc.saveGame(slot, emptyArray())
            Mode.LOAD -> systemProc.loadGame(slot) // values handled by caller
        }
        onConfirm(slot)
    }

    companion object {
        /** Slot file name for [slot], matching [SystemProc.slotFileName]. */
        fun slotFileName(slot: Int): String = "SAVE${"%02d".format(slot)}.sav"
    }
}
