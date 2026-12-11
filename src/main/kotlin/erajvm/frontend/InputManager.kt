package erajvm.frontend

import com.badlogic.gdx.InputProcessor
import erajvm.frontend.input_handler.InputRequest

/**
 * Routes libGDX input events to the current input request.
 *
 * Request types (`LineInputRequest`, `TimedInputRequest`, `OneKeyInputRequest`,
 * `MenuInputRequest`, `NumberInputRequest`) are implemented by the
 * input-handler change (console-frontend section 5). Until then, `InputManager`
 * accepts and discards events.
 */
class InputManager : InputProcessor {

    private var currentRequest: InputRequest? = null

    /** Called when the current request completes, with the request and its result. */
    var onResult: ((request: InputRequest, result: Any?) -> Unit)? = null

    fun setRequest(request: InputRequest?) {
        currentRequest?.cancel()
        currentRequest = request
    }

    val current: InputRequest? get() = currentRequest

    /** Completes the current request with [result] and delivers it via [onResult]. */
    fun submit(result: Any?) {
        val req = currentRequest ?: return
        currentRequest = null
        onResult?.invoke(req, result)
    }

    /** Cancels the current request without delivering a result. */
    fun cancel() {
        currentRequest?.cancel()
        currentRequest = null
    }

    /** Advances time-based state on the current request (e.g. timed-input timers). */
    fun tick(delta: Float) {
        val req = currentRequest ?: return
        if (req.tick(delta)) {
            currentRequest = null
            onResult?.invoke(req, req.result)
        }
    }

    private fun checkCompletion() {
        val req = currentRequest
        if (req?.isCompleted == true) {
            currentRequest = null
            onResult?.invoke(req, req.result)
        }
    }

    override fun keyDown(keycode: Int): Boolean {
        val handled = currentRequest?.handleKeyDown(keycode) ?: false
        checkCompletion()
        return handled
    }

    override fun keyUp(keycode: Int): Boolean {
        val handled = currentRequest?.handleKeyUp(keycode) ?: false
        checkCompletion()
        return handled
    }

    override fun keyTyped(char: Char): Boolean {
        val handled = currentRequest?.handleKeyTyped(char) ?: false
        checkCompletion()
        return handled
    }

    override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        val handled = currentRequest?.handleTouchDown(screenX, screenY, pointer, button) ?: false
        checkCompletion()
        return handled
    }

    override fun touchUp(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        val handled = currentRequest?.handleTouchUp(screenX, screenY, pointer, button) ?: false
        checkCompletion()
        return handled
    }

    override fun touchDragged(screenX: Int, screenY: Int, pointer: Int): Boolean {
        val handled = currentRequest?.handleTouchDragged(screenX, screenY, pointer) ?: false
        checkCompletion()
        return handled
    }

    override fun mouseMoved(screenX: Int, screenY: Int): Boolean {
        val handled = currentRequest?.handleMouseMoved(screenX, screenY) ?: false
        checkCompletion()
        return handled
    }

    override fun scrolled(x: Float, y: Float): Boolean {
        val handled = currentRequest?.handleScrolled(x, y) ?: false
        checkCompletion()
        return handled
    }

    override fun touchCancelled(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
        val handled = currentRequest?.handleTouchCancelled(screenX, screenY, pointer, button) ?: false
        checkCompletion()
        return handled
    }
}
