package erajvm.frontend.console

/**
 * Tracks auto-generated console buttons (`[1]`, `[2]`, ...) created since the
 * last user input.
 *
 * Mirrors Emuera's `ButtonStringCreator` + the rule that buttons live only since
 * the last input: [`clearSinceLastInput`] resets ids so new buttons restart at
 * `[1]`. Each button carries an id, label, target (label/jump destination) and
 * optional render bounds used for hit-testing.
 */
class ButtonManager {

    /** A registered button. `bounds` is set by the renderer when laid out. */
    data class Entry(
        val id: Int,
        val label: String,
        val target: String,
        var bounds: Rect? = null,
    )

    private val buttons = mutableMapOf<Int, Entry>()
    private var nextId = 1

    /** Registers a new auto-button and returns its sequential id (starting at 1). */
    fun addButton(label: String, target: String): Int {
        val id = nextId
        nextId += 1
        buttons[id] = Entry(id, label, target)
        return id
    }

    /** Clears every auto-button since the last input; new buttons restart at [1]. */
    fun clearSinceLastInput() {
        buttons.clear()
        nextId = 1
    }

    /** Number of live buttons. */
    val count: Int get() = buttons.size

    /** The entry for `id`, or null if unknown. */
    fun get(id: Int): Entry? = buttons[id]

    /** Sets render bounds for `id` (no-op if unknown). */
    fun setBounds(id: Int, bounds: Rect) {
        buttons[id]?.bounds = bounds
    }

    /** Returns the id of the button whose bounds contain `(px, py)`, or null. */
    fun hitTest(px: Float, py: Float): Int? =
        buttons.values.firstOrNull { it.bounds?.contains(px, py) == true }?.id

    /**
     * Assigns two-column bounds to all live buttons starting at `(x, y)`, per
     * Emuera's two-column layout: fill the left column top-to-bottom, then the
     * right column. `colWidth`/`rowHeight` are the per-button cell sizes.
     */
    fun layoutTwoColumns(x: Float, y: Float, colWidth: Float, rowHeight: Float) {
        val list = buttons.values.toList()
        val half = (list.size + 1) / 2
        list.forEachIndexed { i, b ->
            val col = if (i < half) 0 else 1
            val row = if (i < half) i else i - half
            b.bounds = Rect(x + col * colWidth, y + row * rowHeight, colWidth, rowHeight)
        }
    }

    fun iterator() = buttons.values.iterator()
}
