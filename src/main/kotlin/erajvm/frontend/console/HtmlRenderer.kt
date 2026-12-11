package erajvm.frontend.console

import erajvm.resources.graphics.TextureCache
import com.badlogic.gdx.graphics.g2d.TextureRegion

/**
 * Renders an [HtmlNode] tree into a [ConsoleBuffer] as styled [Segment]s.
 *
 * Walks the tree depth-first, maintaining a style stack (bold/italic/underline/
 * strikethrough/color/font) and line alignment, and flushes text into
 * [Segment.Text] runs. Non-text content (images, buttons, shapes) becomes its
 * own segment. Mirrors Emuera's `HtmlManager.html2DisplayLine` +
 * `tagAnalyze` (`references/emuera-em/Emuera/UI/Game/HtmlManager.cs`).
 *
 * Tag behaviour is registered in [registry] ([task 4.3]); attribute parsing
 * (color, align, size, width/height, colspan/rowspan) lives in [parseColor],
 * [parseAlign] and friends ([task 4.5]).
 */
class HtmlRenderer(private val buffer: ConsoleBuffer, private val textureCache: TextureCache? = null) {

    /** A registered tag handler: [enter] runs when the tag is opened, [exit] when closed. */
    data class TagHandler(
        val enter: (HtmlRenderer, HtmlNode) -> Unit = { _, _ -> },
        val exit: (HtmlRenderer, HtmlNode) -> Unit = { _, _ -> }
    )

    /** Tags that never carry children (never recursed into). */
    private val voidTags = setOf("br", "hr", "img", "input")

    private val registry = mapOf(
        "b" to TagHandler(enter = { r: HtmlRenderer, _: HtmlNode -> r.styleBold() }, exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }),
        "i" to TagHandler(enter = { r: HtmlRenderer, _: HtmlNode -> r.styleItalic() }, exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }),
        "u" to TagHandler(enter = { r: HtmlRenderer, _: HtmlNode -> r.styleUnderline() }, exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }),
        "s" to TagHandler(enter = { r: HtmlRenderer, _: HtmlNode -> r.styleStrikethrough() }, exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }),
        "font" to TagHandler(
            enter = { r: HtmlRenderer, n: HtmlNode -> r.applyFontAttrs(n) },
            exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }
        ),
        "span" to TagHandler(), // transparent inline grouping
        "div" to TagHandler(
            enter = { r: HtmlRenderer, n: HtmlNode ->
                r.enterStyle { copy() } // push a copy so color stays scoped
                n.attributes["align"]?.let { r.alignment = r.parseAlign(it) }
                n.attributes["color"]?.let { r.style = r.style.copy(color = r.parseColor(it)) }
                r.newLine()
            },
            exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }
        ),
        "p" to TagHandler(
            enter = { r: HtmlRenderer, n: HtmlNode ->
                n.attributes["align"]?.let { r.alignment = r.parseAlign(it) }
                r.newLine()
            },
            exit = { _, _ -> }
        ),
        "table" to TagHandler(enter = { r: HtmlRenderer, _: HtmlNode -> r.newLine() }, exit = { _, _ -> }),
        "tr" to TagHandler(enter = { r: HtmlRenderer, _: HtmlNode -> r.newLine() }, exit = { _, _ -> }),
        "td" to TagHandler(
            enter = { r: HtmlRenderer, n: HtmlNode -> r.tdColspan = n.attributes["colspan"]?.toIntOrNull() ?: 1 },
            exit = { r: HtmlRenderer, _: HtmlNode ->
                r.flushPending()
                if (r.tdColspan > 1) r.addText(" ".repeat((r.tdColspan - 1) * 4))
                r.tdColspan = 1
            }
        ),
        "ruby" to TagHandler(), // transparent container
        "rt" to TagHandler(
            enter = { r: HtmlRenderer, _: HtmlNode -> r.enterStyle { copy(size = 12) } },
            exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }
        ),
        "rp" to TagHandler(), // transparent (rendered parens omitted)
        "a" to TagHandler(
            enter = { r: HtmlRenderer, _: HtmlNode -> r.enterStyle { copy(color = 0xFF0000FF.toInt(), underline = true) } },
            exit = { r: HtmlRenderer, _: HtmlNode -> r.exitStyle() }
        ),
        "button" to TagHandler(
            enter = { r: HtmlRenderer, n: HtmlNode ->
                r.enterStyle { copy() }
                r.inButton = true
                r.buttonLabel.setLength(0)
                r.buttonTarget = n.attributes["value"] ?: ""
            },
            exit = { r: HtmlRenderer, _: HtmlNode ->
                r.inButton = false
                r.flushPending()
                r.currentLine.segments += Segment.Button(r.nextButtonId, r.buttonLabel.toString(), r.buttonTarget)
                r.nextButtonId++
                r.exitStyle()
            }
        ),
        "nonbutton" to TagHandler(), // transparent: display-only, no click behaviour
        "select" to TagHandler(),
        "textarea" to TagHandler(),
    )

    /** Pushes a copy of the current style with bold set. */
    private fun styleBold() = enterStyle { copy(bold = true) }
    /** Pushes a copy of the current style with italic set. */
    private fun styleItalic() = enterStyle { copy(italic = true) }
    /** Pushes a copy of the current style with underline set. */
    private fun styleUnderline() = enterStyle { copy(underline = true) }
    /** Pushes a copy of the current style with strikethrough set. */
    private fun styleStrikethrough() = enterStyle { copy(strikethrough = true) }

    // --- rendering state ---------------------------------------------------
    private val styleStack = ArrayDeque<TextStyle>()
    private var style = TextStyle()
    private var alignment = Alignment.Left

    private var inButton = false
    private var buttonLabel = StringBuilder()
    private var buttonTarget = ""
    private var nextButtonId = 1

    private var tdColspan = 1

    /** Tags opened but not yet closed (used to detect unclosed tags). */
    private val openTags = ArrayDeque<String>()

    private val lines = mutableListOf<LineBuilder>()
    private var currentLine = LineBuilder(alignment = Alignment.Left)

    // pending text run being accumulated into the current line
    private var pending = StringBuilder()
    private var pendingStyle = TextStyle()

    /** Visits [node], appending resulting lines to [buffer]. State is reset each call. */
    fun visit(node: HtmlNode, buffer: ConsoleBuffer) {
        reset()
        walk(node)
        finish()
        for (lb in lines) buffer.append(lb.toConsoleLine())
    }

    /** Parses [html] and returns the rendered [ConsoleLine]s. */
    fun render(html: String): List<ConsoleLine> {
        val root = HtmlParser.parse(html)
        val scratch = ConsoleBuffer()
        visit(root, scratch)
        val result = mutableListOf<ConsoleLine>()
        for (line in scratch) result.add(line)
        return result
    }

    private fun reset() {
        styleStack.clear()
        style = TextStyle()
        alignment = Alignment.Left
        inButton = false
        buttonLabel.setLength(0)
        buttonTarget = ""
        nextButtonId = 1
        tdColspan = 1
        openTags.clear()
        lines.clear()
        currentLine = LineBuilder(alignment = Alignment.Left)
        pending.setLength(0)
        pendingStyle = TextStyle()
    }

    private fun finish() {
        flushPending()
        if (openTags.isNotEmpty()) {
            throw IllegalStateException("Unclosed tag: ${openTags.first()}")
        }
        if (currentLine.segments.isNotEmpty()) {
            lines += currentLine
        }
    }

    private fun walk(node: HtmlNode) {
        if (node.isText) {
            addText(node.text)
            return
        }
        when (node.tag) {
            "br" -> newLine()
            "hr" -> {
                newLine()
                currentLine.segments += Segment.Shape(Rect(0f, 0f, 1f, 0.1f), style.color)
                newLine()
            }
            "img" -> {
                flushPending()
                val src = node.attributes["src"] ?: ""
                val spriteId = parseSpriteId(src)
                // Resolve the image through the bound TextureCache, if any.
                // `hasTexture` guards against trying to load a missing file.
                var region: TextureRegion? = null
                textureCache?.let { cache ->
                    if (cache.hasTexture(src)) {
                        region = cache.getRegion(src)
                    }
                }
                currentLine.segments += Segment.Image(spriteId, region)
            }
            "input" -> {
                flushPending()
                currentLine.segments += Segment.Button(nextButtonId, node.attributes["value"] ?: "input", "")
                nextButtonId++
            }
            else -> {
                openTags.addLast(node.tag)
                val handler = registry[node.tag] ?: TagHandler()
                handler.enter(this, node)
                if (!voidTags.contains(node.tag)) {
                    node.children.forEach { walk(it) }
                }
                handler.exit(this, node)
                openTags.removeLast()
            }
        }
    }

    /** Adds [text] to the current line, breaking on newlines and merging same-style runs. */
    private fun addText(text: String) {
        if (inButton) {
            buttonLabel.append(text)
            return
        }
        val parts = text.split("\n")
        for ((index, part) in parts.withIndex()) {
            if (index > 0) newLine()
            if (part.isEmpty()) continue
            if (pending.isNotEmpty() && pendingStyle == style) {
                pending.append(part)
            } else {
                flushPending()
                pendingStyle = style
                pending.append(part)
            }
        }
    }

    private fun flushPending() {
        if (pending.isNotEmpty()) {
            currentLine.segments += Segment.Text(pending.toString(), pendingStyle)
            pending.setLength(0)
        }
    }

    private fun newLine() {
        flushPending()
        if (currentLine.segments.isNotEmpty()) {
            lines += currentLine
        }
        currentLine = LineBuilder(alignment = alignment)
    }

    /** Pushes [style] onto the stack and applies [transform]. */
    private fun enterStyle(transform: TextStyle.() -> TextStyle) {
        styleStack.addFirst(style)
        style = transform(style)
    }

    /** Restores the previous style. */
    private fun exitStyle() {
        style = styleStack.removeFirst()
    }

    /** Applies <font> color/face attributes as a scoped style change. */
    private fun applyFontAttrs(node: HtmlNode) {
        enterStyle {
            var s = this
            node.attributes["color"]?.let { c -> s = s.copy(color = parseColor(c)) }
            node.attributes["face"]?.let { f -> s = s.copy(fontName = f) }
            s
        }
    }

    // --- attribute parsing (task 4.5) --------------------------------------

    /**
     * Parses a color value: `#RRGGBB` or a named CSS color. Returns an opaque
     * ARGB int (0xFFRRGGBB). Throws [IllegalArgumentException] on invalid input,
     * mirroring Emuera's `stringToColorInt32`.
     */
    fun parseColor(value: String): Int {
        val v = value.trim()
        return when {
            v.startsWith("#") -> {
                val hex = v.substring(1)
                if (hex.length != 6) throw IllegalArgumentException("Bad color value: $value")
                0xFF000000.toInt() or Integer.parseInt(hex, 16)
            }
            else -> NAMED_COLORS[v.lowercase()]?.let { 0xFF000000.toInt() or it }
                ?: run {
                    try {
                        0xFF000000.toInt() or Integer.parseInt(v, 16)
                    } catch (_: NumberFormatException) {
                        throw IllegalArgumentException("Invalid color name: $value")
                    }
                }
        }
    }

    fun parseAlign(value: String): Alignment = when (value.lowercase()) {
        "left" -> Alignment.Left
        "center" -> Alignment.Center
        "right" -> Alignment.Right
        else -> throw IllegalArgumentException("Bad align value: $value")
    }

    private fun parseSpriteId(src: String?): Int {
        val digits = src?.takeWhile { it.isDigit() } ?: ""
        return if (digits.isNotEmpty()) digits.toInt() else src?.hashCode() ?: 0
    }

    private companion object {
        private val NAMED_COLORS = mapOf(
            "black" to 0x000000, "white" to 0xFFFFFF, "red" to 0xFF0000, "lime" to 0x00FF00,
            "blue" to 0x0000FF, "yellow" to 0xFFFF00, "cyan" to 0x00FFFF, "magenta" to 0xFF00FF,
            "gray" to 0x808080, "silver" to 0xC0C0C0, "maroon" to 0x800000, "olive" to 0x808000,
            "green" to 0x008000, "teal" to 0x008080, "navy" to 0x000080, "purple" to 0x800080,
        )
    }
}

/** A line being built: its segments plus the alignment captured at creation. */
private data class LineBuilder(
    val segments: MutableList<Segment> = mutableListOf(),
    var alignment: Alignment = Alignment.Left
) {
    fun toConsoleLine() = ConsoleLine(segments.toList(), alignment = alignment)
}
