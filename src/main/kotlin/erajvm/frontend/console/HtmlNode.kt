package erajvm.frontend.console

/**
 * A node in the HTML_PRINT document tree.
 *
 * Element nodes have a non-empty [tag] and [children]; text nodes have an empty
 * [tag] and their content in [text]. Mirrors Emuera's `HtmlManager` parse tree
 * (`references/emuera-em/Emuera/UI/Game/HtmlManager.cs`).
 */
data class HtmlNode(
    val tag: String = "",
    val attributes: Map<String, String> = emptyMap(),
    val children: MutableList<HtmlNode> = mutableListOf(),
    val text: String = ""
) {
    val isElement: Boolean get() = tag.isNotEmpty()
    val isText: Boolean get() = tag.isEmpty()
}
