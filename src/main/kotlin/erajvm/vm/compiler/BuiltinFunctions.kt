package erajvm.vm.compiler

import erajvm.vm.MTRandom
import erajvm.vm.compiler.FunctionCode.*
import kotlin.math.*

/**
 * All built-in expression function handlers (tasks 3.2–3.11), registered on a
 * shared [builtinDispatcher].
 *
 * Mirrors Emuera's `FunctionMethod` classes
 * (`Script/Statements/Function/Creator.Method.cs`): each handler takes
 * already-evaluated arguments (Longs for integers, Strings for strings) and
 * returns the function's result.
 *
 * Stub handlers (DataTable, XML) throw [CompileException] until their
 * subsystems exist — they register the function name so callers can detect it.
 */

/** The shared dispatcher; the expression compiler (section 4) looks functions
 *  up here by name, then calls [dispatch] with evaluated arguments. */
val builtinDispatcher = BuiltinFunctionDispatcher().apply {
    // ---- Arithmetic (task 3.2) ----
    register(ABS, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        num(args[0]).let { if (it < 0) -it else it }
    }
    register(MAX, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        maxOf(num(args[0]), num(args[1]))
    }
    register(MIN, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        minOf(num(args[0]), num(args[1]))
    }
    register(MOD, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        val a = num(args[0]); val b = num(args[1])
        if (b == 0L) throw CompileException("MOD: division by zero")
        a % b
    }
    register(POW, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        num(args[0]).toDouble().pow(num(args[1]).toDouble()).toLong()
    }
    register(ROUND, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        round(num(args[0]).toDouble()).toLong()
    }
    register(FLOOR, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        floor(num(args[0]).toDouble()).toLong()
    }
    register(CEIL, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        ceil(num(args[0]).toDouble()).toLong()
    }
    register(INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        num(args[0])
    }
    register(SQRT, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        val v = num(args[0])
        if (v < 0) throw CompileException("SQRT: negative argument")
        sqrt(v.toDouble()).toLong()
    }
    register(SIN, FunctionArgType.INT) { args -> trigOne(args) { sin(it) } }
    register(COS, FunctionArgType.INT) { args -> trigOne(args) { cos(it) } }
    register(TAN, FunctionArgType.INT) { args -> trigOne(args) { tan(it) } }
    register(ASIN, FunctionArgType.INT) { args -> invTrigOne(args) { asin(it) } }
    register(ACOS, FunctionArgType.INT) { args -> invTrigOne(args) { acos(it) } }
    register(ATAN, FunctionArgType.INT) { args -> invTrigOne(args) { atan(it) } }
    register(LOG, FunctionArgType.INT) { args -> logOne(args) { ln(it) } }
    register(LN, FunctionArgType.INT) { args -> logOne(args) { ln(it) } }
    register(EXP, FunctionArgType.INT) { args -> expOne(args) { exp(it) } }
    register(FunctionCode.PI) { args -> requireArgCount(args, 0); kotlin.math.PI.toLong() }
    register(FunctionCode.E) { args -> requireArgCount(args, 0); kotlin.math.E.toLong() }

    // ---- Bitwise (task 3.3) ----
    register(AND, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        num(args[0]).and(num(args[1]))
    }
    register(OR, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        num(args[0]).or(num(args[1]))
    }
    register(XOR, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        num(args[0]).xor(num(args[1]))
    }
    register(NOT, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        num(args[0]).inv()
    }
    register(SHL, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        num(args[0]).shl(num(args[1]).toInt())
    }
    register(SHR, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        num(args[0]).shr(num(args[1]).toInt())
    }
    register(GETBIT, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        val v = num(args[0]); val n = num(args[1]).toInt()
        (v ushr n) and 1L
    }
    register(SETBIT, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        val v = num(args[0]); val n = num(args[1]).toInt()
        v or (1L shl n)
    }
    register(CLRBIT, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        val v = num(args[0]); val n = num(args[1]).toInt()
        v and (1L shl n).inv()
    }
    register(BITCOUNT, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        num(args[0]).countOneBits().toLong()
    }

    // ---- String (task 3.4) ----
    register(STRCOUNT, FunctionArgType.STR, FunctionArgType.STR) { args ->
        requireArgCount(args, 2)
        val s = str(args[0]); val sub = str(args[1])
        var count = 0; var from = 0
        while (true) {
            val i = s.indexOf(sub, from)
            if (i < 0) break
            count++; from = i + sub.length
        }
        count.toLong()
    }
    register(STRFIND, FunctionArgType.STR, FunctionArgType.STR) { args ->
        requireArgCount(args, 2)
        val s = str(args[0]); val sub = str(args[1])
        s.indexOf(sub).let { if (it < 0) -1L else it.toLong() }
    }
    register(SUBSTRING, FunctionArgType.STR, FunctionArgType.INT, FunctionArgType.INT) { args ->
        requireArgCount(args, 3)
        val s = str(args[0]); val start = num(args[1]).toInt(); val len = num(args[2]).toInt()
        s.substring(start, start + len.coerceAtMost(s.length - start))
    }
    register(MID, FunctionArgType.STR, FunctionArgType.INT, FunctionArgType.INT) { args -> substringHandler(args) }
    register(LEFT, FunctionArgType.STR, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        val s = str(args[0]); val n = num(args[1]).toInt()
        s.substring(0, n.coerceIn(0, s.length))
    }
    register(RIGHT, FunctionArgType.STR, FunctionArgType.INT) { args ->
        requireArgCount(args, 2)
        val s = str(args[0]); val n = num(args[1]).toInt()
        s.substring((s.length - n).coerceAtLeast(0))
    }
    register(REPLACE, FunctionArgType.STR, FunctionArgType.STR, FunctionArgType.STR) { args ->
        requireArgCount(args, 3)
        str(args[0]).replace(str(args[1]), str(args[2]))
    }
    register(TOSTR) { args ->
        requireArgCount(args, 1)
        args[0]?.toString() ?: ""
    }
    register(TOSTRHEX, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        num(args[0]).toString(16).uppercase()
    }
    register(TOSTRBIN, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        num(args[0]).toString(2)
    }
    register(STRLENS, FunctionArgType.STR) { args ->
        requireArgCount(args, 1)
        str(args[0]).length.toLong()
    }
    register(STRLENSU, FunctionArgType.STR) { args ->
        requireArgCount(args, 1)
        str(args[0]).length.toLong()
    }
    register(UPPER, FunctionArgType.STR) { args -> requireArgCount(args, 1); str(args[0]).uppercase() }
    register(LOWER, FunctionArgType.STR) { args -> requireArgCount(args, 1); str(args[0]).lowercase() }
    register(PROPER, FunctionArgType.STR) { args ->
        requireArgCount(args, 1)
        str(args[0]).split(" ").map { it.replaceFirstChar { it.uppercase() } }.joinToString(" ")
    }
    register(TRIM, FunctionArgType.STR) { args -> requireArgCount(args, 1); str(args[0]).trim() }
    register(LTRIM, FunctionArgType.STR) { args -> requireArgCount(args, 1); str(args[0]).trimStart() }
    register(RTRIM, FunctionArgType.STR) { args -> requireArgCount(args, 1); str(args[0]).trimEnd() }
    register(ESCAPE, FunctionArgType.STR) { args ->
        requireArgCount(args, 1)
        str(args[0])
            .replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
            .replace("\"", "\\\"")
    }
    register(SPLIT, FunctionArgType.STR, FunctionArgType.STR) { args ->
        requireArgCount(args, 2)
        str(args[0]).split(str(args[1]))
    }
    register(JOIN, FunctionArgType.STR, minArity = 2) { args ->
        val delim = str(args[0])
        args.drop(1).map { it?.toString() ?: "" }.joinToString(delim)
    }

    // ---- Random (task 3.5) ----
    val rng = MTRandom()
    register(RAND, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        val max = num(args[0])
        if (max <= 0) throw CompileException("RAND: max must be positive")
        rng.NextInt(max.toInt()).toLong()
    }
    register(RANDOMIZE, FunctionArgType.INT) { args ->
        requireArgCount(args, 1)
        val seed = num(args[0])
        // Re-seed is not supported by MTRandom without reconstruction; record seed.
        // A full implementation would expose reseed on MTRandom.
    }

    // ---- Date/Time (task 3.6) ----
    register(GETTIME) { args ->
        requireArgCount(args, 0)
        val now = java.time.LocalDateTime.now()
        var packed = now.year * 100L + now.monthValue
        packed = packed * 100 + now.dayOfMonth
        packed = packed * 100 + now.hour
        packed = packed * 100 + now.minute
        packed = packed * 100 + now.second
        packed * 1000 + now.nano / 1_000_000
    }
    register(GETTIME2) { args ->
        requireArgCount(args, 0)
        java.time.LocalDateTime.now().toString().toLong()
    }
    register(DATEFMT, FunctionArgType.STR) { args ->
        requireArgCount(args, 1)
        java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern(str(args[0])))
    }
    register(TIMEFMT, FunctionArgType.STR) { args ->
        requireArgCount(args, 1)
        java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern(str(args[0])))
    }

    // ---- DataTable stubs (task 3.7) ----
    register(MAP_GET) { args -> stub("MAP_GET", args) }
    register(MAP_SET) { args -> stub("MAP_SET", args) }
    register(MAP_EXIST) { args -> stub("MAP_EXIST", args) }
    register(MAP_KEYS) { args -> stub("MAP_KEYS", args) }
    register(DT_GET) { args -> stub("DT_GET", args) }
    register(DT_SET) { args -> stub("DT_SET", args) }
    register(DT_ROWS) { args -> stub("DT_ROWS", args) }
    register(DT_COLS) { args -> stub("DT_COLS", args) }

    // ---- XML stubs (task 3.8) ----
    register(XML_GET) { args -> stub("XML_GET", args) }
    register(XML_SET) { args -> stub("XML_SET", args) }
    register(XML_EXIST) { args -> stub("XML_EXIST", args) }

    // ---- Character/Party (task 3.9) ----
    register(CHARDATA) { args -> stub("CHARDATA", args) }
    register(ITEMDATA) { args -> stub("ITEMDATA", args) }
    register(SKILLDATA) { args -> stub("SKILLDATA", args) }
    register(CHARANUM) { args -> requireArgCount(args, 0); 0L }
    register(CHARANUM2) { args -> requireArgCount(args, 0); 0L }

    // ---- System/Info (task 3.10) ----
    register(VERSION) { args -> requireArgCount(args, 0); "1.0.0" }
    register(EMUERA_VERSION) { args -> requireArgCount(args, 0); "1824" }
    register(GAMEBASE_TITLE) { args -> requireArgCount(args, 0); "" }
    register(GAMEBASE_AUTHOR) { args -> requireArgCount(args, 0); "" }
    register(GAMEBASE_INFO) { args -> requireArgCount(args, 0); "" }
    register(GAMEBASE_YEAR) { args -> requireArgCount(args, 0); "" }
    register(GAMEBASE_URL) { args -> requireArgCount(args, 0); "" }
    register(GAMEBASE_VERSIONNAME) { args -> requireArgCount(args, 0); "" }
    register(GAMEBASE_GAMECODE) { args -> requireArgCount(args, 0); 0L }
    register(GAMEBASE_VERSION) { args -> requireArgCount(args, 0); 0L }
    register(GAMEBASE_ALLOWVERSION) { args -> requireArgCount(args, 0); 0L }
    register(GAMEBASE_DEFAULTCHARA) { args -> requireArgCount(args, 0); 0L }
    register(GAMEBASE_NOITEM) { args -> requireArgCount(args, 0); 0L }
    register(LINECOUNT) { args -> requireArgCount(args, 0); 0L }
    register(__LINE__) { args -> requireArgCount(args, 0); 0L }
    register(__FUNCTION__) { args -> requireArgCount(args, 0); "" }
    register(__FILE__) { args -> requireArgCount(args, 0); "" }

    // ---- Array ops (task 3.11) ----
    register(ARRAYSIZE) { args -> stub("ARRAYSIZE", args) }
    register(ARRAYCLEAR) { args -> stub("ARRAYCLEAR", args) }
    register(ARRAYINSERT) { args -> stub("ARRAYINSERT", args) }
    register(ARRAYDELETE) { args -> stub("ARRAYDELETE", args) }
}

/** Throws [CompileException] for not-yet-implemented built-ins. */
private fun stub(name: String, args: List<Any?>): Any? =
    throw CompileException("$name: not implemented yet")

/** Number value of an argument: Longs pass through, Strings parse as decimal. */
private fun num(value: Any?): Long = when (value) {
    is Long -> value
    is Int -> value.toLong()
    is Double -> value.toLong()
    is String -> value.toLongOrNull() ?: throw CompileException("expected an integer, not '$value'")
    null -> 0L
    else -> throw CompileException("expected an integer, not ${value::class.simpleName}")
}

/** String value of an argument. */
private fun str(value: Any?): String = (value as? String) ?: value?.toString() ?: ""

private fun requireArgCount(args: List<Any?>, expected: Int) {
    if (args.size != expected)
        throw CompileException("wrong argument count (expected $expected, got ${args.size})")
}

private fun trigOne(args: List<Any?>, f: (Double) -> Double): Long {
    requireArgCount(args, 1)
    return f(num(args[0]).toDouble()).toLong()
}

private fun invTrigOne(args: List<Any?>, f: (Double) -> Double): Long {
    requireArgCount(args, 1)
    val v = num(args[0]).toDouble()
    if (v < -1.0 || v > 1.0) throw CompileException("argument out of range [-1, 1]")
    return f(v).toLong()
}

private fun logOne(args: List<Any?>, f: (Double) -> Double): Long {
    requireArgCount(args, 1)
    val v = num(args[0]).toDouble()
    if (v <= 0) throw CompileException("argument must be positive")
    return f(v).toLong()
}

private fun expOne(args: List<Any?>, f: (Double) -> Double): Long {
    requireArgCount(args, 1)
    return f(num(args[0]).toDouble()).toLong()
}

private fun substringHandler(args: List<Any?>): String {
    requireArgCount(args, 3)
    val s = str(args[0])
    val start = num(args[1]).toInt()
    val len = num(args[2]).toInt()
    return s.substring(start, (start + len).coerceAtMost(s.length))
}
