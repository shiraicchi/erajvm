# Spec Delta

## Purpose

Loads CSV data files (CHARA.CSV, ITEM.CSV, SKILL.CSV, etc.) into name tables, variable size tables, and GAMEBASE constant data, matching `Script/Data/ConstantData.cs`, `GameBase.cs`, and emuera-tty's `csvdata.rs`.

## ADDED Requirements

### Requirement: CSV file loading with encoding
The loader SHALL read CSV files with Emuera's encoding detection (Shift-JIS, UTF-8, UTF-16) and BOM handling, per `EncodingHandler.cs`.

#### Scenario: Shift-JIS CSV loaded
- **WHEN** CHARA.CSV in Shift-JIS
- **THEN** characters decoded correctly; Japanese names preserved

#### Scenario: UTF-8 BOM handled
- **WHEN** CSV starts with UTF-8 BOM
- **THEN** BOM stripped; content parsed correctly

### Requirement: Name table construction
The loader SHALL build name-to-index and index-to-name tables for each CSV type (character, item, skill, etc.), per `ConstantData.cs` name dictionaries.

#### Scenario: Character name table
- **WHEN** CHARA.CSV has "0,Protagonist,主角"
- **THEN** nameTable["Protagonist"] = 0; indexTable[0] = "Protagonist"

#### Scenario: Duplicate name error
- **WHEN** CSV has duplicate name in key column
- **THEN** loader reports duplicate name error

### Requirement: VariableSize table from GAMEBASE
The loader SHALL parse GAMEBASE CSV (or VARIABLESIZE.CSV) to populate VariableSize array defining each variable's default size (scalar, 1D array length, 2D array dimensions), per `GameBase.cs`.

#### Scenario: Scalar variable size
- **WHEN** GAMEBASE has "MONEY,1"
- **THEN** VariableSize[MONEY] = 1 (scalar)

#### Scenario: 1D array variable size
- **WHEN** GAMEBASE has "ITEMS,50"
- **THEN** VariableSize[ITEMS] = 50 (1D array length)

#### Scenario: 2D array variable size
- **WHEN** GAMEBASE has "MAP,10,20"
- **THEN** VariableSize[MAP] = (10, 20)

### Requirement: CSV data available to VM
The loader SHALL expose loaded CSV data (name tables, VariableSize, raw rows) to VM for runtime lookups (CHARDATA, ITEMDATA, etc. functions).

#### Scenario: CHARDATA function works
- **WHEN** VM calls CHARDATA(0, "名前")
- **THEN** returns "Protagonist" from CHARA.CSV row 0

#### Scenario: VariableSize used for allocation
- **WHEN** VM allocates global variables
- **THEN** uses VariableSize from GAMEBASE for each variable