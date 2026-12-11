package erajvm.vm.compiler

/**
 * Handles one built-in expression function call with already-evaluated
 * arguments, mirroring Emuera's `FunctionMethod` hierarchy
 * (`Script/Statements/Function/Creator.Method.cs`).
 *
 * [args] are the values the argument expressions evaluated to — Longs for
 * integers, Strings for strings. The handler returns the function's result,
 * or null when the function has no meaningful return (e.g. RANDOMIZE).
 */
fun interface BuiltinHandler {
    fun handle(args: List<Any?>): Any?
}

/** Argument type categories for built-in function validation (task 3.12),
 * mirroring `references/.../Statements/FunctionArgType.cs`. */
enum class FunctionArgType {
    INT, STR, VAR, ARRAY, LABEL, FORM, EXPR, FUNCTION, CHARA, EVENT,
}

/** One registered built-in function: its handler and expected argument types. */
private class BuiltinFunctionEntry(
    val handler: BuiltinHandler,
    /** Expected type per argument position; empty means no type checking. */
    val argTypes: List<FunctionArgType> = emptyList(),
    /** Minimum and maximum argument count. */
    val minArity: Int = 0,
    val maxArity: Int = 0, // 0 means unbounded
)

/**
 * Dispatches built-in expression function calls to their [BuiltinHandler]s,
 * keyed by [FunctionCode]. Mirrors Emuera's `methodList` dictionary plus the
 * argument-type checking in `FunctionMethod.CheckArgumentType`.
 */
class BuiltinFunctionDispatcher {

    private val handlers = HashMap<FunctionCode, BuiltinFunctionEntry>()

    /** Registers [handler] for [code], with optional [argTypes]/arity for
     * validation (task 3.12). [handler] is last so trailing-lambda syntax works. */
    fun register(
        code: FunctionCode,
        vararg argTypes: FunctionArgType,
        minArity: Int = 0,
        maxArity: Int = 0,
        handler: BuiltinHandler,
    ) {
        handlers[code] = BuiltinFunctionEntry(handler, argTypes.toList(), minArity, maxArity)
    }

    /** True when [code] has a registered handler. */
    fun hasHandler(code: FunctionCode): Boolean = handlers.containsKey(code)

    /**
     * Calls the handler registered for [code] with [args], after validating
     * arity and argument types. Throws [CompileException] when the function is
     * unknown, the arity is wrong, or a type doesn't match.
     */
    fun dispatch(code: FunctionCode, args: List<Any?>): Any? {
        val entry = handlers[code]
            ?: throw CompileException("unknown built-in function: ${code.name}")

        validateArity(entry, args.size)
        validateTypes(entry, args)

        return entry.handler.handle(args)
    }

    private fun validateArity(entry: BuiltinFunctionEntry, argCount: Int) {
        if (argCount < entry.minArity) {
            throw CompileException(
                "too few arguments (need at least ${entry.minArity}, got $argCount)"
            )
        }
        if (entry.maxArity > 0 && argCount > entry.maxArity) {
            throw CompileException(
                "too many arguments (need at most ${entry.maxArity}, got $argCount)"
            )
        }
        // Fixed arity from argTypes only when the function isn't variadic
        // (minArity/maxArity unset means argTypes define the exact count).
        if (entry.argTypes.isNotEmpty() && entry.minArity == 0 && entry.maxArity == 0 && argCount != entry.argTypes.size) {
            throw CompileException(
                "wrong argument count (expected ${entry.argTypes.size}, got $argCount)"
            )
        }
    }

    private fun validateTypes(entry: BuiltinFunctionEntry, args: List<Any?>) {
        for ((index, argType) in entry.argTypes.withIndex()) {
            if (index >= args.size) break
            val value = args[index]
            when (argType) {
                FunctionArgType.INT -> {
                    if (value !is Number && value != null) {
                        throw CompileException(
                            "argument ${index + 1} must be an integer, got ${value::class.simpleName}"
                        )
                    }
                }
                FunctionArgType.STR -> {
                    if (value !is String && value != null) {
                        throw CompileException(
                            "argument ${index + 1} must be a string, got ${value::class.simpleName}"
                        )
                    }
                }
                else -> {
                    // VAR, ARRAY, LABEL, FORM, EXPR, FUNCTION, CHARA, EVENT are
                    // compile-time concepts; at runtime a value is a Number or a String.
                }
            }
        }
    }
}
