package erajvm.parser.erbloader

import erajvm.parser.SourcePosition
import erajvm.vm.FunctionSource
import erajvm.vm.ParamSpec
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Loads eraBasic ERB scripts in two phases.
 *
 * Phase 1 (this class): reads every `.ERB` file (system first, then game),
 * runs the preprocessor (`[SKIPSTART]`/`[SKIPEND]`, `[IF]`/`[ELSE]`/`[ENDIF]`,
 * `#DEFINE`, `@INCLUDE`/`#INCLUDE`), collects every label into a
 * [LabelDictionary], and retains each function's body: every `@NAME` line is a
 * function label (Emuera's `ErbLoader.cs:397` rule), its header tail declares
 * the parameters (`@FOO, ARG:0, ARGS:1` / `@FOO(P_X)`), and the raw
 * instruction lines between labels are the body the function compiler
 * tokenizes.
 *
 * Phase 2: hands each function to the VM's [erajvm.vm.FunctionCache] as a
 * [FunctionSource] (body + params + content hash) to compile lazily on first
 * call.
 *
 * In-body `#DIM`/`#DIMS` lines are retained for private-variable declaration;
 * other in-body `#` directives of the known set (`#LOCALSIZE`, `#FUNCTION`,
 * event priorities, …) are accepted and dropped — their semantics are later
 * work.
 *
 * Mirrors Emuera.EM's `Script/Loader/ErbLoader.cs` and `Script/Data/LabelDictionary.cs`.
 */
class ErbLoader(private val systemErbDir: Path? = null) {

    private val labelDictionary = LabelDictionary()
    private val macros = mutableMapOf<String, String>()
    private val errors = mutableListOf<String>()
    private val loadedFiles = mutableSetOf<String>()
    private val functions = mutableMapOf<String, FunctionSource>()

    /** The function currently being captured: its header and raw body lines. */
    private class ActiveFunction(
        val name: String,
        val params: List<ParamSpec>,
        val headerLine: String,
        val bodyLines: MutableList<String> = mutableListOf(),
        val dimLines: MutableList<String> = mutableListOf(),
    )

    /** Loads system ERBs (if a system dir was given) then game ERBs from [gameDir]. */
    fun load(gameDir: Path): LoadResult {
        labelDictionary.clear()
        macros.clear()
        errors.clear()
        loadedFiles.clear()
        functions.clear()

        systemErbDir?.let { loadErbDir(it, isSystem = true) }
        loadErbDir(gameDir, isSystem = false)

        return LoadResult(labelDictionary, functions.toMap(), errors.toList())
    }

    /** Loads every `.ERB` file in [dir], in sorted file-name order. */
    private fun loadErbDir(dir: Path, isSystem: Boolean) {
        if (!dir.toFile().exists()) return
        val erbFiles = dir.toFile().listFiles { f ->
            f.isFile && f.extension.equals("ERB", ignoreCase = true)
        }?.sortedBy { it.name.lowercase() } ?: return
        for (file in erbFiles) {
            loadErbFile(file.toPath(), file.name, isSystem)
        }
    }

    /** Loads one `.ERB` file, recursively processing `@INCLUDE`/`#INCLUDE`. */
    private fun loadErbFile(path: Path, fileName: String, isSystem: Boolean) {
        val key = path.toString()
        if (!loadedFiles.add(key)) return // already loaded (guards against include loops)

        val source = Files.readString(path, StandardCharsets.UTF_8)
        processSource(source, fileName, path.parent)
    }

    /** Tokenizes and preprocesses one file's source, line by line. */
    private fun processSource(source: String, fileName: String, baseDir: Path) {
        val lines = source.lines()
        val ppState = PreprocessorState(errors, macros)
        var lineNum = 0
        var current: ActiveFunction? = null // the function whose body is being captured

        for (rawLine in lines) {
            lineNum++
            val trimmed = rawLine.trimStart()
            if (trimmed.isEmpty()) continue

            // Bracket directive: [SKIPSTART], [IF MACRO], [ELSE], [ENDIF], [SKIPEND]
            if (trimmed.startsWith("[")) {
                val directive = parseBracketDirective(trimmed)
                ppState.onDirective(directive.keyword, directive.arg, SourcePosition(fileName, lineNum, 1))
                continue
            }

            if (ppState.isSkipping) continue

            // Hash directive: #DEFINE NAME VALUE / #INCLUDE file / #DIM ...
            if (trimmed.startsWith("#")) {
                processHashDirective(trimmed, baseDir, fileName, lineNum, current)
                continue
            }

            // At-label: every @NAME line begins a function (ErbLoader.cs:397).
            if (trimmed.startsWith("@")) {
                flushFunction(current, fileName)
                current = processAtLabel(trimmed, fileName, lineNum)
                continue
            }

            // Regular instruction line — raw body text of the active function.
            // Orphan lines before the first @ stay ignored, as before.
            current?.bodyLines?.add(rawLine)
        }
        flushFunction(current, fileName)

        ppState.onFileEnd(SourcePosition(fileName, lines.size, 1))
    }

    /** Records [current]'s body as a [FunctionSource]; the first definition wins. */
    private fun flushFunction(current: ActiveFunction?, fileName: String) {
        if (current == null) return
        val existing = functions[current.name]
        if (existing != null) {
            errors.add(
                "duplicate function @${current.name} ($fileName) shadows the earlier definition",
            )
            return
        }
        val text = (listOf(current.headerLine) + current.bodyLines).joinToString("\n")
        functions[current.name] = FunctionSource(
            name = current.name,
            hash = text.hashCode(),
            body = current.bodyLines.toList(),
            params = current.params,
            dims = current.dimLines.toList(),
        )
    }

    // ---------- directives ----------

    private data class BracketDirective(val keyword: String, val arg: String?)

    private fun parseBracketDirective(line: String): BracketDirective {
        val content = line.substringAfter("[").substringBefore("]").trim()
        val parts = content.split(" ", limit = 2)
        return BracketDirective(parts[0], if (parts.size > 1) parts[1] else null)
    }

    /**
     * `#` directives whose semantics are later work: accepted silently and
     * dropped from the body, so neither this loader nor the statement compiler
     * ever sees them as statement lines.
     */
    private val knownDeferredDirectives = setOf(
        "LOCALSIZE", "LOCALSSIZE", "FUNCTION", "FUNCTIONS", "FUNCTIONSI",
        "PRI", "LATER", "SINGLE", "ONLY", "DIM", "DIMS",
    )

    private fun processHashDirective(
        line: String,
        baseDir: Path,
        fileName: String,
        lineNum: Int,
        current: ActiveFunction?,
    ) {
        val content = line.substringAfter("#").trim()
        val parts = content.split(" ", limit = 2)
        val keyword = parts[0].uppercase()
        val arg = if (parts.size > 1) parts[1] else ""

        when (keyword) {
            "DEFINE" -> {
                val kv = arg.split(" ", limit = 2)
                macros[kv[0]] = if (kv.size >= 2) kv[1] else ""
            }
            "INCLUDE" -> {
                val includeFile = arg.trim().removeSurrounding("\"")
                loadIncludedFile(includeFile, baseDir, fileName)
            }
            // In-body private declarations ride along with the function body;
            // the function compiler declares them per function.
            "DIM", "DIMS" -> current?.dimLines?.add(line)
            in knownDeferredDirectives -> {}
            else -> errors.add("$fileName:$lineNum: unrecognized #$keyword directive")
        }
    }

    private fun loadIncludedFile(includeFile: String, baseDir: Path, currentFile: String) {
        val includePath = baseDir.resolve(includeFile)
        if (!includePath.toFile().exists()) {
            errors.add("$currentFile: #INCLUDE not found: $includeFile")
            return
        }
        val source = Files.readString(includePath, StandardCharsets.UTF_8)
        processSource(source, includeFile, includePath.parent)
    }

    /**
     * Records an `@NAME` function label and parses its header tail — the
     * parameter list, as Emuera's `parseLabel` does: either a `,`-separated
     * list or a `(...)` list of `NAME[:INDEX][= DEFAULT]` entries.
     */
    private fun processAtLabel(line: String, fileName: String, lineNum: Int): ActiveFunction {
        val content = line.substringAfter("@").trim()
        val nameEnd = content.indexOfFirst { it == ' ' || it == ',' || it == '(' }
        val name = if (nameEnd < 0) content else content.substring(0, nameEnd)
        val tail = if (nameEnd < 0) "" else content.substring(nameEnd).trim()
        val params = parseHeaderTail(tail, fileName, lineNum)
        val entry = LabelEntry(
            name = name, file = fileName, line = lineNum,
            isFunction = true, isEvent = name.uppercase().startsWith("EVENT"),
        )
        labelDictionary.addLabel(entry)
        return ActiveFunction(name, params, headerLine = line)
    }

    /** Parses `@NAME`'s parameter tail into [ParamSpec]s. */
    private fun parseHeaderTail(tail: String, fileName: String, lineNum: Int): List<ParamSpec> {
        if (tail.isEmpty()) return emptyList()
        val entries: List<String> = when {
            tail.startsWith("(") -> {
                if (!tail.endsWith(")")) {
                    errors.add("$fileName:$lineNum: unterminated parameter list: $tail")
                    return emptyList()
                }
                tail.substring(1, tail.length - 1).split(",")
            }
            tail.startsWith(",") -> tail.substring(1).split(",")
            else -> {
                errors.add("$fileName:$lineNum: unrecognized header tail: $tail")
                return emptyList()
            }
        }
        return entries.mapNotNull { raw ->
            val entry = raw.trim()
            if (entry.isEmpty()) return@mapNotNull null
            val variable = entry.substringBefore(":").substringBefore("=").trim().uppercase()
            val indexPart = entry.substringAfter(":", "").substringBefore("=").trim()
            val defaultPart = entry.substringAfter("=", "").trim()
            val index = indexPart.toIntOrNull() ?: 0
            val defaultValue: Any? = when {
                defaultPart.isEmpty() -> null
                variable == "ARGS" -> defaultPart.removeSurrounding("\"")
                else -> defaultPart.toLongOrNull() ?: defaultPart
            }
            if (variable == "ARG" || variable == "ARGS") {
                ParamSpec(variable, index, defaultValue)
            } else {
                // A paren-header private parameter (`@SQUARE(P_X)`): bound into
                // the function's private storage.
                ParamSpec(variable, index, defaultValue, isPrivate = true)
            }
        }
    }

    // ---------- preprocessor state ----------

    /**
     * Stack-based preprocessor state mirroring Emuera's `PPState`.
     *
     * Each pushed frame remembers whether we were already skipping, whether a
     * branch has been taken, and what keyword we expect to close with.
     */
    private class PreprocessorState(
        private val errors: MutableList<String>,
        private val macros: MutableMap<String, String>,
    ) {
        private data class Frame(
            val skipBefore: Boolean,
            val done: Boolean,
            val expect: String,
        )

        private val stack = mutableListOf<Frame>()
        var isSkipping: Boolean = false
            private set

        fun onDirective(keyword: String, arg: String?, pos: SourcePosition) {
            val upper = keyword.uppercase()
            when (upper) {
                "SKIPSTART" -> {
                    if (arg != null) { reportWarn("SKIPSTART takes no argument", pos); return }
                    stack.add(Frame(isSkipping, false, "SKIPEND"))
                    isSkipping = true
                }
                "SKIPEND" -> {
                    if (arg != null) { reportWarn("SKIPEND takes no argument", pos); return }
                    if (stack.isEmpty() || stack.last().expect != "SKIPEND") {
                        errors.add("Unexpected [SKIPEND] at ${pos.file}:${pos.line}")
                        return
                    }
                    val f = stack.removeAt(stack.size - 1)
                    isSkipping = f.skipBefore
                }
                "IF" -> {
                    val macro = arg ?: run { errors.add("IF needs a macro name at ${pos.file}:${pos.line}"); return }
                    val disabled = !macroDefined(macro)
                    stack.add(Frame(isSkipping, !disabled, "ENDIF"))
                    isSkipping = disabled
                }
                "ELSE" -> {
                    if (arg != null) { reportWarn("ELSE takes no argument", pos); return }
                    if (stack.isEmpty() || stack.last().expect != "ENDIF") {
                        errors.add("Unexpected [ELSE] at ${pos.file}:${pos.line}")
                        return
                    }
                    val f = stack.removeAt(stack.size - 1)
                    isSkipping = f.done
                    stack.add(Frame(f.skipBefore, true, "ENDIF"))
                }
                "ENDIF" -> {
                    if (arg != null) { reportWarn("ENDIF takes no argument", pos); return }
                    if (stack.isEmpty() || stack.last().expect != "ENDIF") {
                        errors.add("Unexpected [ENDIF] at ${pos.file}:${pos.line}")
                        return
                    }
                    val f = stack.removeAt(stack.size - 1)
                    isSkipping = f.skipBefore
                }
                else -> errors.add("Unrecognized preprocessor directive [$keyword] at ${pos.file}:${pos.line}")
            }
        }

        fun onFileEnd(pos: SourcePosition) {
            while (stack.isNotEmpty()) {
                val f = stack.removeAt(stack.size - 1)
                errors.add("Missing [${f.expect}] at end of ${pos.file}:${pos.line}")
            }
            isSkipping = false
        }

        private fun macroDefined(name: String): Boolean = macros.containsKey(name)

        private fun reportWarn(msg: String, pos: SourcePosition) {
            errors.add("$msg at ${pos.file}:${pos.line}")
        }
    }
}
