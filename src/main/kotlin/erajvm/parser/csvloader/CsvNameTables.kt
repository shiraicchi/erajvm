package erajvm.parser.csvloader

import java.nio.file.Path

/**
 * Bidirectional name↔index tables loaded from era CSV files (`ConstantData`'s
 * `names`/`nameToIntDics`, `Script/Data/ConstantData.cs`).
 *
 * A table maps an index to its name (`ITEM[5]` → "Longsword") and a name back
 * to its index (`"Longsword"` → 5), which is what `CHARDATA`, `ITEMDATA` and
 * keyword→integer resolution need at runtime.
 *
 * Two file shapes are supported:
 * - Simple tables (`ITEM.CSV`, `SKILL.CSV`, `ABL.CSV`, …): each row is
 *   `index,name`.
 * - `CHARA.CSV` blocks: `NO,n` starts character `n`, and `NAME,名` registers
 *   that character's name under its number.
 */
class CsvNameTables {

    /** table → index → name. */
    private val indexToName = mutableMapOf<String, MutableMap<Int, String>>()
    /** table → name → index. */
    private val nameToIndex = mutableMapOf<String, MutableMap<String, Int>>()

    /** The tables that have been registered. */
    val tables: Set<String> get() = indexToName.keys

    /** Creates (or resets) an empty table. */
    fun registerTable(table: String) {
        indexToName[table] = HashMap()
        nameToIndex[table] = HashMap()
    }

    /**
     * Loads a simple `index,name` table from [path] under [table].
     *
     * Rows whose first field isn't a valid integer are skipped (headers such as
     * `NO,NAME` land here), as are rows with no name field.
     */
    fun loadSimpleTable(table: String, path: Path) {
        registerTable(table)
        val idxMap = indexToName[table]!!
        val nameMap = nameToIndex[table]!!
        CsvParser().parseFile(path).forEach { row ->
            if (row.size < 2) return@forEach
            val index = row[0].toIntOrNull() ?: return@forEach
            val name = row[1]
            if (name.isBlank()) return@forEach
            idxMap[index] = name
            nameMap[name] = index
        }
    }

    /**
     * Loads `CHARA.CSV`'s block format under table `"CHARA"`.
     *
     * `NO,n` (or `番号,n`) begins character `n`; `NAME,名` (or `名前,名`)
     * registers that name under `n`. Both directions are recorded.
     */
    fun loadCharaTable(path: Path) {
        val table = "CHARA"
        registerTable(table)
        val idxMap = indexToName[table]!!
        val nameMap = nameToIndex[table]!!
        var current: Int? = null
        CsvParser().parseFile(path).forEach { row ->
            if (row.isEmpty()) return@forEach
            val key = row[0].uppercase()
            when {
                key == "NO" || key == "番号" -> {
                    current = row.getOrNull(1)?.toIntOrNull()
                }
                (key == "NAME" || key == "名前") && current != null -> {
                    val name = row.getOrNull(1) ?: return@forEach
                    if (name.isBlank()) return@forEach
                    idxMap[current] = name
                    nameMap[name] = current
                }
            }
        }
    }

    /** `table[index]` — the name registered at [index], or null. */
    fun indexToName(table: String, index: Int): String? = indexToName[table]?.get(index)

    /** `name` → the index registered under [table], or null. */
    fun nameToIndex(table: String, name: String): Int? = nameToIndex[table]?.get(name)

    /** How many names [table] holds. */
    fun size(table: String): Int = indexToName[table]?.size ?: 0
}

/**
 * Loads the conventional CSV name tables from a game's `csv/` directory:
 * `CHARA.CSV`, `ITEM.CSV`, `SKILL.CSV` and any other `*NAME.CSV`-style simple
 * table the caller names. Returns the tables, ready for the VM to query.
 */
fun loadNameTables(csvDir: Path): CsvNameTables {
    val tables = CsvNameTables()
    val dir = csvDir.toFile()
    if (!dir.exists() || !dir.isDirectory) return tables

    // CHARA.CSV uses its own NO/NAME block format.
    val chara = dir.resolve("CHARA.CSV")
    if (chara.exists()) tables.loadCharaTable(chara.toPath())

    // Simple index,name tables.
    listOf("ITEM.CSV", "SKILL.CSV").forEach { fileName ->
        val file = dir.resolve(fileName)
        if (file.exists()) {
            val table = if (fileName.lowercase().endsWith(".csv")) fileName.dropLast(4) else fileName
            tables.loadSimpleTable(table, file.toPath())
        }
    }
    return tables
}
