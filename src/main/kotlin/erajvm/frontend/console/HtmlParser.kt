package erajvm.frontend.console

/**
 * Recursive-descent HTML_PRINT parser producing an [HtmlNode] tree.
 *
 * Mirrors Emuera's `HtmlManager.tagAnalyze` / `html2DisplayLine`
 * (`references/emuera-em/Emuera/UI/Game/HtmlManager.cs`).
 *
 * Supported syntax:
 *   <tag attr='value' attr2="value2">   start tag (single or double quotes)
 *   </tag>                              end tag
 *   <br> <hr>                           void tags (no children, no end tag)
 *   <!-- comment -->                    comments
 *   &amp; &gt; &lt; &quot; &apos; &#nn; &#xnn;  character references
 *
 * Attribute names are lower-cased; attribute values are entity-unescaped.
 */
class HtmlParser private constructor(
    private val html: String,
    private var pos: Int = 0
) {

    /** Tags that never carry children (never recursed into). */
    private val voidTags = setOf("br", "hr", "img", "input")

    companion object {
        fun parse(html: String): HtmlNode {
            val parser = HtmlParser(html)
            val root = HtmlNode(tag = "root")
            parser.parseSequence(root, endTag = null)
            return root
        }
    }

    /** Parses a sequence of nodes into [parent], stopping at EOF or at [endTag]. */
    private fun parseSequence(parent: HtmlNode, endTag: String?) {
        val textBuf = StringBuilder()
        fun flushText() {
            if (textBuf.isNotEmpty()) {
                parent.children += HtmlNode(text = unescape(textBuf.toString()))
                textBuf.clear()
            }
        }
        while (pos < html.length) {
            if (html[pos] == '<') {
                if (html.startsWith("<!--", pos)) {
                    flushText()
                    val end = html.indexOf("-->", pos + 4)
                    if (end < 0) throw IllegalArgumentException("Unterminated HTML comment")
                    pos = end + 3
                    continue
                }
                val saved = pos
                val node = parseTag()
                if (node == null) {
                    // '<' not followed by a valid tag: treat as literal text.
                    textBuf.append('<')
                    pos = saved + 1
                    continue
                }
                flushText()
                if (endTag != null && node.tag == endTag) {
                    return // consumed the matching close tag
                }
                if (endTag == null && node.tag.startsWith("/")) {
                    throw IllegalArgumentException("Unexpected close tag </${node.tag.substring(1)}>")
                }
                parent.children += node
                if (node.isElement && !voidTags.contains(node.tag)) {
                    parseSequence(node, "/${node.tag}")
                }
            } else {
                textBuf.append(html[pos])
                pos++
            }
        }
        flushText()
    }

    /**
     * Parses a tag starting at html[pos - 1] ('<'). Returns null if '<' is not
     * the start of a valid tag (caller treats it as literal text).
     */
    private fun parseTag(): HtmlNode? {
        // html[pos] == '<' already consumed by caller? No: caller checks html[pos]=='<'
        // but does not advance. Advance here.
        pos++
        if (pos >= html.length) return null
        val isEndTag = html[pos] == '/'
        if (isEndTag) pos++
        val tagStart = pos
        while (pos < html.length && (html[pos].isLetterOrDigit() || html[pos] == '-' || html[pos] == '_')) {
            pos++
        }
        val tag = html.substring(tagStart, pos)
        if (tag.isEmpty()) return null // '<' not followed by a name
        skipWhitespace()
        if (isEndTag) {
            expect('>')
            return HtmlNode(tag = "/${tag.lowercase()}")
        }
        val attrs = mutableMapOf<String, String>()
        // Self-closing '/>'?
        if (pos < html.length && html[pos] == '/') {
            pos++
            if (pos < html.length && html[pos] == '>') {
                pos++ // consume '/>'
                return HtmlNode(tag = tag.lowercase(), attributes = attrs.toMap())
            }
        }
        while (pos < html.length && html[pos] != '>') {
            val attrName = readAttributeName()
            skipWhitespace()
            var attrValue = ""
            if (pos < html.length && html[pos] == '=') {
                pos++
                skipWhitespace()
                attrValue = readAttributeValue()
            }
            attrs[attrName.lowercase()] = unescape(attrValue)
            skipWhitespace()
        }
        if (pos >= html.length || html[pos] != '>') return null // unterminated tag
        pos++ // skip '>'
        return HtmlNode(tag = tag.lowercase(), attributes = attrs.toMap())
    }

    private fun skipWhitespace() {
        while (pos < html.length && html[pos].isWhitespace()) pos++
    }

    private fun readAttributeName(): String {
        val start = pos
        while (pos < html.length && (html[pos].isLetterOrDigit() || html[pos] == '-' || html[pos] == '_' || html[pos] == ':')) {
            pos++
        }
        return html.substring(start, pos)
    }

    private fun readAttributeValue(): String {
        if (pos >= html.length) return ""
        val c = html[pos]
        if (c == '\'' || c == '"') {
            val quote = c
            pos++
            val start = pos
            while (pos < html.length && html[pos] != quote) pos++
            val value = html.substring(start, pos)
            if (pos < html.length) pos++ // skip closing quote
            return value
        }
        val start = pos
        while (pos < html.length && !html[pos].isWhitespace() && html[pos] != '>') pos++
        return html.substring(start, pos)
    }

    private fun expect(c: Char) {
        if (pos >= html.length || html[pos] != c) {
            throw IllegalArgumentException("Expected '$c' in HTML tag")
        }
        pos++
    }
}

/** Entity-unescapes text and attribute values (mirrors Emuera's `Unescape`). */
fun unescape(s: String): String {
    val out = StringBuilder()
    var i = 0
    while (i < s.length) {
        val amp = s.indexOf('&', i)
        if (amp < 0) {
            out.append(s.substring(i))
            break
        }
        out.append(s.substring(i, amp))
        val semi = s.indexOf(';', amp)
        if (semi <= amp + 1) {
            if (semi < 0) throw IllegalArgumentException("Missing semicolon in entity")
            throw IllegalArgumentException("Continuously '&' and ';' in entity")
        }
        val word = s.substring(amp + 1, semi).lowercase()
        i = semi + 1
        out.append(when (word) {
            "nbsp" -> " "
            "amp" -> "&"
            "gt" -> ">"
            "lt" -> "<"
            "quot" -> "\""
            "apos" -> "'"
            else -> {
                val parsed = if (word.startsWith("#x")) Pair(16, word.substring(2)) else if (word.startsWith("#")) Pair(10, word.substring(1)) else null
                val (radix, digits) = parsed ?: throw IllegalArgumentException("Invalid character reference: &$word;")
                val code = digits.toInt(radix)
                if (code < 0 || code > 0xFFFF) throw IllegalArgumentException("Unicode out of range: &$word;")
                code.toChar().toString()
            }
        })
    }
    return out.toString()
}
