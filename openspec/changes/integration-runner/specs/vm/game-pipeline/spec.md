# Spec Delta

## Purpose

Loads a game directory (ERB + ERH + CSV) into one assembled VM and runs it: the startup assembly, a headless runner, suite-level `OK`/`NG` reporting, and QUIT→game-state plumbing. This is the capability that turns the individually tested engine pieces (loader, function compiler, VM, console model, input handler) into a runnable game pipeline, and it is the harness the TEST.ERB / compat SYSTEM.ERB acceptance runs use.

## ADDED Requirements

### Requirement: Game directory assembly
The system SHALL load a game directory into a single assembled VM: ERB functions through the ERB loader, ERH macros/user variables/`.ERD` data into the variable store, and the game's CSV tables (VariableSize, GAMEBASE, name tables, character templates) into the store, all sharing one `VariableStore` and one VM instance with a lazily compiling function table.

#### Scenario: Sample game directory assembles
- **WHEN** the pipeline loads `sample/` (its `ERB/`, `ERH`, and `CSV/` files)
- **THEN** one VM holds every `@`-function from the ERB tree, the ERH-declared variables exist in the store, and the store's name tables and GAMEBASE data are populated, with no load errors

#### Scenario: One shared VM instance
- **WHEN** the application assembles the pipeline
- **THEN** the game-flow manager, system procedure layer, and console output all operate on the same VM instance and variable store (no disconnected duplicate VMs)

### Requirement: Headless runner
The system SHALL provide a non-GUI entry point that assembles the pipeline from a game directory, executes a named entry function, and surfaces the console output as inspectable text — so suites and tests can drive a full game load without a window.

#### Scenario: Run an entry function headlessly
- **WHEN** the runner executes `@MAIN` from a loaded game directory
- **THEN** the console text the run produced is available for inspection and the run's result/quit flags are returned

#### Scenario: Compile failure is reported, not fatal to the harness
- **WHEN** one function in the game fails to compile
- **THEN** the runner reports that function's compile error and every other function remains runnable

### Requirement: Suite check reporting
The system SHALL surface a suite run's per-check results — each `CALL CHECK`/`CALL CHECKS` printing `OK <name>` or `NG <name>` — and the compat runner's final summary line `=== A checks; B passed, C failed ===`, so acceptance can assert on counts.

#### Scenario: TEST.ERB self-test run
- **WHEN** `sample/ERB/TEST.ERB` runs to completion under the headless runner
- **THEN** every check prints either `OK <name>` or `NG <name>` and the set of failing names is derivable from the output

#### Scenario: Compat suite summary
- **WHEN** `compat/ERB/SYSTEM.ERB` runs to completion
- **THEN** the output ends with the `=== A checks; B passed, C failed ===` summary line reflecting the actual counts

### Requirement: QUIT drives the game state
The system SHALL convert a run's `Execution.quit` signal into the game-flow `QUIT` state transition, so a script's `QUIT` returns the game to the title flow instead of being ignored.

#### Scenario: Script quits to title
- **WHEN** a running function executes `QUIT`
- **THEN** the game-flow state machine performs its QUIT transition

### Requirement: Deferred directives apply where suites need them
The system SHALL give the previously accepted-and-dropped in-function directives their suite-relevant semantics: `#LOCALSIZE`/`#LOCALSSIZE` resize that function's LOCAL/LOCALS instances, `#DIM` initializers seed values (including `CONST`), `#DIM`/`#DIMS` `REF` parameters declare reference variables, and `[IF_DEBUG]`/`[IF_NDEBUG]` condition on the debug build flag.

#### Scenario: #LOCALSIZE resizing
- **WHEN** a function declares `#LOCALSIZE 3` and indexes `LOCAL:2`
- **THEN** the access succeeds against that function's resized instance

#### Scenario: #DIM initializer
- **WHEN** a function declares `#DIM CONST HDR_CONST = 7`
- **THEN** reading `HDR_CONST` yields 7
