package erajvm.frontend.input_handler

import com.badlogic.gdx.Input

/**
 * Number input request: accepts digits only (with an optional leading minus),
 * validates the parsed value against [min]..[max], and completes on Enter.
 *
 * Result: the entered [Long] value.
 *
 * Mirrors Emuera's `NUMINPUT` statement.
 */
class NumberInputRequest(
    /** Inclusive minimum accepted value. */
    val min: Long = Long.MIN_VALUE,
    /** Inclusive maximum accepted value. */
    val max: Long = Long.MAX_VALUE,
) : InputRequest {

    private val buffer = StringBuilder()
    private var submitted: Long? = null

    /** Current buffer contents. */
    val text: String get() = buffer.toString()

    override val isCompleted: Boolean
        get() = submitted != null

    override val result: Any?
        get() = submitted

    override fun handleKeyTyped(char: Char): Boolean {
        if (char == '\n' || char == '\r') {
            val value = buffer.toString().toLongOrNull()
            if (value != null && value in min..max) {
                submitted = value
            }
            return true
        }
        if (char.isDigit() || (char == '-' && buffer.isEmpty())) {
            buffer.append(char)
        }
        return true
    }

    override fun handleKeyDown(keycode: Int): Boolean {
        return when (keycode) {
            Input.Keys.BACK -> { if (buffer.isNotEmpty()) buffer.deleteCharAt(buffer.lastIndex); true }
            Input.Keys.DEL -> { if (buffer.isNotEmpty()) buffer.deleteCharAt(buffer.lastIndex); true }
            else -> false
        }
    }

    override fun cancel() {
        buffer.setLength(0)
        submitted = null
    }

    override fun tick(delta: Float): Boolean = false
}
