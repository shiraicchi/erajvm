package erajvm.frontend.input_handler

import com.badlogic.gdx.Input

/**
 * One-key input request: returns the first key pressed.
 *
 * Result: the [Input.Keys] code of the first key down.
 *
 * Mirrors Emuera's `ONEINPUT` statement.
 */
class OneKeyInputRequest : InputRequest {

    private var key: Int? = null

    override val isCompleted: Boolean
        get() = key != null

    override val result: Any?
        get() = key

    override fun handleKeyDown(keycode: Int): Boolean {
        if (key == null) key = keycode
        return true
    }

    override fun cancel() {
        key = null
    }
}
