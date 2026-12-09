package erajvm.vm

/**
 * Game metadata loaded from `GAMEBASE.CSV` at startup (task 3.8), mirroring
 * Emuera's `GameBase` (`Script/Data/GameBase.cs`).
 *
 * `GAMEBASE.CSV` is optional — when absent, all fields keep their defaults,
 * exactly as Emuera treats a missing file as "no gamebase".
 *
 * `AUTHER` keeps Emuera's original misspelling: games read it by name, so
 * renaming it would break them.
 */
data class GameBase(
    /** The game's unique code (GAMEBASE_CODE / `コード`). */
    val code: Long = 0,
    /** The game's version (GAMEBASE_VERSION / `バージョン`). */
    val version: String = "",
    /** Whether the version was explicitly set in GAMEBASE.CSV. */
    val versionDefined: Boolean = false,
    /** The minimum compatible Emuera version (`バージョン違い認める`). */
    val compatibleMinVersion: Long = -1,
    /** The required Emuera version string (`動作に必要なEmueraのバージョン`). */
    val compatibleEmueraVer: String = "0.000.0.0",
    /** The default starting character (`最初からいるキャラ`). */
    val defaultCharacter: Long = -1,
    /** The default no-item value (`アイテムなし`). */
    val defaultNoItem: Long = 0,
    /** The game's title (`タイトル`). */
    val title: String = "",
    /** The game's author (`作者`, GAMEBASE_AUTHER keeping Emuera's misspelling). */
    val author: String = "",
    /** The production year (`製作年`). */
    val year: String = "",
    /** Additional information (`追加情報`). */
    val detail: String = "",
    /** The window title (`ウィンドウタイトル`). */
    val windowTitle: String = "",
    /** The update check URL (`バージョン情報URL`). */
    val updateCheckUrl: String = "",
    /** The version name (`バージョン名`). */
    val versionName: String = "",
)
