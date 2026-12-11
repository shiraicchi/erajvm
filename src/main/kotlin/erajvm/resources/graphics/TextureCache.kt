package erajvm.resources.graphics

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureRegion
import erajvm.resources.csvtables.ResourceTables
import java.io.File

/**
 * Caches libGDX `Texture` and `TextureRegion` instances by path.
 *
 * Paths are resolved relative to the game directory by `ResourceManager`; this
 * cache receives an already-resolved absolute (or working-dir-relative) path.
 * Holds an optional `ResourceTables` so `getRegion(id)` can resolve a graphic
 * resource id → file → region.
 */
class TextureCache(private val tables: ResourceTables? = null) {

    private val textures = mutableMapOf<String, Texture>()
    private val regions = mutableMapOf<String, TextureRegion>()

    /** Loads (once) and returns the texture for `path`. */
    fun getTexture(path: String): Texture {
        return textures.getOrPut(path) {
            Texture(Gdx.files.absolute(File(path).absolutePath))
        }
    }

    /** Returns a `TextureRegion` covering the full texture for `path`. */
    fun getRegion(path: String): TextureRegion {
        return regions.getOrPut(path) {
            TextureRegion(getTexture(path))
        }
    }

    /**
     * Resolves a graphic resource id via `tables` (id → GraphicRes → file) and
     * returns its region. Null when no tables are bound or the id is unknown.
     */
    fun getRegion(id: Int): TextureRegion? {
        val res = tables?.graphics[id] ?: return null
        return getRegion(res.file)
    }

    fun hasTexture(path: String): Boolean = textures.containsKey(path)

    /** Disposes every cached texture and clears the caches. */
    fun dispose() {
        regions.clear()
        textures.values.forEach { it.dispose() }
        textures.clear()
    }
}
