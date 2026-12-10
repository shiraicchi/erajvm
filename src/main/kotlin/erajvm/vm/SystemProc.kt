package erajvm.vm

import java.io.File

/**
 * The system procedure layer (task 7.4): SAVEGAME / LOADGAME.
 *
 * Mirrors Emuera's `Process.SystemProc.cs` / `Process.State.cs` — the game-flow
 * state machine that drives `BEGIN <state>`. EraJVM has no console frontend
 * yet, so the save/load menus are stubs: `saveGame`/`loadGame` perform the
 * underlying file I/O through the VM's `SaveWrite`/`SaveRead` seams, and a
 * later UI change wires them into the SAVEGAME / LOADGAME states.
 *
 * Save slots are `SAVE0.sav`, `SAVE1.sav`, … in the save directory.
 */
class SystemProc(
    /** The VM being driven — its SaveWrite/SaveRead seams back the slot files. */
    private val vm: Vm,
    /** Where save slot files live. */
    private val saveDir: File,
    /** Game metadata for save headers. */
    private val gameBase: GameBase = GameBase(),
) {
    fun slotFileName(slot: Int): String = "SAVE${slot.toString().padStart(2, '0')}.sav"

    /** Whether slot [slot] holds a readable save file. */
    fun checkSave(slot: Int): Boolean = File(saveDir, slotFileName(slot)).exists()

    /** SAVEGAME: persist the given values to slot [slot]. */
    fun saveGame(slot: Int, values: Array<Any>): Boolean {
        try {
            vm.save.save(slotFileName(slot), values)
            return true
        } catch (_: Exception) {
            return false
        }
    }

    /** LOADGAME: read the values from slot [slot], or null when none exists. */
    fun loadGame(slot: Int): Array<Any>? = vm.load.load(slotFileName(slot))

    /** DELETE: remove slot [slot]'s save file. */
    fun deleteSave(slot: Int) {
        File(saveDir, slotFileName(slot)).delete()
    }
}
