package erajvm.frontend

import erajvm.frontend.input_handler.LineInputRequest
import erajvm.frontend.input_handler.NumberInputRequest
import erajvm.frontend.input_handler.OneKeyInputRequest
import erajvm.frontend.input_handler.TimedInputRequest
import erajvm.vm.InputProvider
import erajvm.vm.VmInputRequest
import erajvm.vm.VmInputType
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Bridges [Vm.InputProvider] to [InputManager].
 *
 * Translates a [VmInputRequest] into the concrete [erajvm.frontend.input_handler.InputRequest]
 * subtype, hands it to [InputManager], and blocks until the user supplies input.
 *
 * Blocking here matches Emuera's model (the console thread waits for input).
 * A future GUI-friendly change can make the VM coroutine-based so the render
 * thread isn't stalled.
 */
class FrontendInputProvider(private val inputManager: InputManager) : InputProvider {

    override fun requestInput(request: VmInputRequest): Any? {
        val latch = CountDownLatch(1)
        var result: Any? = null

        inputManager.onResult = { _, res ->
            result = res
            latch.countDown()
        }

        val eraRequest = when (request.type) {
            VmInputType.LINE -> LineInputRequest(request.prompt)
            VmInputType.TIMED -> TimedInputRequest(request.timeoutSeconds.coerceAtLeast(0f))
            VmInputType.ONEKEY -> OneKeyInputRequest()
            VmInputType.MENU -> throw UnsupportedOperationException("MENU input requires a ButtonManager")
            VmInputType.NUMBER -> NumberInputRequest(request.min, request.max)
        }

        inputManager.setRequest(eraRequest)

        // Wait for input; cap the wait so a missed callback can't stall forever.
        val waited = latch.await(30, TimeUnit.SECONDS)
        inputManager.setRequest(null)
        inputManager.onResult = null
        return if (waited) result else null
    }
}
