package erajvm.frontend

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import erajvm.resources.csvtables.FontStyle
import erajvm.resources.fonts.FontManager

/**
 * Holds the libGDX render resources (`SpriteBatch`, orthographic camera) and
 * resolves fonts through the shared [`FontManager`].
 *
 * `RenderContext` is created per window size and resized on [resize]. Font
 * lookup is delegated to `FontManager`, which owns the `BitmapFont` cache and
 * disposal — this context only keeps transient references.
 *
 * The [`SpriteBatch`] is constructor-injected (defaulting to a real one) so the
 * context can be tested headlessly without triggering native buffer allocation.
 */
class RenderContext(
    initialWidth: Int,
    initialHeight: Int,
    private val batch: SpriteBatch = SpriteBatch(),
    private val camera: OrthographicCamera = OrthographicCamera(initialWidth.toFloat(), initialHeight.toFloat()).apply {
        position.set(initialWidth.toFloat() / 2f, initialHeight.toFloat() / 2f, 0f)
        update()
    },
) {

    private var width = initialWidth
    private var height = initialHeight

    /** Transient font references by "file|size|style"; disposal owned by FontManager. */
    private val fontCache = mutableMapOf<String, BitmapFont?>()

    fun render() {
        batch.setProjectionMatrix(camera.combined)
        batch.begin()
        batch.end()
    }

    fun resize(newWidth: Int, newHeight: Int) {
        width = newWidth
        height = newHeight
        camera.setToOrtho(false, newWidth.toFloat(), newHeight.toFloat())
        camera.position.set(newWidth.toFloat() / 2f, newHeight.toFloat() / 2f, 0f)
        camera.update()
    }

    /**
     * Returns the cached (or newly generated) `BitmapFont` for `file` at `size`
     * in `style`, via the shared [`FontManager`].
     */
    fun getFont(file: String, size: Int, style: FontStyle): BitmapFont? {
        val key = "$file|$size|$style"
        return fontCache.getOrPut(key) {
            FontManager.getFont(file, size, style)
        }
    }

    fun dispose() {
        // FontManager owns the BitmapFont instances; clear only our references.
        fontCache.clear()
        batch.dispose()
    }
}
