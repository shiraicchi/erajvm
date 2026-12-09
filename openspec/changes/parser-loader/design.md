# Design

## Context

Greenfield parser/loader for eraBasic. References:
- Emuera.EM: `Script/Parser/LexicalAnalyzer.cs`, `LogicalLineParser.cs`, `Script/Data/StrForm.cs`, `Script/Loader/ErbLoader.cs`, `Script/Loader/ErhLoader.cs`, `Script/Data/LabelDictionary.cs`, `Script/Statements/Expression/ExpressionParser.cs`, `Script/Statements/Function/Creator.cs`, `Script/Statements/ArgumentBuilder.cs`, `Script/Data/ConstantData.cs`, `Script/Data/GameBase.cs`
- emuera-tty: `parser.rs`, `loader.rs`, `expr.rs`, `csvdata.rs`

Feeds `erajvm.vm` with `CompiledFunction`, label indices, variable codes, constant tables.

## Goals / Non-Goals

**Goals:**
- Lexical analysis matching Emuera tokenization (Japanese identifiers, FORM strings)
- Logical line processing (continuation, FORM parsing)
- ERB loading with conditional compilation and label dictionary
- ERH loading with `#DEFINE`/`#DIM`/`.ERD` and creation order
- Expression parser with Emuera precedence
- Argument parser per command table
- CSV loading for name tables, VariableSize, GAMEBASE

**Non-Goals:**
- VM execution (separate change: core-vm-interpreter)
- libGDX frontend (separate change: console-frontend)
- Config system (separate change: config-system)

## Decisions

### 1. Package structure: `erajvm.parser` + `erajvm.loader`
**Rationale**: Separate tokenization/parsing (parser) from file loading/ordering (loader). Mirrors Emuera's `Script/Parser` vs `Script/Loader`.

### 2. Lexer: hand-written recursive descent vs generator
**Decision**: Hand-written lexer (like Emuera's `LexicalAnalyzer.cs`).
**Rationale**: Full control over Japanese identifier handling, FORM string backtick parsing, line/column tracking. Generator (ANTLR) adds build complexity for marginal gain.
**Alternative**: ANTLR grammar - rejected; Emuera's lexer is ~500 lines, manageable.

### 3. Token representation: sealed class hierarchy
**Decision**: `sealed interface Token` with data classes per type (`KeywordToken`, `IdentToken`, `IntToken`, `StrToken`, `FormToken`, `OperatorToken`, `EofToken`).
**Rationale**: Type-safe pattern matching in parser; carries position info.

### 4. Logical line parser: separate pass after lexer
**Decision**: Lexer produces raw tokens with line info; `LogicalLineParser` consumes tokens and emits `LogicalLine` objects with joined content and original line ranges.
**Rationale**: Separates concerns; allows FORM string parsing to see full logical line.

### 5. FORM string: parsed to `FormString` AST
**Decision**: `FormString` with `segments: List<FormSegment>` where `FormSegment` = `Literal(text)` | `Placeholder(expr: ExprAst)`.
**Rationale**: Matches `StrForm.cs` structure; enables deferred evaluation at PRINT time.

### 6. Expression parser: Pratt parser (precedence climbing)
**Decision**: Pratt parser for expressions (like emuera-tty's `expr.rs`).
**Rationale**: Clean handling of precedence/associativity; extensible for new operators; ~100 lines.

### 7. ERB loader: two-phase (collect definitions, then resolve)
**Decision**: Phase 1: parse all files, collect function/label defs, build label dictionary. Phase 2: compile function bodies to VM instructions (delegates to VM's FunctionCache).
**Rationale**: Handles forward references; matches Emuera's label resolution.

### 8. ERH loader: single pass with ordered maps
**Decision**: `LinkedHashMap` for `#DEFINE` constants and `#DIM` arrays to preserve declaration order. `.ERD` files processed recursively, merged into same maps.
**Rationale**: Creation order critical for array IDs in save format.

### 9. CSV loader: custom parser (no external dep)
**Decision**: Hand-written CSV parser handling quoted fields, escaped quotes, variable column counts.
**Rationale**: Emuera's CSV format has quirks (Shift-JIS, specific column layouts); external libs add weight and may not match.
**Alternative**: kotlinx-csv - rejected; encoding detection and Emuera quirks need custom handling.

### 10. Argument parsing: table-driven from command definitions
**Decision**: `CommandTable` maps command name -> `List<ArgType>`. `ArgumentParser` uses this to parse each command's args per `FunctionArgType`.
**Rationale**: Centralizes command signatures; matches Emuera's `BuiltInFunctionCode.cs` + `ArgumentBuilder.cs`.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| Japanese identifier edge cases | Test with actual game ERBs; use Emuera's test suite `compat/` |
| FORM string nested expressions | Implement FormString.eval(context) that delegates to expression evaluator |
| Conditional compilation nesting | Track skip/if depth with stack; test deeply nested [SKIPSTART]/[IF] |
| Array ID drift from creation order | Use LinkedHashMap for #DIM; assert IDs match Emuera on sample game |
| CSV encoding detection failures | Implement BOM check + heuristic; fallback to Shift-JIS for .CSV files |
| Expression precedence bugs | Property test: random expressions vs Emuera reference evaluator |
| Label resolution across files | Two-phase load; verify with multi-file test game |