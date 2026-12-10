package erajvm.parser.erbloader

import erajvm.parser.EofToken
import erajvm.parser.IdentToken
import erajvm.parser.Keyword
import erajvm.parser.KeywordToken
import erajvm.parser.Lexer
import erajvm.parser.SourcePosition
import erajvm.parser.Token
import erajvm.vm.FunctionSource
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Loads eraBasic ERB scripts in two phases.
 *
 * Phase 1 (this class): reads every `.ERB` file (system first, then game),
 * runs the preprocessor (`[SKIPSTART]`/`[SKIPEND]`, `[IF]`/`[ELSE]`/`[ENDIF]`,
 * `#DEFINE`, `@INCLUDE`/`#INCLUDE`) and collects every label into a
 * [LabelDictionary].
 *
 * Phase 2: turns each function label into a [FunctionSource] so the VM's
 * [erajvm.vm.FunctionCache] can compile it lazily on first call.
 *
 * Mirrors Emuera.EM's `Script/Loader/ErbLoader.cs` and `Script/Data/LabelDictionary.cs`.
 */
class ErbLoader(private val systemErbDir: Path? = null) {

    private val labelDictionary = LabelDictionary()
    private val macros = mutableMapOf<String, String>()
    private val errors = mutableListOf<String>()
    private val loadedFiles = mutableSetOf<String>()

    /** Loads system ERBs (if a system dir was given) then game ERBs from [gameDir]. */
    fun load(gameDir: Path): LoadResult {
        labelDictionary.clear()
        macros.clear()
        errors.clear()
        loadedFiles.clear()

        systemErbDir?.let { loadErbDir(it, isSystem = true) }
        loadErbDir(gameDir, isSystem = false)

        val functions = labelDictionary.getFunctionLabels().associate { it.name to
            FunctionSource(it.name, hash = it.file.hashCode() * 31 + it.line)
        }

        return LoadResult(labelDictionary, functions, errors.toList())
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
        var currentLabel: LabelEntry? = null // most recent @LABEL in this file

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
                processHashDirective(trimmed, baseDir, fileName, lineNum)
                continue
            }

            // At-label: @LABEL (goto label or function label)
            if (trimmed.startsWith("@")) {
                currentLabel = processAtLabel(trimmed, fileName, lineNum)
                continue
            }

            // Regular instruction line: tokenize so FUNC/ENDFUNC keywords are seen.
            val tokens = Lexer.tokenize(rawLine, fileName).dropLast(1) // drop EofToken
            processInstructionLine(tokens, currentLabel)
        }

        ppState.onFileEnd(SourcePosition(fileName, lines.size, 1))
    }

    // ---------- directives ----------

    private data class BracketDirective(val keyword: String, val arg: String?)

    private fun parseBracketDirective(line: String): BracketDirective {
        val content = line.substringAfter("[").substringBefore("]").trim()
        val parts = content.split(" ", limit = 2)
        return BracketDirective(parts[0], if (parts.size > 1) parts[1] else null)
    }

    private fun processHashDirective(line: String, baseDir: Path, fileName: String, lineNum: Int) {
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
            "DIM" -> {
                // #DIM NAME[SIZE] — array declaration; recorded by the ERH loader,
                // nothing to do here for label collection.
            }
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

    private fun processAtLabel(line: String, fileName: String, lineNum: Int): LabelEntry {
        val content = line.substringAfter("@").trim()
        val name = content.split(" ").first() // label name is up to first space
        val entry = LabelEntry(name = name, file = fileName, line = lineNum, isFunction = false)
        labelDictionary.addLabel(entry)
        return entry
    }

    private fun processInstructionLine(tokens: List<Token>, currentLabel: LabelEntry?) {
        for (token in tokens) {
            val isFuncKeyword = when (token) {
                is KeywordToken -> token.keyword == Keyword.FUNC
                is IdentToken -> token.name == "FUNCTION" || token.name == "ENDFUNCTION"
                else -> false
            }
            if (isFuncKeyword && currentLabel != null) {
                // FUNC/FUNCTION name(...) — mark the current label as a function label.
                labelDictionary.addLabel(
                    LabelEntry(currentLabel.name, currentLabel.file, currentLabel.line,
                        isFunction = true, currentLabel.isEvent)
                )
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
