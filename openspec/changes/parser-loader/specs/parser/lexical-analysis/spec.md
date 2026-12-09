# Spec Delta

## Purpose

Tokenizes eraBasic source code into a stream of tokens (keywords, identifiers, literals, operators, FORM strings) matching Emuera.EM's `LexicalAnalyzer.cs` and emuera-tty's `parser.rs` tokenization rules.

## ADDED Requirements

### Requirement: Keyword recognition
The lexer SHALL recognize all Emuera.EM keywords (IF, ELSE, ENDIF, FOR, NEXT, WHILE, WEND, CALL, JUMP, RETURN, TRY, CATCH, ENDTRY, PRINT, PRINTBUTTON, HTML_PRINT, SAVEDATA, LOADDATA, GETTIME, QUIT, DIM, DEFINE, etc.) as distinct token types, case-insensitive per Emuera convention.

#### Scenario: Keyword tokenized correctly
- **WHEN** source contains "IF A > 0 THEN"
- **THEN** tokens: IF, IDENT(A), GT, INT(0), THEN

#### Scenario: Case-insensitive keywords
- **WHEN** source contains "if a > 0 then"
- **THEN** tokens: IF, IDENT(A), GT, INT(0), THEN

### Requirement: Identifier tokenization
The lexer SHALL tokenize identifiers (variable names, labels, function names) allowing Japanese characters, underscores, digits (not first), per Emuera's identifier rules in `LexicalAnalyzer.cs`.

#### Scenario: Japanese identifier tokenized
- **WHEN** source contains "変数 = 1"
- **THEN** token: IDENT("変数")

#### Scenario: Label identifier with @ prefix
- **WHEN** source contains "@LABEL"
- **THEN** token: LABEL("LABEL")

### Requirement: Literal tokenization
The lexer SHALL tokenize integer literals, string literals (double-quoted, with escape sequences), and FORM string literals (backtick-delimited).

#### Scenario: Integer literal
- **WHEN** source contains "123"
- **THEN** token: INT(123)

#### Scenario: String literal with escapes
- **WHEN** source contains "\"Hello\\nWorld\""
- **THEN** token: STR("Hello\nWorld")

#### Scenario: FORM string literal
- **WHEN** source contains "`FORM: ...`"
- **THEN** token: FORM("FORM: ...")

### Requirement: Operator tokenization
The lexer SHALL tokenize all operators: +, -, *, /, %, ^, =, <>, <, >, <=, >=, AND, OR, XOR, NOT, & (string concat), . (member access).

#### Scenario: Comparison operators
- **WHEN** source contains "A <> B"
- **THEN** tokens: IDENT(A), NE, IDENT(B)

#### Scenario: Logical operators
- **WHEN** source contains "A AND B OR C"
- **THEN** tokens: IDENT(A), AND, IDENT(B), OR, IDENT(C)

### Requirement: Comment and whitespace handling
The lexer SHALL skip single-line comments (starting with ' or //) and whitespace, preserving line numbers for error reporting.

#### Scenario: Comment skipped
- **WHEN** source contains "' comment\nA = 1"
- **THEN** tokens: IDENT(A), ASSIGN, INT(1) at line 2

### Requirement: Token position tracking
Each token SHALL carry source position (file, line, column) for error messages matching Emuera's error format.

#### Scenario: Error position accurate
- **WHEN** syntax error at line 10, column 5
- **THEN** error message references line 10, column 5