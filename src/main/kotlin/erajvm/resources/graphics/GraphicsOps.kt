package erajvm.resources.graphics

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.g2d.BitmapFont

/**
 * G* graphics operations: clear, drawSprite, drawText, drawRect, copyBuffer.
 *
 * Each operation targets a G* buffer (via `GBufferManager`) and delegates the
 * actual libGDX drawing to a `GfxRenderContext` supplied by the frontend. When
 * no context is bound (frontend not yet integrated), operations are no-ops.
 */
class GraphicsOps(
    private val buffers: GBufferManager,
    private val context: GfxRenderContext?,
) {

    /** Clears buffer `id` with `color` (default black). */
    fun clearBuffer(id: Int, color: Color = Color.BLACK) {
        val buffer = buffers.buffer(id) ?: return
        context?.run {
            begin(buffer)
            clear(color)
            end()
        }
    }

    /** Draws `texture` at (x, y) onto buffer `id`. */
    fun drawSprite(id: Int, texture: Texture, x: Float, y: Float) {
        val buffer = buffers.buffer(id) ?: return
        context?.run {
            begin(buffer)
            drawSprite(texture, x, y)
            end()
        }
    }

    /** Draws a filled rectangle onto buffer `id`. */
    fun drawRect(id: Int, x: Float, y: Float, w: Float, h: Float, color: Color) {
        val buffer = buffers.buffer(id) ?: return
        context?.run {
            begin(buffer)
            drawRect(x, y, w, h, color)
            end()
        }
    }

    /** Copies buffer `srcId` onto buffer `dstId`. */
    fun copyBuffer(srcId: Int, dstId: Int) {
        val src = buffers.buffer(srcId) ?: return
        val dst = buffers.buffer(dstId) ?: return
        context?.run {
            begin(dst)
            copyBuffer(src, dst)
            end()
        }
    }

    /** Draws `text` at (x, y) onto buffer `id` in `color` using `font`. */
    fun drawText(id: Int, text: String, x: Float, y: Float, color: Color, font: BitmapFont) {
        val buffer = buffers.buffer(id) ?: return
        context?.run {
            begin(buffer)
            drawText(text, x, y, color, font)
            end()
        }
    }

    /** Disposes all G* buffers. */
    fun dispose() {
        buffers.disposeAll()
    }
}
