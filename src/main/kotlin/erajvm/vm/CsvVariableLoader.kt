package erajvm.vm

import erajvm.parser.csvloader.CsvNameTables
import erajvm.parser.csvloader.loadNameTables
import java.io.File
import java.nio.file.Paths

/**
 * Loads `VariableSize.CSV` and `GAMEBASE.CSV` at startup (task 3.8), mirroring
 * Emuera's `ConstantData.loadVariableSizeData` and `GameBase.LoadGameBaseCsv`.
 *
 * Both files are optional: a missing file leaves the defaults untouched, exactly
 * as Emuera treats a missing GAMEBASE.CSV as "no gamebase".
 *
 * Variable names in `VariableSize.CSV` are Emuera's own (the `VariableCode`
 * enum names), looked up through [VariableRef.nameToCode]. A row naming a
 * non-array or CALC variable is skipped — Emuera warns, but EraJVM keeps the
 * loader silent so a game's CSV can list variables it doesn't use.
 */

/** Applies `VariableSize.CSV` size overrides to [sizes] and [characterSizes]. */
fun loadVariableSizeCsv(
    path: String,
    sizes: VariableSizes = VariableSizes.defaults(),
    characterSizes: CharacterArraySizes = CharacterArraySizes.defaults(),
): Pair<VariableSizes, CharacterArraySizes> {
    val file = File(path)
    if (!file.exists()) return Pair(sizes, characterSizes)

    file.bufferedReader().use { reader ->
        reader.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith(";")) return@forEach

            val tokens = trimmed.split(",")
            if (tokens.size < 2) return@forEach

            val name = tokens[0].trim()
            val code = nameToCode[name] ?: return@forEach

            // Only 1D/2D/3D array variables can be resized; scalars and CALC
            // variables (RAND, CHARANUM, GAMEBASE_*, __LINE__, …) cannot.
            if (!code.isArray1D && !code.isArray2D && !code.isArray3D) return@forEach
            if (code.isCalc) return@forEach

            val length = tokens[1].trim().toIntOrNull() ?: return@forEach

            when {
                code.isArray1D -> {
                    val size = when {
                        length < 0 -> if ((code.code and CAN_FORBID) != 0) 0 else return@forEach
                        length == 0 -> return@forEach
                        else -> length
                    }
                    if (code.isCharacterData) {
                        characterSizes.intArrayLengths[code.index] = size
                    } else if (code.isString) {
                        // CSV NAME arrays (ABLNAME…MONEYNAME) carry UNCHANGEABLE+CONSTANT;
                        // regular string arrays (STR, TSTR, …) do not.
                        if ((code.code and (UNCHANGEABLE or CONSTANT)) == (UNCHANGEABLE or CONSTANT)) {
                            sizes.csvStrArray[code.index] = size
                        } else {
                            sizes.strArray[code.index] = size
                        }
                    } else {
                        sizes.intArray[code.index] = size
                    }
                }
                code.isArray2D -> {
                    if (tokens.size < 3) return@forEach
                    val columns = tokens[2].trim().toIntOrNull() ?: return@forEach
                    val packed = VariableSizes.packed2D(length, columns)
                    if (code.isCharacterData) {
                        characterSizes.intArray2DLengths[code.index] = packed
                    } else {
                        sizes.intArray2D[code.index] = packed
                    }
                }
                code.isArray3D -> {
                    if (tokens.size < 4) return@forEach
                    val b = tokens[2].trim().toIntOrNull() ?: return@forEach
                    val c = tokens[3].trim().toIntOrNull() ?: return@forEach
                    val packed = VariableSizes.packed3D(length, b, c)
                    sizes.intArray3D[code.index] = packed
                }
            }
        }
    }

    return Pair(sizes, characterSizes)
}

/** Loads `GAMEBASE.CSV` into a [GameBase]. Missing file → all defaults. */
fun loadGameBaseCsv(path: String): GameBase {
    val file = File(path)
    if (!file.exists()) return GameBase()

    var result = GameBase()
    file.bufferedReader().use { reader ->
        reader.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach

            val tokens = trimmed.split(",", limit = 2)
            if (tokens.size < 2) return@forEach

            val key = tokens[0].trim()
            val value = tokens[1].trim()

            result = when (key) {
                "コード" -> result.copy(code = value.toLongOrNull() ?: 0L)
                "バージョン" -> {
                    val parsed = value.toLongOrNull()
                    result.copy(version = value, versionDefined = parsed != null)
                }
                "バージョン違い認める" -> result.copy(compatibleMinVersion = value.toLongOrNull() ?: -1L)
                "最初からいるキャラ" -> result.copy(defaultCharacter = value.toLongOrNull() ?: -1L)
                "アイテムなし" -> result.copy(defaultNoItem = value.toLongOrNull() ?: 0L)
                "タイトル" -> result.copy(title = value)
                "作者" -> result.copy(author = value)
                "製作年" -> result.copy(year = value)
                "追加情報" -> result.copy(detail = value)
                "ウィンドウタイトル" -> result.copy(windowTitle = value)
                "動作に必要なEmueraのバージョン" -> result.copy(compatibleEmueraVer = value)
                "バージョン情報URL" -> result.copy(updateCheckUrl = value)
                "バージョン名" -> result.copy(versionName = value)
                else -> result
            }
        }
    }

    return result
}

/** Loads CHARA.CSV, ITEM.CSV, SKILL.CSV name tables from [path]'s directory. */
fun loadCsvNameTables(path: String): CsvNameTables =
    loadNameTables(Paths.get(path))
