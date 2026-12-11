package erajvm.resources.graphics

import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.Pixmap

/**
 * Manages G* graphics buffers (G0-G99+): lazy-allocated `FrameBuffer` render
 * targets, resizing, and disposal. Mirrors Emuera's `GraphicsImage.cs` G*
 * buffer handling.
 */
class GBufferManager {

    private val buffers = mutableMapOf<Int, FrameBuffer>()

    /** Returns the buffer for `id`, allocating it on first use. */
    fun getBuffer(id: Int, width: Int, height: Int): FrameBuffer {
        return buffers.getOrPut(id) {
            FrameBuffer(Pixmap.Format.RGBA8888, width, height, false)
        }
    }

    /** Resizes the buffer for `id`, reallocating when dimensions change. */
    fun resize(id: Int, width: Int, height: Int) {
        val existing = buffers[id]
        if (existing != null && existing.width == width && existing.height == height) return
        existing?.dispose()
        buffers[id] = FrameBuffer(Pixmap.Format.RGBA8888, width, height, false)
    }

    /** Returns the buffer for `id`, or null if none has been allocated. */
    fun buffer(id: Int): FrameBuffer? = buffers[id]

    /** Disposes and removes a single buffer. */
    fun dispose(id: Int) {
        buffers[id]?.dispose()
        buffers.remove(id)
    }

    /** Disposes all buffers and clears the map. */
    fun disposeAll() {
        buffers.values.forEach { it.dispose() }
        buffers.clear()
    }
}
