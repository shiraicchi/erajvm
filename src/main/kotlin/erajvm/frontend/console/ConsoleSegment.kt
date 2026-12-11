package erajvm.frontend.console

import com.badlogic.gdx.graphics.g2d.TextureRegion

/**
 * Console text style, mirroring Emuera's per-line/per-segment style
 * (`ConsoleDisplayLine`, `EmueraConsole.Print` colors).
 *
 * `color` is an ARGB int (0xAARRGGBB); `0xFFFFFF` = opaque white.
 */
data class TextStyle(
    val color: Int = 0xFFFFFF,
    val size: Int = 16,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val fontName: String? = null,
)

/** Horizontal alignment of a console line's segments. */
enum class Alignment {
    Left, Center, Right
}

/** Axis-aligned rectangle used by [Segment.Shape] and button hit-test bounds. */
data class Rect(val x: Float, val y: Float, val width: Float, val height: Float) {
    fun contains(px: Float, py: Float): Boolean =
        px >= x && px < x + width && py >= y && py < y + height
}

/** A single renderable piece of a console line. Matches Emuera's segment model. */
sealed interface Segment {

    /** Plain styled text. */
    data class Text(val text: String, val style: TextStyle = TextStyle()) : Segment

    /** Inline image/sprite. `region` is resolved through [TextureCache] when a cache is bound. */
    data class Image(val spriteId: Int, val region: TextureRegion? = null) : Segment

    /** Auto-generated clickable button (`[N] label`). `target` is the label/jump target. */
    data class Button(val id: Int, val label: String, val target: String) : Segment

    /** Filled shape (e.g. HR rule). */
    data class Shape(val rect: Rect, val color: Int) : Segment

    /** Pending input request (prompt + caret). */
    data class Input(val prompt: String) : Segment
}
