package erajvm.frontend.console

/**
 * A single console line: its segments plus layout metadata.
 *
 * Mirrors Emuera's `ConsoleDisplayLine`: segments (text/images/buttons/shapes),
 * line height, alignment, and a dirty flag used by the render loop to skip
 * unchanged lines.
 */
data class ConsoleLine(
    val segments: List<Segment> = emptyList(),
    val lineHeight: Float = 20f,
    val alignment: Alignment = Alignment.Left,
    var dirty: Boolean = true,
)
