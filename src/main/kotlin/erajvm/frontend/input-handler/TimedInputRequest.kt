package erajvm.frontend.input_handler

import com.badlogic.gdx.Input

/**
 * Timed input request: collects characters like [LineInputRequest], but completes
 * with the [default] value (or empty) when the timer expires.
 *
 * Result: the typed [String], or [default] / empty on timeout.
 *
 * Mirrors Emuera's `TINPUT` / `TINPUTS` statement.
 */
class TimedInputRequest(
    /** Time limit in seconds. */
    val timeoutSeconds: Float,
    /** Value returned when the timer expires before Enter is pressed. */
    val default: String = "",
) : InputRequest {

    private val buffer = StringBuilder()
    private var remaining: Float = timeoutSeconds
    private var submitted: String? = null

    /** Current buffer contents. */
    val text: String get() = buffer.toString()

    /** Seconds left on the timer. */
    val timeLeft: Float get() = remaining.coerceAtLeast(0f)

    override val isCompleted: Boolean
        get() = submitted != null

    override val result: Any?
        get() = submitted

    override fun handleKeyTyped(char: Char): Boolean {
        if (char == '\n' || char == '\r') {
            submit(buffer.toString())
            return true
        }
        if (char >= ' ' && char != '\u007F') {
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

    /** Advances the timer; returns true when the request completed on timeout. */
    override fun tick(delta: Float): Boolean {
        if (isCompleted) return false
        remaining -= delta
        if (remaining <= 0f) {
            submit(default)
            return true
        }
        return false
    }

    private fun submit(value: String) {
        submitted = value
    }

    override fun cancel() {
        buffer.setLength(0)
        remaining = timeoutSeconds
        submitted = null
    }
}
