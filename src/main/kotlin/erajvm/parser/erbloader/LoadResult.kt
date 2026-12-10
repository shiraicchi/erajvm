package erajvm.parser.erbloader

import erajvm.vm.FunctionSource

/** Result of loading ERBs: the label dictionary from Phase 1 and the function sources for Phase 2. */
data class LoadResult(
    /** Every label found across all loaded files (goto labels, function labels, event labels). */
    val labels: LabelDictionary,
    /** Function name -> source, ready for Phase 2 compilation via [erajvm.vm.FunctionCache]. */
    val functions: Map<String, FunctionSource>,
    /** Errors encountered during loading (unmatched directives, missing includes, …). */
    val errors: List<String>,
)
