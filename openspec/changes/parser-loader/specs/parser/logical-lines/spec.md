# Spec Delta

## Purpose

Processes raw token stream into logical lines by handling line continuation, FORM string parsing, and multi-line statement joining, matching Emuera.EM's `LogicalLineParser.cs` and `Script/Data/StrForm.cs`.

## ADDED Requirements

### Requirement: Line continuation with underscore
The parser SHALL join lines ending with `_` (underscore) into a single logical line, per Emuera's line continuation syntax.

#### Scenario: Continued lines joined
- **WHEN** source has "A = 1 _\n+ 2"
- **THEN** single logical line: "A = 1 + 2"

#### Scenario: Continuation in string literal
- **WHEN** source has "\"Hello _\nWorld\""
- **THEN** string literal preserved across continuation

### Requirement: FORM string parsing
The parser SHALL parse FORM strings (backtick-delimited) into structured format with embedded expressions, per `StrForm.cs` format: `FORM:` header, field definitions, expression placeholders.

#### Scenario: Simple FORM string
- **WHEN** source contains "`FORM: NAME = %NAME%`"
- **THEN** parsed as FormString with header "NAME = " and placeholder %NAME%

#### Scenario: FORM with multiple fields
- **WHEN** source contains "`FORM: HP=%HP%/MP=%MP%`"
- **THEN** parsed with two placeholders %HP%, %MP%

#### Scenario: Nested FORM expressions
- **WHEN** FORM contains `%EXPR(1+2)%`
- **THEN** placeholder marked as expression to evaluate at print time

### Requirement: Multi-line statement joining
The parser SHALL join statements split across lines without continuation where Emuera allows (e.g., after comma in argument lists, after operators).

#### Scenario: Argument list continuation
- **WHEN** source has "CALL FUNC(1,\n2)"
- **THEN** single logical line: "CALL FUNC(1,2)"

### Requirement: Logical line numbering
Each logical line SHALL map back to original source line range for error reporting.

#### Scenario: Error maps to original lines
- **WHEN** error in joined logical line from lines 5-7
- **THEN** error reports "lines 5-7"