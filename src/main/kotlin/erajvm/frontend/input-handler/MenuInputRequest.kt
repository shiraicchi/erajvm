package erajvm.frontend.input_handler

import erajvm.frontend.console.ButtonManager

/**
 * Menu input request: waits for a click on a button registered in [buttonManager]
 * and returns that button's id.
 *
 * Result: the clicked button's [Int] id.
 *
 * Mirrors Emuera's `BINPUT` / menu input driven by `ButtonStringCreator`.
 */
class MenuInputRequest(
    /** The button manager holding the live buttons to choose from. */
    private val buttonManager: ButtonManager,
) : InputRequest {

    private var chosen: Int? = null

    override val isCompleted: Boolean
        get() = chosen != null

    override val result: Any?
        get() = chosen

    override fun handleTouchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        val id = buttonManager.hitTest(screenX.toFloat(), screenY.toFloat())
        if (id != null) {
            chosen = id
            return true
        }
        return false
    }

    override fun cancel() {
        chosen = null
    }
}
