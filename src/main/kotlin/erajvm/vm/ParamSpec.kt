package erajvm.vm

/**
 * One declared header parameter of `@NAME, ARG:0, ARGS:1` (Emuera's
 * `FunctionLabelLine.Arg`, parsed by `ErbLoader.parseLabel`).
 *
 * - `variable` is `"ARG"` or `"ARGS"` (normalized uppercase) for the
 *   comma-list form, or the private variable's name for the paren-header form
 *   (`@SQUARE(P_X)`, `isPrivate = true`).
 * - `index` is the declared subscript; a bare `ARG` is index 0.
 * - `defaultValue` is the `= default` of `@FOO(ARG:1 = -1)`, or null.
 */
data class ParamSpec(
    val variable: String,
    val index: Int,
    val defaultValue: Any? = null,
    val isPrivate: Boolean = false,
)
