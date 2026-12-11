package erajvm.frontend.input_handler

import com.badlogic.gdx.Input

/**
 * Line input request: shows a [prompt], collects characters until Enter, and
 * supports history navigation with up/down arrows.
 *
 * Result: the typed [String] (may be empty).
 *
 * Mirrors Emuera's `INPUT` statement (line input into RESULT/RESULTS).
 */
class LineInputRequest(
    /** Prompt text shown before the input field. */
    val prompt: String,
    /** Previous inputs cycled through with up/down arrows. */
    private val history: MutableList<String> = mutableListOf(),
) : InputRequest {

    private val buffer = StringBuilder()
    /** -1 = editing the live buffer; otherwise indexes into [history]. */
    private var historyPointer: Int = -1
    private var submitted: String? = null

    /** Current buffer contents. */
    val text: String get() = buffer.toString()

    override val isCompleted: Boolean
        get() = submitted != null

    override val result: Any?
        get() = submitted

    override fun handleKeyTyped(char: Char): Boolean {
        if (char == '\n' || char == '\r') {
            submit()
            return true
        }
        if (char >= ' ' && char != '\u007F') {
            buffer.append(char)
        }
        return true
    }

    override fun handleKeyDown(keycode: Int): Boolean {
        return when (keycode) {
            Input.Keys.UP -> { historyUp(); true }
            Input.Keys.DOWN -> { historyDown(); true }
            Input.Keys.BACK -> { if (buffer.isNotEmpty()) buffer.deleteCharAt(buffer.lastIndex); true }
            Input.Keys.DEL -> { if (buffer.isNotEmpty()) buffer.deleteCharAt(buffer.lastIndex); true }
            else -> false
        }
    }

    private fun submit() {
        val value = buffer.toString()
        submitted = value
        if (value.isNotEmpty() && value !in history) {
            history.add(value)
        }
    }

    private fun historyUp() {
        if (history.isEmpty()) return
        historyPointer = if (historyPointer == -1) history.lastIndex else (historyPointer - 1).coerceAtLeast(0)
        replaceBuffer(history[historyPointer])
    }

    private fun historyDown() {
        if (historyPointer == -1) return
        if (historyPointer < history.lastIndex) {
            historyPointer++
            replaceBuffer(history[historyPointer])
        } else {
            historyPointer = -1
            buffer.setLength(0)
        }
    }

    private fun replaceBuffer(s: String) {
        buffer.setLength(0)
        buffer.append(s)
    }

    override fun cancel() {
        buffer.setLength(0)
        historyPointer = -1
        submitted = null
    }

    override fun tick(delta: Float): Boolean = false
}
