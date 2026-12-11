package erajvm.vm

import erajvm.vm.compiler.CompileException

/**
 * What a function compiles from: the ERB loader's retained body for one
 * `@NAME` function, its declared header parameters, and a content hash — a
 * changed hash means the cached vector no longer matches the file and is
 * recompiled.
 */
data class FunctionSource(
    val name: String,
    val hash: Int,
    /** Raw preprocessed body lines (no `@`-header, no `#`-directives), joined
     *  and tokenized at compile time so `_`/comma/operator continuations work. */
    val body: List<String> = emptyList(),
    val params: List<ParamSpec> = emptyList(),
    /** In-body `#DIM`/`#DIMS` lines, declaring this function's private variables. */
    val dims: List<String> = emptyList(),
)

/** Compiles a [FunctionSource] into a [CompiledFunction]. */
fun interface FunctionCompiler {
    fun compile(source: FunctionSource): CompiledFunction
}

/**
 * A function whose compilation failed; raised again on every later lookup of
 * the same source hash (design decision 8: the function is marked failed
 * rather than aborting the whole load, and the error is catchable like a
 * missing function).
 */
class FunctionCompileException(
    message: String,
    val functionName: String,
    cause: Throwable? = null,
) : VmException(message, cause)

/**
 * Lazy per-function compile cache: a function is compiled on first use and kept
 * by name; a changed [FunctionSource.hash] recompiles it (design decision 3).
 *
 * A [CompileException] from [FunctionCompiler.compile] marks the function
 * failed — the stored error is rethrown on every same-hash lookup instead of
 * recompiling, and [invalidate]/[clear] (or a changed hash) retry the compile.
 *
 * The least recently used functions are evicted past [maxSize] — the memory
 * budget policy (config-system change) will size this; and
 * [invalidate]/[clear] are what an ERB reload calls, per the
 * instruction-execution spec's cache-invalidation requirement.
 */
class FunctionCache(
    private val compiler: FunctionCompiler,
    private val maxSize: Int = DEFAULT_MAX_SIZE,
) {
    private class Entry(
        val sourceHash: Int,
        val function: CompiledFunction?,
        val error: FunctionCompileException? = null,
    )

    private val entries = object : LinkedHashMap<String, Entry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > maxSize
    }

    fun getOrCompile(name: String, source: FunctionSource): CompiledFunction {
        synchronized(entries) {
            val cached = entries[name]
            if (cached != null && cached.sourceHash == source.hash) {
                cached.error?.let { throw it }
                return cached.function!!
            }
        }
        val entry = try {
            Entry(source.hash, compiler.compile(source))
        } catch (e: CompileException) {
            Entry(source.hash, null, FunctionCompileException(
                "function @${source.name} failed to compile: ${e.message}", source.name, e,
            ))
        }
        synchronized(entries) { entries[name] = entry }
        entry.error?.let { throw it }
        return entry.function!!
    }

    /** Drops one function's cached vector (and any failed marker). */
    fun invalidate(name: String) {
        synchronized(entries) { entries.remove(name) }
    }

    /** Drops every cached vector. */
    fun clear() {
        synchronized(entries) { entries.clear() }
    }

    val size: Int get() = synchronized(entries) { entries.size }

    companion object {
        const val DEFAULT_MAX_SIZE = 1000
    }
}
