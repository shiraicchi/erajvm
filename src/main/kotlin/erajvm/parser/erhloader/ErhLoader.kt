package erajvm.parser.erhloader

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path

/**
 * Loads eraBasic `.ERH` header files: `#DEFINE` macros, `#DIM`/`#DIMS` arrays,
 * and `.ERD` data includes.
 *
 * Mirrors Emuera.EM's `Script/Loader/ErhLoader.cs` and
 * `Script/Data/IdentifierDictionary.cs`. Array IDs are assigned by creation
 * order across all loaded files.
 */
class ErhLoader(private val erhDir: Path? = null) {

    private val macros = LinkedHashMap<String, ErhMacro>()
    private val variables = LinkedHashMap<String, ErhVariable>()
    private val erdData = LinkedHashMap<String, MutableList<ErdEntry>>()
    private val errors = mutableListOf<String>()
    private val loadedFiles = mutableSetOf<String>()
    private val idDic = IdentifierDictionary()

    /** Loads `.ERH` files from [erhPath] (a directory, in sorted order, or a single file). */
    fun load(erhPath: Path): ErhData {
        macros.clear()
        variables.clear()
        erdData.clear()
        errors.clear()
        loadedFiles.clear()
        idDic.clear()

        val file = erhPath.toFile()
        if (!file.exists()) {
            errors.add("ERH path not found: $erhPath")
            return finish()
        }

        if (file.isDirectory) {
            val erhFiles = file.listFiles { f ->
                f.isFile && f.extension.equals("ERH", ignoreCase = true)
            }?.sortedBy { it.name.lowercase() } ?: return finish()
            for (f in erhFiles) {
                loadErhFile(f.toPath(), f.name)
            }
            val erdFiles = file.listFiles { f ->
                f.isFile && f.extension.equals("ERD", ignoreCase = true)
            }
            if (erdFiles != null) {
                for (f in erdFiles) {
                    loadErdFile(f.toPath(), f.name)
                }
            }
        } else {
            loadErhFile(erhPath, erhPath.fileName.toString())
        }

        return finish()
    }

    private fun finish(): ErhData {
        val arrayIds = variables.values.associate { it.name to it.arrayId }
        return ErhData(
            macros = LinkedHashMap(macros),
            variables = LinkedHashMap(variables),
            arrayIds = arrayIds,
            erdData = LinkedHashMap(erdData.mapValues { it.value.toList() }),
            errors = errors.toList(),
        )
    }

    private fun loadErhFile(path: Path, fileName: String) {
        val key = path.toString()
        if (!loadedFiles.add(key)) return
        val source = Files.readString(path, StandardCharsets.UTF_8)
        var lineNum = 0
        for (rawLine in source.lines()) {
            lineNum++
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty() || trimmed.startsWith(";")) continue
            if (!trimmed.startsWith("#")) {
                errors.add("$fileName:$lineNum: expected # directive")
                continue
            }
            processDirective(trimmed, fileName, lineNum)
        }
    }

    private fun processDirective(line: String, fileName: String, lineNum: Int) {
        val content = line.substringAfter("#").trimStart()
        val spaceIdx = content.indexOfFirst { it.isWhitespace() }
        val keyword = if (spaceIdx >= 0) content.substring(0, spaceIdx).uppercase() else content.uppercase()
        val arg = if (spaceIdx >= 0) content.substring(spaceIdx + 1).trimStart() else ""

        when (keyword) {
            "DEFINE" -> processDefine(arg, fileName, lineNum)
            "DIM", "DIMS" -> processDim(keyword, arg, fileName, lineNum)
            else -> errors.add("$fileName:$lineNum: unrecognized #$keyword directive")
        }
    }

    private fun processDefine(arg: String, fileName: String, lineNum: Int) {
        val spaceIdx = arg.indexOfFirst { it.isWhitespace() }
        val name = if (spaceIdx >= 0) arg.substring(0, spaceIdx) else arg
        val value = if (spaceIdx >= 0) arg.substring(spaceIdx + 1).trim() else ""

        if (name.isBlank()) {
            errors.add("$fileName:$lineNum: #DEFINE needs a name")
            return
        }

        macros[name] = ErhMacro(name, value)
        idDic.addMacro(name, value)
    }

    private fun processDim(keyword: String, arg: String, fileName: String, lineNum: Int) {
        val isString = keyword == "DIMS"
        var rest = arg.trimStart()

        // Strip optional keywords: CONST, GLOBAL, SAVEDATA, CHARADATA
        while (true) {
            val upper = rest.uppercase()
            when {
                upper.startsWith("CONST ") -> rest = rest.substring(6).trimStart()
                upper.startsWith("GLOBAL ") -> rest = rest.substring(7).trimStart()
                upper.startsWith("SAVEDATA ") -> rest = rest.substring(9).trimStart()
                upper.startsWith("CHARADATA ") -> rest = rest.substring(10).trimStart()
                else -> break
            }
        }

        if (rest.isBlank()) {
            errors.add("$fileName:$lineNum: #$keyword needs a variable name")
            return
        }

        val name: String
        val sizes = mutableListOf<Int>()

        // Bracket notation: NAME[5][3]
        val bracketMatch = Regex("""^([A-Za-z_][\w]*?)\[(\d+)\]""").find(rest)
        if (bracketMatch != null) {
            name = bracketMatch.groupValues[1]
            sizes.add(bracketMatch.groupValues[2].toInt())
            var remaining = rest.substring(bracketMatch.range.last + 1)
            val contRegex = Regex("""^\[(\d+)\]""")
            while (true) {
                val m = contRegex.find(remaining) ?: break
                sizes.add(m.groupValues[1].toInt())
                remaining = remaining.substring(m.range.last + 1)
            }
        } else {
            // Comma notation or bare name: NAME, SIZE1, SIZE2  or  NAME
            val parts = rest.split(",").map { it.trim() }
            name = parts[0]
            if (parts.size > 1) {
                for (i in 1 until parts.size) {
                    val part = parts[i]
                    if (part.contains("=")) break // initial values: stop reading sizes
                    val size = part.toIntOrNull()
                    if (size == null || size <= 0) {
                        errors.add("$fileName:$lineNum: invalid array size '$part'")
                        return
                    }
                    sizes.add(size)
                }
            }
            if (sizes.isEmpty()) sizes.add(1)
        }

        if (name.isBlank()) {
            errors.add("$fileName:$lineNum: #$keyword needs a variable name")
            return
        }

        val arrayId = idDic.addVariable(name)
        variables[name] = ErhVariable(name, isString, sizes.size, sizes.toIntArray(), arrayId)
    }

    private fun loadErdFile(path: Path, fileName: String) {
        val erdFileName = path.fileName.toString()
        val nameWithoutExt = if (erdFileName.lowercase().endsWith(".erd")) erdFileName.dropLast(4) else erdFileName
        val atIdx = nameWithoutExt.lastIndexOf('@')
        val arrayName = if (atIdx >= 0) nameWithoutExt.substring(0, atIdx) else nameWithoutExt

        val entries = mutableListOf<ErdEntry>()
        var lineNum = 0
        for (rawLine in Files.readString(path, StandardCharsets.UTF_8).lines()) {
            lineNum++
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val parts = trimmed.split(",", limit = 2)
            if (parts.size < 2) {
                errors.add("$fileName:$lineNum: invalid .ERD line")
                continue
            }
            val index = parts[0].trim().toIntOrNull()
            if (index == null) {
                errors.add("$fileName:$lineNum: invalid .ERD index '${parts[0]}'")
                continue
            }
            entries.add(ErdEntry(index, parts[1].trim()))
        }

        erdData[arrayName] = entries
    }
}
