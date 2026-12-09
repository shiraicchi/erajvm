# Spec Delta

## Purpose

Defines the settings window structure (tabs, groups, fields) for UI rendering, matching Emuera's `ConfigDialog.cs` layout and emuera-tty's `tty/gamecfg.rs`.

## ADDED Requirements

### Requirement: Tab hierarchy
The model SHALL define tabs: General, Display, Sound, Input, Game, System, Compatibility, Advanced — matching Emuera's ConfigDialog tabs.

#### Scenario: Tabs match Emuera
- **WHEN** settings model inspected
- **THEN** 8 tabs in correct order with correct Japanese/English labels

### Requirement: Field groups per tab
Each tab SHALL contain logical groups (e.g., Display tab: Window, Font, Graphics groups) with fields referencing config keys.

#### Scenario: Display tab has Window group
- **WHEN** Display tab groups listed
- **THEN** includes Window group with WINDOW_WIDTH, WINDOW_HEIGHT, FULLSCREEN fields

### Requirement: Field metadata for UI
Each field SHALL expose: config key code, label (JP/EN), input type (slider, checkbox, dropdown, text, file picker), min/max/step (for sliders), options (for dropdowns), tooltip (JP/EN).

#### Scenario: Slider field has range
- **WHEN** field for SOUND_VOLUME
- **THEN** inputType=SLIDER, min=0, max=100, step=1

#### Scenario: Dropdown field has options
- **WHEN** field for FONT_NAME
- **THEN** inputType=DROPDOWN, options=[system fonts]

### Requirement: Validation rules per field
Fields SHALL declare validation: required, pattern (regex), custom validator (e.g., path exists).

#### Scenario: Path field validates existence
- **WHEN** field for GAME_DATA_PATH
- **THEN** validator checks directory exists