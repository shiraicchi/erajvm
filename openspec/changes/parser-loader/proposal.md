# Proposal

## Why

EraJVM needs a parser/loader subsystem that reads ERB/ERH files, handles `#DEFINE`/`#DIM`/`.ERD`, tokenizes eraBasic source, parses expressions and FORM strings, resolves labels, and produces the AST/Instruction input for the VM. This must match Emuera.EM's loading order, `[SKIPSTART]`/`[IF]` conditional compilation, and label resolution exactly for script compatibility.

## What Changes

- Implement lexical analyzer (tokenizer) for eraBasic syntax
- Implement logical line parser (line joining, FORM strings)
- Implement ERB loader with file order, `[SKIPSTART]`/`[IF]` handling, label resolution
- Implement ERH loader for `#DEFINE`, `#DIM`, `.ERD` files with creation order semantics
- Implement expression parser (operators, precedence, function calls)
- Implement argument parser for command statements
- CSV loading for name tables, VariableSize, GAMEBASE

## Capabilities

### New Capabilities

- `parser/lexical-analysis`: Tokenizing eraBasic source into tokens (keywords, identifiers, literals, operators, FORM strings)
- `parser/logical-lines`: Line joining, continuation, FORM string parsing per `StrForm.cs`
- `parser/erb-loader`: ERB file loading order, conditional compilation (`[SKIPSTART]`/`[IF]`), label dictionary construction
- `parser/erh-loader`: `#DEFINE` constants, `#DIM` array declarations (creation order), `.ERD` include files
- `parser/expression`: Expression parsing with operator precedence, function calls, variable references
- `parser/arguments`: Command argument parsing per `FunctionArgType` and `ArgumentBuilder`
- `parser/csv-loader`: CSV loading for constant data, name tables, VariableSize, GAMEBASE

### Modified Capabilities

None (greenfield)

## Impact

- New Kotlin module: `erajvm.parser` and `erajvm.loader`
- Dependencies: Kotlin stdlib, CSV parsing (kotlinx-csv or custom)
- Output feeds `erajvm.vm` (CompiledFunction, label indices, variable codes)
- Reference sources:
  - Emuera.EM: `Script/Parser/LexicalAnalyzer.cs`, `LogicalLineParser.cs`, `Script/Data/StrForm.cs`, `Script/Loader/ErbLoader.cs`, `Script/Loader/ErhLoader.cs`, `Script/Data/LabelDictionary.cs`, `Script/Statements/Expression/ExpressionParser.cs`, `Script/Statements/Function/Creator.cs`, `Script/Statements/ArgumentBuilder.cs`, `Script/Data/ConstantData.cs`, `Script/Data/GameBase.cs`
  - emuera-tty: `parser.rs`, `loader.rs`, `expr.rs`, `csvdata.rs`, `vm/builtins.rs` (COMMANDS/FUNCTIONS tables)