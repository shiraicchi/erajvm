# Spec Delta

## Purpose

Game-data integration: ERH variables/macros in the store and compiler, CSV name tables and character templates, CSV-name indexing, and `GAMEBASE_*` accessors — the layer that lets scripts address variables by CSV name (`ABL:1:技巧`), see game-declared constants (`#DEFINE`, ERH `#DIM`), and add characters from `CHARA*.csv` templates.

## ADDED Requirements

### Requirement: ERH variables and macros reach the compiler and store
The system SHALL load `.ERH` headers with the game and apply them: ERH-declared `#DIM`/`#DIMS` variables (including `GLOBAL`/`SAVEDATA`/`CHARADATA`/`CONST` variants) are declared in the variable store in creation order, ERH `#DEFINE` macros expand at use sites, and `.ERD` initial data (including per-dimension `NAME@n.ERD` files) populates the declared variables.

#### Scenario: ERH #DIM usable in ERB functions
- **WHEN** `DIM.ERH` declares `#DIM CHECKCOUNT` and an ERB function references `CHECKCOUNT`
- **THEN** the reference resolves to the ERH variable and persists across calls

#### Scenario: ERD initial data
- **WHEN** an ERH variable declares dimensions with `盤面@1.ERD`-style data files
- **THEN** the named entries populate the declared array's elements

### Requirement: CSV name tables at startup
The system SHALL load the game's CSV tables into the store at startup: VariableSize overrides, GAMEBASE fields, and the name tables (CHARA, ITEM, SKILL, ABL, TALENT, EXP, MARK, PALAM, …), matching Emuera's filename resolution (case-insensitive names, per-character `CHARA0.csv`/`Chara0.csv` template files).

#### Scenario: Lowercase sample filenames load
- **WHEN** a game's CSV directory uses `Chara0.csv`, `Item.csv`, `Abl.csv` naming
- **THEN** the name tables and character templates load without errors

### Requirement: Character templates feed ADDCHARA
The system SHALL create characters from the loaded `CHARA*.csv` templates: `ADDCHARA n` initializes the new character's NAME/CALLNAME, numeric variables, and flag/talent values from template `n`, as Emuera's `CharacterData` constructor does.

#### Scenario: ADDCHARA from template
- **WHEN** `ADDCHARA 0` runs against a game whose template 0 names 博麗霊夢 with seeded ABL values
- **THEN** `NAME:0` reads 博麗霊夢 and the seeded values are present

### Requirement: CSV-name indexing
The system SHALL resolve array indices written as CSV names at compile time: `ABL:1:技巧`, `FLAG:周回数`, `BASE:TARGET:体力`, and string-variable forms address the element the name table maps the name to (unknown name = compile error, as in Emuera).

#### Scenario: Name index on a character variable
- **WHEN** a script reads `ABL:1:技巧` and the ABL name table maps 技巧 to index 10
- **THEN** the read addresses `ABL:1:10`

#### Scenario: Unknown CSV name
- **WHEN** a script references `FLAG:存在しない名前`
- **THEN** compilation fails naming the unknown name

### Requirement: CSV accessor functions and GAMEBASE
The system SHALL implement the `CSVNAME`/`CSVCALLNAME`/`CSVNICKNAME`/`CSVBASE`/`CSVABL`/`CSVTALENT`/`CSVCFLAG`/`CSVCSTR`/`EXISTCSV` accessor family over the loaded templates, and `GAMEBASE_*` expression functions returning the loaded GAMEBASE.CSV fields (title, author, version, …) instead of stubs.

#### Scenario: GAMEBASE title
- **WHEN** a game's GAMEBASE.CSV declares タイトル and a script reads `GAMEBASE_TITLE`
- **THEN** the declared title string is returned

#### Scenario: CSVNAME lookup
- **WHEN** `CSVNAME(0)` is evaluated with template 0 loaded
- **THEN** template 0's name is returned
