package erajvm.vm.compiler

/**
 * A compile-time error: unknown variable, arity mismatch, undefined label,
 * unknown function. Caught by [erajvm.vm.FunctionCache], which marks the
 * function failed rather than aborting the whole load (task 1.2).
 */
class CompileException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
