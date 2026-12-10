package erajvm.vm

/**
 * One character's variables as scripts reach them (task 3.4), Emuera's
 * `CharacterData` plus the access its `Chara*VariableToken` classes give it
 * (`Script/Statements/Variable/VariableToken.cs`).
 *
 * EraJVM splits Emuera's one class in two: [CharacterData] owns the arrays and
 * their lengths (task 3.2), this owns the code-keyed access — the same split
 * Emuera makes between `CharacterData` and the tokens that read it.
 *
 * Everything is addressed by [VariableCode]: `BASE:0:1` is
 * `integers(VariableCode.BASE)[1]`, `NO` is [no]. Emuera has no bounds error
 * for a read past the end of an array (it indexes its own arrays, and a game's
 * VariableSize.csv is what keeps the length right), so reads clamp to the
 * declared length rather than throwing.
 */
class CharacterVariables(val data: CharacterData = CharacterData()) {

    /** Emuera's `CharaInt1DVariableToken`: the 1D integer array a code names. */
    fun integers(code: VariableCode): LongArray = data.dataIntegerArray[code.index]

    /** Emuera's `CharaStr1DVariableToken`: the 1D string array a code names. */
    fun strings(code: VariableCode): Array<String?> = data.dataStringArray[code.index]

    /** Emuera's `CharaInt2DVariableToken`: the 2D integer array a code names. */
    fun integers2D(code: VariableCode): Array<LongArray> = data.dataIntegerArray2D[code.index]

    /** How many elements [integers] holds for a code. */
    fun integerLength(code: VariableCode): Int = data.dataIntegerArray[code.index].size

    /** How many elements [strings] holds for a code. */
    fun stringLength(code: VariableCode): Int = data.dataStringArray[code.index].size

    /** `BASE:0:1` — a read of a 1D integer array, out-of-range reads as 0. */
    fun intAt(code: VariableCode, index: Int): Long =
        integers(code).getOrElse(index) { 0L }

    /** `BASE:0:1 = 10` — a write past the end fails, as an Emuera array would. */
    fun setInt(code: VariableCode, index: Int, value: Long) {
        val array = integers(code)
        if (index < 0 || index >= array.size) {
            throw VmException("${code.name}: index $index is outside 0..${array.size - 1}")
        }
        array[index] = value
    }

    /** `CSTR:0:1` — a read of a 1D string array, unset reads as empty. */
    fun stringAt(code: VariableCode, index: Int): String =
        strings(code).getOrNull(index) ?: ""

    /** `CSTR:0:1 = "x"` — a write past the end fails, as an Emuera array would. */
    fun setString(code: VariableCode, index: Int, value: String) {
        val array = strings(code)
        if (index < 0 || index >= array.size) {
            throw VmException("${code.name}: index $index is outside 0..${array.size - 1}")
        }
        array[index] = value
    }

    /** `NO:0` — the character's number, one of Emuera's scalar character ints. */
    var no: Long
        get() = data.dataInteger[VariableCode.NO.index]
        set(value) {
            data.dataInteger[VariableCode.NO.index] = value
        }

    /** `ISASSI:0` — whether this character is an assistant. */
    var isAssi: Long
        get() = data.dataInteger[VariableCode.ISASSI.index]
        set(value) {
            data.dataInteger[VariableCode.ISASSI.index] = value
        }

    /**
     * `NAME:0` — the character's name, as Emuera's `DataString[NAME]` holds it.
     * The store's map key is an internal identity for the same character, which
     * differs when two characters share a name.
     */
    var name: String?
        get() = data.dataString[VariableCode.NAME.index]
        set(value) {
            data.dataString[VariableCode.NAME.index] = value
        }

    /** `CALLNAME:0`. */
    var callName: String?
        get() = data.dataString[VariableCode.CALLNAME.index]
        set(value) {
            data.dataString[VariableCode.CALLNAME.index] = value
        }

    /** `NICKNAME:0`. */
    var nickname: String?
        get() = data.dataString[VariableCode.NICKNAME.index]
        set(value) {
            data.dataString[VariableCode.NICKNAME.index] = value
        }

    /** `MASTERNAME:0`. */
    var masterName: String?
        get() = data.dataString[VariableCode.MASTERNAME.index]
        set(value) {
            data.dataString[VariableCode.MASTERNAME.index] = value
        }
}