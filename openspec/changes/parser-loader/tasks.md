# Tasks

## 1. Project Setup & Scaffolding

- [x] 1.1 Create `erajvm.parser` and `erajvm.loader` packages; verify Gradle builds — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs

## 2. Lexical Analysis (parser/lexical-analysis)

- [x] 2.1 Define `Token` sealed interface and all token data classes with position (file, line, column) — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs
- [x] 2.2 Implement `Lexer` class: `tokenize(source: String, fileName: String): List<Token>` — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs
- [x] 2.3 Implement keyword recognition (all Emuera keywords from `BuiltInFunctionCode.cs`); case-insensitive — file: references/emuera-em/Emuera/Runtime/Script/Statements/BuiltInFunctionCode.cs
- [x] 2.4 Implement identifier tokenization: Japanese chars, underscores, digits (not first) — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs
- [x] 2.5 Implement integer literal tokenization — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs
- [x] 2.6 Implement string literal tokenization with escapes (`\n`, `\t`, `\"`, `\\`) — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs
- [x] 2.7 Implement FORM string tokenization (backtick-delimited, raw content) — file: references/emuera-em/Emuera/Runtime/Script/Data/StrForm.cs
- [x] 2.8 Implement operator tokenization (all operators from `OperatorCode.cs`) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/OperatorCode.cs
- [x] 2.9 Implement comment skipping (`'` and `//`) and whitespace handling — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs
- [x] 2.10 Write lexer unit tests; verify against `sample/` and `compat/` token streams — file: sample/ERB/TEST.ERB

## 3. Logical Lines (parser/logical-lines)

- [x] 3.1 Define `LogicalLine` data class: `tokens`, `originalLineRange: IntRange` — file: references/emuera-em/Emuera/Runtime/Script/Parser/LogicalLineParser.cs
- [x] 3.2 Implement `LogicalLineParser`: consumes tokens, handles `_` continuation — file: references/emuera-em/Emuera/Runtime/Script/Parser/LogicalLineParser.cs
- [x] 3.3 Implement FORM string parsing to `FormString` AST (`segments: List<FormSegment>`) — file: references/emuera-em/Emuera/Runtime/Script/Data/StrForm.cs
- [x] 3.4 Implement multi-line joining (after comma, after operators) — file: references/emuera-em/Emuera/Runtime/Script/Parser/LogicalLineParser.cs
- [x] 3.5 Write tests for line continuation, FORM parsing, multi-line joining — file: sample/ERB/TEST.ERB

## 4. Expression Parser (parser/expression)

- [x] 4.1 Define `ExprAst` sealed hierarchy: `BinaryOp`, `UnaryOp`, `Call`, `VarRef`, `ArrayRef`, `CharaVarRef`, `Literal`, `Paren` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.2 Implement Pratt parser with precedence table matching `OperatorCode.cs` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/OperatorCode.cs
- [x] 4.3 Implement binary operators: arithmetic, comparison, logical, concat, power — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.4 Implement unary operators: `-` (negate), `NOT` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.5 Implement function call parsing (built-in + user-defined) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.cs
- [x] 4.6 Implement variable reference parsing (simple, array, character, global) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableParser.cs
- [x] 4.7 Implement parentheses grouping — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.8 Write expression parser tests; property test vs Emuera reference — file: sample/ERB/TEST.ERB

## 5. Argument Parser (parser/arguments)

- [x] 5.1 Define `ArgType` enum matching `FunctionArgType.cs` (INT, STR, VAR, ARRAY, LABEL, FORM, EXPR, FUNCTION, CHARA, EVENT) — file: references/emuera-em/Emuera/Runtime/Script/Statements/FunctionArgType.cs
- [x] 5.2 Define `Argument` sealed hierarchy per arg type — file: references/emuera-em/Emuera/Runtime/Script/Statements/Argument.cs
- [x] 5.3 Build `CommandTable` from `BuiltInFunctionCode.cs` mapping command -> `List<ArgType>` — file: references/emuera-em/Emuera/Runtime/Script/Statements/BuiltInFunctionCode.cs
- [x] 5.4 Implement `ArgumentParser.parse(command: String, tokens: List<Token>): List<Argument>` — file: references/emuera-em/Emuera/Runtime/Script/Statements/ArgumentBuilder.cs
- [x] 5.5 Implement `ArgumentBuilder` semantics: EXPR→AST, VAR/ARRAY→ref, LABEL→index — file: references/emuera-em/Emuera/Runtime/Script/Statements/ArgumentBuilder.cs
- [x] 5.6 Handle optional args and varargs per command flags — file: references/emuera-em/Emuera/Runtime/Script/Statements/BuiltInFunctionCode.cs
- [x] 5.7 Write argument parser tests for each command type — file: sample/ERB/TEST.ERB

## 6. ERB Loader (parser/erb-loader)

- [x] 6.1 Implement `ErbLoader.load(gameDir: Path): LoadResult` with two-phase design — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErbLoader.cs
- [x] 6.2 Phase 1: Load system ERBs first, then game ERBs in directory order — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErbLoader.cs
- [x] 6.3 Implement `@INCLUDE` / `#INCLUDE` directive processing — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErbLoader.cs
- [x] 6.4 Implement `[SKIPSTART]`/`[SKIPEND]` conditional compilation — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErbLoader.cs
- [x] 6.5 Implement `[IF]`/`[ELSE]`/`[ENDIF]` with `#DEFINE` constant evaluation — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErbLoader.cs
- [x] 6.5 Build `LabelDictionary`: label -> (file, line, functionContext) — file: references/emuera-em/Emuera/Runtime/Script/Data/LabelDictionary.cs
- [x] 6.7 Parse function definitions (`FUNC`...`ENDFUNC`) with parameters — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErbLoader.cs
- [x] 6.8 Phase 2: Delegate function bodies to VM `FunctionCache` for compilation — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 6.9 Write ERB loader tests; verify label dict matches Emuera on `sample/` — file: sample/ERB/TEST.ERB

## 7. ERH Loader (parser/erh-loader)

- [x] 7.1 Implement `ErhLoader.load(erhPath: Path): ErhData` (constants, arrays, identifiers) — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErhLoader.cs
- [x] 7.2 Parse `#DEFINE NAME VALUE` (int/string); store in `LinkedHashMap` for order — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErhLoader.cs
- [x] 7.3 Parse `#DIM NAME[SIZE]` and `#DIM NAME[SIZE1][SIZE2]`; assign array IDs by creation order — file: references/emuera-em/Emuera/Runtime/Script/Data/UserDefinedVariable.cs
- [x] 7.4 Process `.ERD` includes recursively; merge into same maps — file: references/emuera-em/Emuera/Runtime/Script/Loader/ErhLoader.cs
- [x] 7.5 Build `IdentifierDictionary` mapping variable names -> codes/IDs — file: references/emuera-em/Emuera/Runtime/Script/Data/IdentifierDictionary.cs
- [x] 7.6 Write ERH loader tests; verify array IDs match Emuera creation order — file: sample/ERB/TEST.ERB

## 8. CSV Loader (parser/csv-loader)

- [x] 8.1 Implement encoding detection: BOM check, fallback to Shift-JIS for .CSV — file: references/emuera-em/Emuera/Runtime/Utils/EncodingHandler.cs
- [x] 8.2 Implement CSV parser: quoted fields, escaped quotes, variable columns — file: references/emuera-em/Emuera/Runtime/Script/Data/ConstantData.cs
- [x] 8.3 Load CHARA.CSV, ITEM.CSV, SKILL.CSV, etc. into name tables (bidirectional maps) — file: references/emuera-em/Emuera/Runtime/Script/Data/ConstantData.cs
- [x] 8.4 Load GAMEBASE/VARIABLESIZE CSV into `VariableSize` array (scalar/1D/2D) — file: references/emuera-em/Emuera/Runtime/Script/Data/GameBase.cs (done as task 3.8 in `CsvVariableLoader.kt`)
- [x] 8.5 Expose CSV data to VM for `CHARDATA`, `ITEMDATA`, etc. functions — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 8.6 Write CSV loader tests; verify name tables and VariableSize vs Emuera — file: references/emuera-em/Emuera/Runtime/Script/Data/GameBase.cs

## 9. Integration & Compatibility Testing

- [ ] 9.1 Run `sample/ERB/TEST.ERB` — verify parsing produces correct AST for all CHECKs — file: sample/ERB/TEST.ERB
- [ ] 9.2 Run `compat/ERB/SYSTEM.ERB` — verify loader handles all compat test constructs — file: compat/ERB/SYSTEM.ERB
- [ ] 9.3 Cross-check label dictionary, array IDs, constant tables vs Emuera reference — file: references/emuera-em/Emuera/Runtime/Script/Data/LabelDictionary.cs

## Workflow follow-up

- Archive the change after all tasks complete and tests pass.
- Verify the archived result.