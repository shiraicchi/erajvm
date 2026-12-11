package erajvm.vm

/**
 * A [FunctionTable] over the ERB loader's function sources: each name is
 * compiled on first use through [cache] and kept by hash (task 6.6). A name
 * with no source is simply absent (the VM raises FunctionNotFoundException);
 * a source that fails to compile raises the cache's
 * [FunctionCompileException], which the VM routes to TRY/CATCH like a missing
 * function.
 */
class LazyFunctionTable(
    private val sources: Map<String, FunctionSource>,
    private val cache: FunctionCache,
) : FunctionTable {
    override fun find(name: String): CompiledFunction? {
        val source = sources[name] ?: return null
        return cache.getOrCompile(name, source)
    }
}
