package erajvm.frontend

import erajvm.vm.SystemProc

/**
 * Frontend save/load dialogs wired to [SystemProc].
 *
 * Mirrors Emuera's SAVEGAME / LOADGAME menus
 * (`references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs`):
 * `beginSaveGame` / `beginLoadGame` print the slot list and wait for input,
 * then `saveGameWaitInput` / `loadGameWaitInput` act on the chosen slot.
 *
 * These are stubs: the actual Scene2D UI (slot list, overwrite confirm,
 * "[100] 戻る" cancel) is a later change. The methods here expose the
 * SystemProc seam so the VM-driven game flow can call them.
 */
class SaveLoadDialog(private val systemProc: SystemProc) {

    /** Called when the VM executes SAVEGAME: lists slots and awaits a choice. */
    fun beginSaveGame(): Boolean = true // placeholder — UI shows slot list

    /** Called when the VM executes LOADGAME: lists slots and awaits a choice. */
    fun beginLoadGame(): Boolean = true // placeholder — UI shows slot list

    /** Saves to [slot] via SystemProc. Returns true on success. */
    fun save(slot: Int): Boolean = systemProc.saveGame(slot, emptyArray())

    /** Loads from [slot] via SystemProc. Returns the saved values, or null. */
    fun load(slot: Int): Array<Any>? = systemProc.loadGame(slot)

    /** Whether [slot] holds a save file. */
    fun hasSave(slot: Int): Boolean = systemProc.checkSave(slot)

    /** Deletes [slot]'s save file. */
    fun delete(slot: Int) {
        systemProc.deleteSave(slot)
    }
}
