package erajvm.frontend.console

import erajvm.vm.ConsoleOutput
import erajvm.vm.ConsoleWrite

/**
 * Writes VM console output (PRINT, HTML_PRINT, PRINTBUTTON) into a [ConsoleBuffer].
 *
 * Mirrors Emuera's `EmueraConsole.Print` which routes PRINT / HTML_PRINT /
 * PRINTBUTTON onto the print buffer.
 */
class ConsoleBufferWriter(private val buffer: ConsoleBuffer) : ConsoleOutput {

    override fun write(kind: ConsoleWrite, values: Array<Any>) {
        when (kind) {
            ConsoleWrite.PLAIN -> {
                val segments = values.mapIndexed { index, v ->
                    Segment.Text(v.toString(), TextStyle())
                }
                buffer.append(segments)
            }

            ConsoleWrite.HTML -> {
                val html = values.firstOrNull()?.toString() ?: ""
                val root = HtmlParser.parse(html)
                HtmlRenderer(buffer).visit(root, buffer)
            }

            ConsoleWrite.BUTTON -> {
                val label = values.getOrNull(0)?.toString() ?: ""
                val target = values.getOrNull(1)?.toString() ?: ""
                buffer.append(listOf(Segment.Button(0, label, target)))
            }
        }
    }
}
