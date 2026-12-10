package erajvm.vm

/**
 * Schedules event functions (#PRI, #LATER, #SINGLE, #ONLY) with Emuera
 * semantics (task 4.5).
 *
 * Registrations are keyed by function name. When [trigger] is called for a
 * name, the matching registrations run in priority order:
 *
 * - [PRI] (0) runs first, then [NORMAL] (100), then [LATER] (after current).
 * - #ONLY registrations cancel same-name non-#ONLY registrations: when any
 *   #ONLY registration exists for a name, only #ONLY registrations run.
 * - #SINGLE deduplicates by (functionName, triggerId): once a #SINGLE handler
 *   has run for a key, no further #SINGLE handler with the same key runs
 *   during that trigger.
 *
 * The handler is a no-arg callback; task 4.6 wires it to CompiledFunction
 * calls from the system proc.
 */
class EventScheduler {
    companion object {
        /** #PRI runs first. */
        const val PRI = 0
        /** Ordinary event functions. */
        const val NORMAL = 100
        /** #LATER runs after the current (normal) ones. */
        const val LATER = 200
    }

    private data class Entry(
        val functionName: String,
        val triggerId: Any?,
        val priority: Int,
        val single: Boolean,
        val only: Boolean,
        val handler: () -> Unit,
    )

    private val registrations = mutableListOf<Entry>()

    /** Registers an event handler for [functionName]. */
    fun register(
        functionName: String,
        triggerId: Any?,
        priority: Int = NORMAL,
        single: Boolean = false,
        only: Boolean = false,
        handler: () -> Unit,
    ) {
        registrations.add(Entry(functionName, triggerId, priority, single, only, handler))
    }

    /**
     * Triggers every registration for [functionName] in priority order,
     * honouring #ONLY and #SINGLE.
     */
    fun trigger(functionName: String) {
        val entries = registrations.filter { it.functionName == functionName }

        // #ONLY cancels same-name non-#ONLY registrations.
        val effective = if (entries.any { it.only }) entries.filter { it.only } else entries

        val seenSingle = mutableSetOf<Pair<String, Any?>>()
        for (entry in effective.sortedBy { it.priority }) {
            if (entry.single) {
                val key = entry.functionName to entry.triggerId
                if (key in seenSingle) continue
                seenSingle.add(key)
            }
            entry.handler()
        }
    }
}
