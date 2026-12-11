package erajvm.frontend.input_handler

/**
 * A pending input request handled by [erajvm.frontend.InputManager].
 *
 * Sealed so all request types (`Line`, `Timed`, `OneKey`, `Menu`, `Number`)
 * are known and handled together — mirroring Emuera's `InputRequest` +
 * `InputType` (`Runtime/InputRequest.cs`).
 */
sealed interface InputRequest {

    fun handleKeyDown(keycode: Int): Boolean = false
    fun handleKeyUp(keycode: Int): Boolean = false
    fun handleKeyTyped(char: Char): Boolean = false
    fun handleTouchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean = false
    fun handleTouchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean = false
    fun handleTouchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean = false
    fun handleMouseMoved(screenX: Int, screenY: Int): Boolean = false
    fun handleScrolled(x: Float, y: Float): Boolean = false
    fun handleTouchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean = false

    /** Advances time-based state; returns true when the request has completed. */
    open fun tick(delta: Float): Boolean = false

    /** Whether this request has completed and has a result. */
    open val isCompleted: Boolean get() = false

    /** The completed result, valid only when [isCompleted] is true. */
    open val result: Any? get() = null

    fun cancel()
}
