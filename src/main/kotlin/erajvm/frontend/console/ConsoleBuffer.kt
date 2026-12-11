package erajvm.frontend.console

import kotlin.collections.ArrayDeque

/**
 * The scrollback console buffer.
 *
 * Holds an [`ArrayDeque`] of [`ConsoleLine`]s capped at [maxLines]. Appending past
 * the cap evicts the oldest line. Tracks which line indices are dirty so the
 * render loop only redraws changed lines.
 *
 * Mirrors Emuera's `PrintStringBuffer` + `EmueraConsole` scrollback model
 * (default maxLines 10000, `MaxLog` config key).
 */
class ConsoleBuffer(private val maxLines: Int = 10000) {

    private val lines = ArrayDeque<ConsoleLine>()

    /** Indices of lines modified since the last render pass. */
    val dirtyLines = mutableSetOf<Int>()

    /** View offset scrolled up from the bottom (0 = showing the latest lines). */
    var scrollOffset: Int = 0
        private set

    /** Number of lines currently in the buffer. */
    val size: Int get() = lines.size

    /** Line at `index` (0 = oldest). Throws IndexOutOfBoundsException if out of range. */
    fun get(index: Int): ConsoleLine = lines[index]

    /** Appends a line, evicting the oldest when at capacity. Marks the new line dirty. */
    fun append(line: ConsoleLine) {
        val evicted = lines.size >= maxLines
        if (evicted) {
            lines.removeFirst()
            // Eviction shifts every index; repaint everything.
            dirtyLines.clear()
            lines.indices.forEach { dirtyLines.add(it) }
        }
        lines.addLast(line.copy(dirty = true))
        dirtyLines.add(lines.size - 1)
    }

    /** Convenience: append a line built from segments. */
    fun append(segments: List<Segment>, lineHeight: Float = 20f, alignment: Alignment = Alignment.Left) {
        append(ConsoleLine(segments, lineHeight, alignment))
    }

    /** Removes all lines and clears dirty tracking. */
    fun clear() {
        lines.clear()
        dirtyLines.clear()
        scrollOffset = 0
    }

    /**
     * Scrolls the view by `delta` lines (positive = scroll up to older lines),
     * clamped to [0, size - 1].
     */
    fun scroll(delta: Int) {
        val maxScroll = (lines.size - 1).coerceAtLeast(0)
        scrollOffset = (scrollOffset + delta).coerceIn(0, maxScroll)
        dirtyLines.clear()
        lines.indices.forEach { dirtyLines.add(it) }
    }

    /** Marks `index` as needing a redraw. */
    fun markDirty(index: Int) {
        check(index in lines.indices) { "line index $index out of range [0, ${lines.size})" }
        dirtyLines.add(index)
    }

    /** Marks every line as needing a redraw. */
    fun markAllDirty() {
        dirtyLines.clear()
        lines.indices.forEach { dirtyLines.add(it) }
    }

    /** Returns true if the buffer holds no lines. */
    val isEmpty: Boolean get() = lines.isEmpty()

    operator fun iterator() = lines.iterator()
}
