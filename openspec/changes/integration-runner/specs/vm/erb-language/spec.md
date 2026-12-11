# Spec Delta

## Purpose

The full eraBasic statement, expression, and built-in-function semantics that Emuera.EM games use beyond the compiler baseline — everything TEST.ERB and compat SYSTEM.ERB exercise that the statement/expression compilers and the built-in dispatcher do not yet support: control-flow completeness, raw-text PRINT/assignment forms, `#FUNCTION` methods, macro expansion, the MAP/DT/XML and graphics function families, and the built-in function backlog.

## ADDED Requirements

### Requirement: Raw-text PRINT and assignment forms
The system SHALL parse Emuera's raw-text argument styles: a `PRINT`-family statement's remaining line is FORM text when unquoted (`PRINTFORML OK  %ARGS%`), and a string variable assignment's right-hand side is read raw to end of line (`LOCALS = 値は{A}です`, `LOCALS = `) — including the `'=` string-expression form.

#### Scenario: Raw-text PRINTFORM
- **WHEN** compiling `PRINTFORML OK  %ARGS%`
- **THEN** the line's text after the command compiles as a FORM string with `ARGS` interpolated

#### Scenario: Raw-text string assignment
- **WHEN** compiling `LOCALS = abc`
- **THEN** `LOCALS` receives the literal text `abc` (no unknown-variable error)

#### Scenario: Single-quote string expression assignment
- **WHEN** compiling `LOCALS '= "a" + STR`
- **THEN** the `'` begins a string-expression assignment, not a comment

### Requirement: Comment and lexer parity
The system SHALL treat `;` as the line comment marker (not `'`), support `e`/`p` numeric suffixes (`3e2`, `3p4`), join lines wrapped in `{}` braces, and apply `[IF_DEBUG]`/`[IF_NDEBUG]` conditionals, matching Emuera's lexical analyzer.

#### Scenario: Semicolon comment
- **WHEN** a line contains `A = 1 ; note`
- **THEN** the comment is stripped and `A` becomes 1

### Requirement: Macro expansion at use sites
The system SHALL expand `#DEFINE` macros (ERB and ERH) wherever the defined name is used in a statement or expression.

#### Scenario: Constant macro
- **WHEN** `MAXCHARA` is defined as `10` and a line compares `MAXCHARA == 10`
- **THEN** the comparison compiles with the macro's value

### Requirement: Control-flow completeness
The system SHALL support `SIF` one-line conditionals, `CONTINUE`/`BREAK` inside loops, `DO`/`LOOP` blocks, `SELECTCASE`/`CASE`/`CASEELSE` (including `CASE a TO b`, `CASE IS op x`, string cases, trailing commas, `BREAK`), and the `CALLFORM`/`GOTOFORM`/`TRYCALL`/`TRYJUMP`/`TRYGOTO`/`TRYCCALL` family with dynamically formed function names, plus `RESTART` and `WAIT` as executable statements.

#### Scenario: SIF runs one statement conditionally
- **WHEN** `SIF ARG` precedes a `PRINTFORML` line
- **THEN** the print executes only when `ARG` is truthy

#### Scenario: SELECTCASE range case
- **WHEN** `SELECTCASE X` includes `CASE 1 TO 3`
- **THEN** the branch runs for every value in 1..3 and skips outside it

#### Scenario: Dynamic CALLFORM
- **WHEN** `CALLFORM ADDTWO{LOCAL % 10 - 3}` is compiled and LOCAL selects a name
- **THEN** the call targets the function the evaluated name names

### Requirement: #FUNCTION methods
The system SHALL support `#FUNCTION`/`#FUNCTIONS` function bodies: `RETURNF`/`RETURNFORM` return their value into the calling expression, and `CALLF` calls without a frame boundary, so user-defined functions compose inside expressions.

#### Scenario: Function method in an expression
- **WHEN** `@SQUARE` is declared with `#FUNCTION` and `RETURNF P_X * P_X`, and an expression calls `SQUARE(5)`
- **THEN** the expression evaluates to 25

### Requirement: Multi-value return and list assignment
The system SHALL support `RETURN 1, 2, 3` depositing successive values into `RESULT:0`, `RESULT:1`, … and list assignment `A:10 = 5, 3, 9, 1` storing successive elements.

#### Scenario: Multi-value RETURN
- **WHEN** a callee executes `RETURN 1, 2, 3` and the caller reads `RESULT:0`…`RESULT:2`
- **THEN** the caller sees 1, 2, 3

### Requirement: Expression completeness
The system SHALL support `++`/`--` in prefix and postfix expression position, `@"…"` interpolated string literals (including nested forms), and the `e`/`p` numeric suffixes inside expressions.

#### Scenario: Increment in expression position
- **WHEN** compiling `LOCAL:1 = LOCAL++ + ++LOCAL`
- **THEN** the increments apply with Emuera's pre/post semantics and the sum uses the observed values

#### Scenario: Interpolated string literal
- **WHEN** an expression contains `@"[%GREET(@"x%>")%]"`
- **THEN** nested interpolation evaluates innermost-first

### Requirement: Data and array statements
The system SHALL support `PRINTDATA`/`DATA`/`ENDDATA` blocks, `VARSET`/`VARSETEX`, `SPLIT`, `SWAP`, and the array operation statements `ARRAYSORT`/`ARRAYSHIFT`/`ARRAYREMOVE`/`ARRAYCOPY` (plus their `MSORT` variant), with Emuera's argument forms.

#### Scenario: VARSET resets an array
- **WHEN** `VARSET A, 0` runs after `A` holds non-zero values
- **THEN** every element of `A` reads 0

### Requirement: Arithmetic and array built-in functions
The system SHALL implement the arithmetic and array expression functions the suites use: variadic `MAX`/`MIN`; `LIMIT`, `INRANGE`, `SIGN`, `CBRT`, `LOG10`, `EXPONENT`, `POWER`; `SUMARRAY`/`MAXARRAY`/`MINARRAY`/`MATCH`/`INRANGEARRAY`; `FINDELEMENT`/`FINDLASTELEMENT`; `GROUPMATCH`/`ALLSAMES`/`NOSAMES`; and the character finders `GETCHARA`/`FINDCHARA`/`FINDLASTCHARA`.

#### Scenario: Variadic MAX
- **WHEN** `MAX(3, 9, 5)` is evaluated
- **THEN** the result is 9

### Requirement: String built-in function semantics
The system SHALL give the string functions Emuera's semantics: `STRCOUNT`/`REPLACE`/`ESCAPE` operate on regular expressions, `STRLENS`/`STRLENSU` count bytes, and `SUBSTRING`/`STRFIND` support start positions and negative-length-to-end handling.

#### Scenario: Regex STRCOUNT
- **WHEN** `STRCOUNT("a+c", "abac")` is evaluated
- **THEN** the pattern matches as a regular expression per Emuera's .NET semantics

### Requirement: Conversion and formatting built-in functions
The system SHALL implement `TOSTR` with Emuera's format strings (`X6`, `D3`, `0000`, `#,0`), plus `TOINT`, `TOUPPER`/`TOLOWER`, `TOFULL`/`TOHALF`, `ISNUMERIC`, `CONVERT`, `MONEYSTR`, `BARSTR`, `UNICODE`/`UNICODEBYTE`, `CHARATU`, `STRFORM`, the `HTML_ESCAPE`-class functions, `ISSKIP`, `GETCONFIG`, and `ENUMFUNCBEGINSWITH`.

#### Scenario: Formatted TOSTR
- **WHEN** `TOSTR(255, "X4")` is evaluated
- **THEN** the result is `00FF`

### Requirement: RAND argument forms and VARSIZE function
The system SHALL support `RAND` with no argument (`RAND:1`-style) and two-argument (`RAND(5,6)`) forms drawing from the SFMT generator, and `VARSIZE("NAME")` as an expression function reporting a variable's dimension lengths.

#### Scenario: Two-argument RAND
- **WHEN** `RAND(5, 6)` is evaluated repeatedly
- **THEN** every result is 5 or 6, drawn from the game's RNG state

### Requirement: MAP, data table, and XML subsystems
The system SHALL implement Emuera's `MAP_*` (create/size/get/set/has/keys/remove/clear/to-XML/from-XML/release), `DT_*` (data table create/select/column/row/get/set/cell accessors), and `XML_*` (document/add-node/set/remove-node/replace/to-string/from-string) function families, including the console `<div>` stand-in rendering behavior data tables rely on.

#### Scenario: MAP round trip
- **WHEN** a script creates a map, sets a key, and reads it back
- **THEN** the stored value is returned and `MAP_HAS` reflects membership

#### Scenario: DT cell access
- **WHEN** a data table is created with columns and rows and `DT_GET` addresses a cell
- **THEN** the stored value is returned

### Requirement: Graphics function set
The system SHALL implement the VM-side graphics buffer and sprite functions (`GCREATE`/`GCREATED`/`GCLEAR`/`GGETCOLOR`/`GWIDTH`/`GDISPOSE`/`GSETPEN`/`GDRAWLINE`/`GDRAWSPRITE`/`GGETTEXTSIZE`, `SPRITECREATE`/`SPRITEDISPOSE`, and the color-matrix argument form) over the resource layer's G-buffer model, so scripts that manipulate graphics buffers run.

#### Scenario: GCREATE and GGETCOLOR
- **WHEN** a script creates a buffer, sets a pen color, draws, and reads a pixel via `GGETCOLOR`
- **THEN** the color set at that position is returned

### Requirement: Global and character file statements
The system SHALL support `SAVEGLOBAL`/`LOADGLOBAL` and `SAVECHARA`/`LOADCHARA`/`CHKCHARADATA`/`FIND_CHARADATA` reading and writing their Emuera-format files.

#### Scenario: Global save round trip
- **WHEN** a script writes globals with `SAVEGLOBAL` and reads them back with `LOADGLOBAL`
- **THEN** the stored values return unchanged
