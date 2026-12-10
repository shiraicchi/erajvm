package erajvm.parser.erbloader

import erajvm.parser.SourcePosition

/** One label found during ERB loading: its name, source file, source line, and kind. */
data class LabelEntry(
    val name: String,
    val file: String,
    val line: Int,
    val isFunction: Boolean,
    val isEvent: Boolean = false,
)

/**
 * Maps label names to their source locations, built during ERB loading (Phase 1).
 *
 * Mirrors Emuera.EM's `Script/Data/LabelDictionary.cs` — a label can be a plain
 * goto label (`@LABEL`) or a function label (`@FUNC` with a body); event labels
 * are function labels whose name starts with `EVENT`.
 */
class LabelDictionary {
    private val labels = mutableMapOf<String, MutableList<LabelEntry>>()

    fun addLabel(entry: LabelEntry) {
        labels.getOrPut(entry.name) { mutableListOf() }.add(entry)
    }

    /** The most recently defined entry for [name], or null if none. */
    fun getLabel(name: String): LabelEntry? = labels[name]?.lastOrNull()

    fun getAllLabels(): List<LabelEntry> = labels.values.flatten()

    fun getFunctionLabels(): List<LabelEntry> = getAllLabels().filter { it.isFunction }

    /** Number of distinct label names. */
    val count: Int get() = labels.size

    fun clear() { labels.clear() }

    /** Whether [name] has any function label defined. */
    fun hasFunction(name: String): Boolean = labels[name]?.any { it.isFunction } == true
}
