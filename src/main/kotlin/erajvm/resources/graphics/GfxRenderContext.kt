package erajvm.resources.graphics

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch

/**
 * Frontend-supplied render context for G* drawing operations.
 *
 * Implemented by console-frontend (libGDX `SpriteBatch`/`FrameBuffer` based);
 * stubbed here until the frontend change lands. All drawing happens inside a
 * `begin`/`end` bracket targeting either a `FrameBuffer` (G* buffer) or the
 * screen (null target).
 */
interface GfxRenderContext {

    /** Begins a render pass targeting `target` (null = screen). */
    fun begin(target: FrameBuffer?)

    /** Ends the current render pass. */
    fun end()

    /** Clears the current target with `color`. */
    fun clear(color: Color)

    /** Draws `texture` at (x, y) on the current target. */
    fun drawSprite(texture: Texture, x: Float, y: Float)

    /** Draws a filled rectangle on the current target. */
    fun drawRect(x: Float, y: Float, w: Float, h: Float, color: Color)

    /** Copies `src` buffer onto `dst` buffer. */
    fun copyBuffer(src: FrameBuffer, dst: FrameBuffer)

    /** Draws `text` at (x, y) in `color` using `font` on the current target. */
    fun drawText(text: String, x: Float, y: Float, color: Color, font: BitmapFont)
}
