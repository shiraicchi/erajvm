package erajvm.vm

/**
 * Reads and writes eraBasic variables through resolved [VariableRef]s (task 3.7).
 *
 * Mirrors Emuera's `VariableEvaluator`
 * (`Script/Statements/Variable/VariableEvaluator.cs`): it is the one place that
 * turns a resolved name into a read or write of the [VariableStore]'s storage,
 * applying Emuera's type rules (an integer variable cannot be read as a string
 * and vice versa) and bounds rules.
 *
 * Array indices arrive already evaluated as `Long`s: the expression parser
 * (parser-loader change) evaluates [VariableRef.indexStrings] and passes the
 * results here, so this class never parses index strings itself.
 *
 * Writes to read-only ([UNCHANGEABLE]) variables fail, as they do in Emuera;
 * reads past the end of an array return the type's default (`0` or `""`)
 * rather than throwing, matching EraJVM's choice for character data; writes
 * past the end fail, as Emuera's array access would.
 */
class VariableEvaluator(private val store: VariableStore = VariableStore()) {

    /** Reads [ref] as an integer; unset elements read as `0`. */
    fun getInt(ref: VariableRef, vararg indices: Long): Long {
        if (ref.scope != null) return scopedGetInt(ref, indices)
        if (ref.code == VariableCode.VAR || ref.code == VariableCode.VARS) return userGetInt(ref, indices)
        require(indices.size == ref.arity) {
            "${ref.code.name}: ${ref.arity} index${if (ref.arity == 1) "" else "es"} expected, ${indices.size} given"
        }
        if (ref.isString) {
            throw VmException("${ref.code.name}: expected an integer variable, but it is a string variable")
        }
        return when {
            ref.isCalc -> calcInt(ref)
            ref.code.isCharacterData -> charaGetInt(ref, indices)
            ref.code.isArray1D -> builtinGetInt1D(ref.code, indices[0])
            ref.code.isArray2D -> builtinGetInt2D(ref.code, indices[0], indices[1])
            ref.code.isArray3D -> builtinGetInt3D(ref.code, indices[0], indices[1], indices[2])
            else -> builtinGetInt1D(ref.code, 0L)
        }
    }

    /** Writes [value] to [ref] as an integer. */
    fun setInt(ref: VariableRef, value: Long, vararg indices: Long) {
        if (ref.scope != null) {
            scopedSetInt(ref, indices, value)
            return
        }
        if (ref.code == VariableCode.VAR || ref.code == VariableCode.VARS) {
            userSetInt(ref, indices, value)
            return
        }
        require(indices.size == ref.arity) {
            "${ref.code.name}: ${ref.arity} index${if (ref.arity == 1) "" else "es"} expected, ${indices.size} given"
        }
        if (ref.isString) {
            throw VmException("${ref.code.name}: expected an integer variable, but it is a string variable")
        }
        if (ref.isCalc) return // calc variables are computed on read; writes are ignored, as in Emuera
        if ((ref.code.code and UNCHANGEABLE) != 0) {
            throw VmException("${ref.code.name}: this variable is read-only")
        }
        when {
            ref.code.isCharacterData -> charaSetInt(ref, indices, value)
            ref.code.isArray1D -> builtinSetInt1D(ref.code, indices[0], value)
            ref.code.isArray2D -> builtinSetInt2D(ref.code, indices[0], indices[1], value)
            ref.code.isArray3D -> builtinSetInt3D(ref.code, indices[0], indices[1], indices[2], value)
            else -> builtinSetInt1D(ref.code, 0L, value)
        }
    }

    /** Reads [ref] as a string; unset elements read as `""`. */
    fun getString(ref: VariableRef, vararg indices: Long): String {
        if (ref.scope != null) return scopedGetString(ref, indices)
        if (ref.code == VariableCode.VAR || ref.code == VariableCode.VARS) return userGetString(ref, indices)
        require(indices.size == ref.arity) {
            "${ref.code.name}: ${ref.arity} index${if (ref.arity == 1) "" else "es"} expected, ${indices.size} given"
        }
        if (!ref.isString) {
            throw VmException("${ref.code.name}: expected a string variable, but it is an integer variable")
        }
        return when {
            ref.isCalc -> "" // GAMEBASE_* strings need GameBase (task 3.8); WINDOW_TITLE needs a console (task 2.12)
            ref.code.isCharacterData -> charaGetString(ref, indices)
            ref.code.isArray1D -> {
                val array = store.dataStringArray[ref.code.index]
                val i = readIndex(indices[0], array.size)
                if (i < 0) "" else array[i] ?: ""
            }
            else -> "" // no EM string 2D or 3D built-in exists
        }
    }

    /** Writes [value] to [ref] as a string. */
    fun setString(ref: VariableRef, value: String, vararg indices: Long) {
        if (ref.scope != null) {
            val array = store.scopedStringArray(scopeKey(ref))
            array[writeIndex(indices[0], array.size, scopeKey(ref))] = value
            return
        }
        if (ref.code == VariableCode.VAR || ref.code == VariableCode.VARS) {
            userSetString(ref, indices, value)
            return
        }
        require(indices.size == ref.arity) {
            "${ref.code.name}: ${ref.arity} index${if (ref.arity == 1) "" else "es"} expected, ${indices.size} given"
        }
        if (!ref.isString) {
            throw VmException("${ref.code.name}: expected a string variable, but it is an integer variable")
        }
        if (ref.isCalc) return // WINDOW_TITLE would set the console title once a console exists (task 2.12)
        if ((ref.code.code and UNCHANGEABLE) != 0) {
            throw VmException("${ref.code.name}: this variable is read-only")
        }
        when {
            ref.code.isCharacterData -> {
                val index = if (ref.code.isArray1D) indices[0] else 0L
                charaSetString(ref, index, value)
            }
            ref.code.isArray1D -> {
                val array = store.dataStringArray[ref.code.index]
                array[writeIndex(indices[0], array.size, ref.code.name)] = value
            }
            else -> {} // no EM string 2D or 3D built-in exists
        }
    }

    /**
     * Emuera's `VarSize` (eraBasic's `VARSIZE`): [ref]'s dimension lengths, one
     * per dimension, in `RESULT`-style order — length, then the second and third
     * dimension for 2D/3D. A scalar reports one dimension of length 1.
     */
    fun arraySize(ref: VariableRef, vararg indices: Long): LongArray {
        return when {
            ref.code.isCharacterData -> charaArraySize(ref)
            ref.code.isArray3D -> builtinArraySize3D(ref.code)
            ref.code.isArray2D -> builtinArraySize2D(ref.code)
            ref.code.isArray1D -> builtinArraySize1D(ref)
            else -> longArrayOf(1L)
        }
    }

    /**
     * Empties [ref]'s array the way Emuera's `SetDefault`/`RESETDATA` does: every
     * element becomes its default (`0` or `""`), and a scalar becomes its
     * default. eraBasic has no `ARRAYCLEAR` — EraJVM exposes the same effect for
     * its own instructions and tests.
     */
    fun arrayClear(ref: VariableRef, vararg indices: Long) {
        require(indices.size == ref.arity) {
            "${ref.code.name}: ${ref.arity} index${if (ref.arity == 1) "" else "es"} expected, ${indices.size} given"
        }
        when {
            ref.code.isCharacterData -> charaArrayClear(ref)
            ref.code.isArray1D -> {
                if (ref.isString) {
                    store.dataStringArray[ref.code.index].fill(null)
                } else {
                    store.dataIntegerArray[ref.code.index].fill(0L)
                }
            }
            ref.code.isArray2D -> store.dataIntegerArray2D[ref.code.index].forEach { it.fill(0L) }
            ref.code.isArray3D -> store.dataIntegerArray3D[ref.code.index].forEach { it.forEach { it.fill(0L) } }
            else -> {
                if (!ref.isString) {
                    store.dataIntegerArray[ref.code.index][0] = 0L
                }
            }
        }
    }

    /** Emuera's `ADDCHARA`: adds a character and returns its number. */
    fun addChara(templateNo: Long): Long {
        // Character templates (ConstantData and the chara CSVs) arrive with
        // task 3.8; until then a blank character is added, which games can
        // fill directly with BASE, ABL and the rest.
        val index = store.characters.size
        val name = "chara$index"
        val variables = CharacterVariables()
        // Emuera's CharacterData constructor takes the name from the template
        // (`CharacterData.cs:100`), so NAME:0 names the new character.
        variables.name = name
        store.addCharacter(name, variables)
        return index.toLong()
    }

    /** Emuera's `DELCHARA`: removes the character at [no]. */
    fun delChara(no: Long) {
        val index = writeIndex(no, store.characters.size, "character $no")
        val (name, _) = store.characters.entries.elementAt(index)
        store.removeCharacter(name)
    }

    /** Emuera's `COPYCHARA`: copies every variable of chara [from] onto chara [to]. */
    fun copyChara(from: Long, to: Long) {
        val fromIndex = writeIndex(from, store.characters.size, "character $from")
        val toIndex = writeIndex(to, store.characters.size, "character $to")
        val fromName = store.characters.entries.elementAt(fromIndex).key
        val toName = store.characters.entries.elementAt(toIndex).key
        val fromChar = store.character(fromName)!!
        val toChar = store.character(toName)!!

        toChar.no = fromChar.no
        toChar.isAssi = fromChar.isAssi
        toChar.name = fromChar.name
        toChar.callName = fromChar.callName
        toChar.nickname = fromChar.nickname
        toChar.masterName = fromChar.masterName

        for (code in characterInt1dCodes) {
            val source = fromChar.integers(code)
            val target = toChar.integers(code)
            require(source.size == target.size) {
                "${code.name}: character arrays differ in length (${source.size} vs ${target.size})"
            }
            source.copyInto(target)
        }

        val sourceStrings = fromChar.strings(VariableCode.CSTR)
        val targetStrings = toChar.strings(VariableCode.CSTR)
        require(sourceStrings.size == targetStrings.size) {
            "CSTR: character arrays differ in length (${sourceStrings.size} vs ${targetStrings.size})"
        }
        sourceStrings.copyInto(targetStrings)

        for ((sourceRow, targetRow) in fromChar.integers2D(VariableCode.CDFLAG).zip(toChar.integers2D(VariableCode.CDFLAG))) {
            sourceRow.copyInto(targetRow)
        }
    }

    // ---- integer arithmetic (eraBasic ints are 64-bit) ----

    fun addInt(a: Long, b: Long): Long = a + b
    fun subInt(a: Long, b: Long): Long = a - b
    fun mulInt(a: Long, b: Long): Long = a * b
    fun divInt(a: Long, b: Long): Long {
        if (b == 0L) throw VmException("division by zero")
        return a / b
    }
    fun modInt(a: Long, b: Long): Long {
        if (b == 0L) throw VmException("remainder by zero")
        return a % b
    }

    /** eraBasic string concatenation; an unset string reads as empty. */
    fun concatStrings(a: String?, b: String?): String = (a ?: "") + (b ?: "")

    /** Compares two integers; negative, zero, positive like `compareTo`. */
    fun compareInts(a: Long, b: Long): Int = a.compareTo(b)

    /** Compares two strings; an unset string reads as empty. */
    fun compareStrings(a: String?, b: String?): Int = (a ?: "").compareTo(b ?: "")

    // ---- private: reads ----

    private fun calcInt(ref: VariableRef): Long = when (ref.code) {
        VariableCode.CHARANUM -> store.characters.size.toLong()
        VariableCode.STATE -> store.currentGameState.toLong()
        VariableCode.__INT_MAX__ -> Long.MAX_VALUE
        VariableCode.__INT_MIN__ -> Long.MIN_VALUE
        // RAND needs the RNG (task 5); GAMEBASE_*, LASTLOAD_*, __LINE__ and
        // ISTIMEOUT need GameBase or runtime state (tasks 3.8 and beyond);
        // until they exist they read as their default, like an unset variable.
        else -> 0L
    }

    private fun charaGetInt(ref: VariableRef, indices: LongArray): Long {
        val charVars = characterVariables(ref.chara!!)
        return when {
            ref.code.isArray1D -> charVars.intAt(ref.code, indices[0].toInt())
            ref.code.isArray2D -> {
                val rows = charVars.integers2D(ref.code)
                val row = rows.getOrElse(readIndex(indices[0], rows.size)) { LongArray(0) }
                row.getOrElse(readIndex(indices[1], row.size)) { 0L }
            }
            else -> charScalarInt(charVars, ref.code) // ISASSI, NO: Emuera's `DataInteger`
        }
    }

    private fun charaGetString(ref: VariableRef, indices: LongArray): String {
        val charVars = characterVariables(ref.chara!!)
        return when {
            ref.code.isArray1D -> { // CSTR
                val array = charVars.strings(ref.code)
                val i = readIndex(indices[0], array.size)
                if (i < 0) "" else array.getOrNull(i) ?: ""
            }
            else -> charScalarString(charVars, ref.code) // NAME, CALLNAME, NICKNAME, MASTERNAME
        }
    }

    private fun charScalarInt(charVars: CharacterVariables, code: VariableCode): Long = when (code) {
        VariableCode.ISASSI -> charVars.isAssi
        VariableCode.NO -> charVars.no
        else -> 0L
    }

    private fun charScalarString(charVars: CharacterVariables, code: VariableCode): String = when (code) {
        VariableCode.NAME -> charVars.name ?: ""
        VariableCode.CALLNAME -> charVars.callName ?: ""
        VariableCode.NICKNAME -> charVars.nickname ?: ""
        VariableCode.MASTERNAME -> charVars.masterName ?: ""
        else -> ""
    }

    // ---- private: writes ----

    private fun charaSetInt(ref: VariableRef, indices: LongArray, value: Long) {
        val charVars = characterVariables(ref.chara!!)
        when {
            ref.code.isArray1D ->
                charVars.setInt(ref.code, writeIndex(indices[0], charVars.integerLength(ref.code), ref.code.name), value)
            ref.code.isArray2D -> {
                // CDFLAG: Emuera's `CharaInt2DVariableToken` writes its own 2D array
                val rows = charVars.integers2D(ref.code)
                val row = writeIndex(indices[0], rows.size, ref.code.name)
                rows[row][writeIndex(indices[1], rows[row].size, ref.code.name)] = value
            }
            else -> when (ref.code) {
                // ISASSI, NO: Emuera's `CharaIntVariableToken` keeps scalars in `DataInteger`
                VariableCode.ISASSI -> charVars.isAssi = value
                VariableCode.NO -> charVars.no = value
                else -> {}
            }
        }
    }

    private fun charaSetString(ref: VariableRef, index: Long, value: String) {
        val charVars = characterVariables(ref.chara!!)
        if (ref.code.isArray1D) {
            charVars.setString(ref.code, writeIndex(index, charVars.stringLength(ref.code), ref.code.name), value)
        } else {
            when (ref.code) {
                VariableCode.NAME -> charVars.name = value
                VariableCode.CALLNAME -> charVars.callName = value
                VariableCode.NICKNAME -> charVars.nickname = value
                VariableCode.MASTERNAME -> charVars.masterName = value
                else -> {}
            }
        }
    }

    // ---- private: array size ----

    private fun charaArraySize(ref: VariableRef): LongArray {
        val charVars = characterVariables(ref.chara!!)
        return when {
            ref.code.isArray2D -> {
                val rows = charVars.integers2D(ref.code)
                longArrayOf(rows.size.toLong(), rows.firstOrNull()?.size?.toLong() ?: 0L)
            }
            ref.code.isArray1D -> if (ref.isString) {
                longArrayOf(charVars.stringLength(ref.code).toLong()) // CSTR
            } else {
                longArrayOf(charVars.integerLength(ref.code).toLong()) // BASE…TCVAR
            }
            else -> longArrayOf(1L) // NAME, CALLNAME, NO, ISASSI: scalars, like any other scalar
        }
    }

    private fun builtinArraySize1D(ref: VariableRef): LongArray =
        longArrayOf(
            if (ref.isString) store.dataStringArray[ref.code.index].size.toLong()
            else store.dataIntegerArray[ref.code.index].size.toLong()
        )

    private fun builtinArraySize2D(code: VariableCode): LongArray {
        val rows = store.dataIntegerArray2D[code.index]
        return longArrayOf(rows.size.toLong(), rows.firstOrNull()?.size?.toLong() ?: 0L)
    }

    private fun builtinArraySize3D(code: VariableCode): LongArray {
        val groups = store.dataIntegerArray3D[code.index]
        return longArrayOf(
            groups.size.toLong(),
            groups.firstOrNull()?.size?.toLong() ?: 0L,
            groups.firstOrNull()?.firstOrNull()?.size?.toLong() ?: 0L,
        )
    }

    // ---- private: built-in integer reads ----

    private fun builtinGetInt1D(code: VariableCode, index: Long): Long {
        val array = store.dataIntegerArray[code.index]
        val i = readIndex(index, array.size)
        return if (i < 0) 0L else array[i]
    }

    /**
     * Reads a `VAR@FUNCNAME` integer local — Emuera's `LocalVariableToken`, whose
     * storage lives under the composite name `IdentifierDictionary` gives it
     * (`LOCAL@function name`), not under the built-in's own slot.
     */
    private fun scopedGetInt(ref: VariableRef, indices: LongArray): Long {
        val array = store.scopedIntegerArray(scopeKey(ref))
        val i = readIndex(indices[0], array.size)
        return if (i < 0) 0L else array[i]
    }

    /** As [scopedGetInt], for `LOCALS@FUNCNAME` / `ARGS@FUNCNAME`. */
    private fun scopedGetString(ref: VariableRef, indices: LongArray): String {
        val array = store.scopedStringArray(scopeKey(ref))
        val i = readIndex(indices[0], array.size)
        return if (i < 0) "" else array[i] ?: ""
    }

    /**
     * The composite name Emuera stores a function-scoped variable under. The
     * function name is folded to one case, as Emuera's `Config.IgnoreCase` folds
     * the dictionary keys it looks the name up in.
     */
    private fun scopeKey(ref: VariableRef): String = "${ref.code.name}@${ref.scope?.uppercase()}"

    // ------------------------------------------------ user #DIM arrays (VAR/VARS)

    /**
     * The user `#DIM` array [ref] addresses: `indices[0]` is the creation-order
     * id the store assigned at declaration, and the rest are the element
     * indices — at most one per declared dimension, as
     * `UserDefinedVariableToken.CheckElement` requires.
     */
    private fun userArray(ref: VariableRef, indices: LongArray): Pair<ArrayVariable, LongArray> {
        val array = store.array(indices[0].toInt())
            ?: throw VmException("${ref.code.name}: no user array #${indices[0]}")
        val element = indices.drop(1).toLongArray()
        if (element.size > array.lengths.size) {
            throw VmException("${array.name}: ${array.lengths.size} indices expected, ${element.size} given")
        }
        // Missing trailing dimensions read as index 0, as a bare scalar `#DIM` does.
        return array to element.copyOf(array.lengths.size)
    }

    private fun inBounds(array: ArrayVariable, element: LongArray): Boolean =
        element.indices.all { element[it] in 0 until array.lengths[it] }

    private fun userGetInt(ref: VariableRef, indices: LongArray): Long {
        if (ref.code.isString) {
            throw VmException("${ref.code.name}: expected an integer variable, but it is a string variable")
        }
        val (array, element) = userArray(ref, indices)
        if (!inBounds(array, element)) return 0L
        return array.get(*element)
    }

    private fun userSetInt(ref: VariableRef, indices: LongArray, value: Long) {
        if (ref.code.isString) {
            throw VmException("${ref.code.name}: expected an integer variable, but it is a string variable")
        }
        val (array, element) = userArray(ref, indices)
        array.set(value, *element) // out-of-range writes throw, as ArrayVariable.flatIndex does
    }

    private fun userGetString(ref: VariableRef, indices: LongArray): String {
        if (!ref.code.isString) {
            throw VmException("${ref.code.name}: expected a string variable, but it is an integer variable")
        }
        val (array, element) = userArray(ref, indices)
        if (!inBounds(array, element)) return ""
        return array.getString(*element)
    }

    private fun userSetString(ref: VariableRef, indices: LongArray, value: String) {
        if (!ref.code.isString) {
            throw VmException("${ref.code.name}: expected a string variable, but it is an integer variable")
        }
        val (array, element) = userArray(ref, indices)
        array.setString(value, *element)
    }

    private fun builtinGetInt2D(code: VariableCode, row: Long, col: Long): Long {
        val rows = store.dataIntegerArray2D[code.index]
        val r = readIndex(row, rows.size)
        if (r < 0) return 0L
        val rowArray = rows[r]
        val c = readIndex(col, rowArray.size)
        return if (c < 0) 0L else rowArray[c]
    }

    private fun builtinGetInt3D(code: VariableCode, a: Long, b: Long, c: Long): Long {
        val groups = store.dataIntegerArray3D[code.index]
        val i = readIndex(a, groups.size)
        if (i < 0) return 0L
        val rows = groups[i]
        val j = readIndex(b, rows.size)
        if (j < 0) return 0L
        val row = rows[j]
        val k = readIndex(c, row.size)
        return if (k < 0) 0L else row[k]
    }

    // ---- private: built-in integer writes ----

    private fun builtinSetInt1D(code: VariableCode, index: Long, value: Long) {
        val array = store.dataIntegerArray[code.index]
        array[writeIndex(index, array.size, code.name)] = value
    }

    /** Writes a `VAR@FUNCNAME` integer local to its own function's instance. */
    private fun scopedSetInt(ref: VariableRef, indices: LongArray, value: Long) {
        val array = store.scopedIntegerArray(scopeKey(ref))
        array[writeIndex(indices[0], array.size, scopeKey(ref))] = value
    }

    private fun builtinSetInt2D(code: VariableCode, row: Long, col: Long, value: Long) {
        val rows = store.dataIntegerArray2D[code.index]
        val r = writeIndex(row, rows.size, code.name)
        rows[r][writeIndex(col, rows[r].size, code.name)] = value
    }

    private fun builtinSetInt3D(code: VariableCode, a: Long, b: Long, c: Long, value: Long) {
        val groups = store.dataIntegerArray3D[code.index]
        val i = writeIndex(a, groups.size, code.name)
        val rows = groups[i]
        val j = writeIndex(b, rows.size, code.name)
        rows[j][writeIndex(c, rows[j].size, code.name)] = value
    }

    // ---- private: character array clear ----

    private fun charaArrayClear(ref: VariableRef) {
        val charVars = characterVariables(ref.chara!!)
        if (ref.code.isArray1D) {
            if (ref.isString) {
                charVars.strings(ref.code).fill(null)
            } else {
                charVars.integers(ref.code).fill(0L)
            }
        } else if (ref.code.isArray2D) {
            charVars.integers2D(ref.code).forEach { it.fill(0L) }
        } else {
            when (ref.code) {
                VariableCode.ISASSI -> charVars.isAssi = 0L
                VariableCode.NO -> charVars.no = 0L
                VariableCode.NAME -> charVars.name = null
                VariableCode.CALLNAME -> charVars.callName = null
                VariableCode.NICKNAME -> charVars.nickname = null
                VariableCode.MASTERNAME -> charVars.masterName = null
                else -> {} // no other scalar character variables exist
            }
        }
    }

    // ---- private: index helpers ----

    /**
     * Clamps a read index into `[0, size)`; returns -1 when the array is empty,
     * so the caller can return the type default instead of indexing nothing.
     */
    private fun readIndex(index: Long, size: Int): Int =
        if (size == 0) -1 else (index.coerceIn(0L, (size - 1).toLong())).toInt()

    /** Requires a write index to be in range, as Emuera's array access is. */
    private fun writeIndex(index: Long, size: Int, where: String): Int {
        if (index < 0 || index >= size) {
            throw VmException("$where: index $index is outside 0..${size - 1}")
        }
        return index.toInt()
    }

    /** Every character-scoped 1D integer array Emuera knows, in declaration order. */
    private val characterInt1dCodes: List<VariableCode> = VariableCode.values().filter {
        it.isCharacterData && it.isInteger && it.isArray1D && !it.name.startsWith("__") && it.index < COUNT_CHARACTER_INTEGER_ARRAY
    }

    /** The character with number [chara]; character numbers follow creation order. */
    private fun characterVariables(chara: Int): CharacterVariables {
        return store.characters.values.elementAtOrNull(chara)
            ?: throw VmException("character $chara does not exist")
    }
}
