package erajvm.resources.graphics

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion

/**
 * A cropped sub-rectangle of a texture (sprite sheet cropping), mirroring
 * Emuera's `CroppedImage.cs`. Holds the source `Texture` plus a `TextureRegion`
 * for the cropped rectangle.
 */
data class CroppedImage(
    val texture: Texture,
    val region: TextureRegion,
    val width: Int,
    val height: Int,
) {

    /** Creates a cropped image from `texture` covering rectangle (x, y, w, h). */
    constructor(texture: Texture, x: Int, y: Int, width: Int, height: Int) :
        this(texture, TextureRegion(texture, x, y, width, height), width, height)
}
