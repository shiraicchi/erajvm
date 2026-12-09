package erajvm.vm

/**
 * What a function compiles from.
 *
 * The ERB loader (parser-loader change) supplies the real source; the hash is
 * whatever it computes (file content, mtime, …) — a changed hash means the
 * cached vector no longer matches the file and is recompiled.
 */
data class FunctionSource(val name: String, val hash: Int)

/** Compiles a [FunctionSource] into a [CompiledFunction]. */
fun interface FunctionCompiler {
    fun compile(source: FunctionSource): CompiledFunction
}

/**
 * Lazy per-function compile cache: a function is compiled on first use and kept
 * by name; a changed [FunctionSource.hash] recompiles it (design decision 3).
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
    private class Entry(val sourceHash: Int, val function: CompiledFunction)

    private val entries = object : LinkedHashMap<String, Entry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > maxSize
    }

    fun getOrCompile(name: String, source: FunctionSource): CompiledFunction {
        synchronized(entries) {
            val cached = entries[name]
            if (cached != null && cached.sourceHash == source.hash) return cached.function
        }
        val compiled = compiler.compile(source)
        synchronized(entries) {
            entries[name] = Entry(source.hash, compiled)
        }
        return compiled
    }

    /** Drops one function's cached vector. */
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