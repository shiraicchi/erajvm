package erajvm.gameflow

/**
 * EraJVM's game states, mirroring Emuera.EM's `Process.State.cs`
 * [`SystemStateCode`](references/emuera-em/Emuera/Runtime/Script/Process.State.cs).
 *
 * Ordinals match Emuera's `SystemStateCode` values where they exist, so
 * saves and scripts that reference state numbers stay compatible.
 * States without a direct Emuera equivalent (STATUS, ITEM, MAP, CONFIG,
 * QUIT, GAMEOVER, END) are assigned ordinals in the gap between SHOP
 * (0x50) and SAVE (0x100).
 */
enum class GameState(val code: Int) {
    /** Initial state; title screen. */
    TITLE(0),             // Title_Begin
    /** First input wait after title. */
    OPENNING(1),          // Openning
    /** BEGIN TRAIN entered. */
    TRAIN(0x10),          // Train_Begin
    /** BEGIN AFTERTRAIN entered. */
    AFTER_TRAIN(0x20),    // AfterTrain_Begin
    /** BEGIN ABLUP entered. */
    ABLUP(0x30),          // Ablup_Begin
    /** BEGIN TURNEND entered. */
    TURNEND(0x40),        // Turnend_Begin
    /** BEGIN SHOP entered. */
    SHOP(0x50),           // Shop_Begin
    /** STATUS screen state (no Emuera ordinal; assigned). */
    STATUS(0x60),
    /** ITEM screen state (no Emuera ordinal; assigned). */
    ITEM(0x70),
    /** MAP screen state (no Emuera ordinal; assigned). */
    MAP(0x80),
    /** CONFIG screen state (no Emuera ordinal; assigned). */
    CONFIG(0x90),
    /** QUIT requested. */
    QUIT(0xA0),
    /** GAMEOVER state. */
    GAMEOVER(0xB0),
    /** END of game. */
    END(0xC0),
    /** SAVEGAME entered. */
    SAVE(0x100),          // SaveGame_Begin
    /** LOADGAME entered. */
    LOAD(0x110),          // LoadGame_Begin
    /** Default state when no BEGIN is active. */
    NORMAL(0xFFFF),       // Normal
}
