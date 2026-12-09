# Spec Delta

## Purpose

Loads and manages graphics resources: sprites (CHARA.CSP), backgrounds, and G* graphics buffers with cropping, matching `GraphicsImage.cs`, `AppContents.cs`, `CroppedImage.cs`, `resources.rs`, `gfx/`.

## ADDED Requirements

### Requirement: Sprite/background loading from CSV
The system SHALL load GRAPHICS.CSV (or SPRITE.CSV) mapping ID → file path, load textures via libGDX, and cache `TextureRegion` for rendering.

#### Scenario: Sprite loaded by ID
- **WHEN** GRAPHICS.CSV has "1,chara.png" and HTML_PRINT uses <IMG NO=1>
- **THEN** texture for chara.png loaded; ImageSegment uses it

#### Scenario: Missing file handled
- **WHEN** CSV references non-existent file
- **THEN** logs warning; uses placeholder transparent texture

### Requirement: G* graphics buffers
The system SHALL manage 100+ G* buffers (G0-G99+) as mutable render targets: clear, draw sprite, draw text, draw shape, copy between buffers, per `GraphicsImage.cs`.

#### Scenario: G buffer created on first use
- **WHEN** VM executes GSET 1, 100, 100
- **THEN** G1 allocated as 100x100 render target

#### Scenario: Drawing to G buffer
- **WHEN** VM executes GDRAW 1, 10, 10, 2 (draw sprite 2 at 10,10 on G1)
- **THEN** sprite 2 drawn onto G1's texture

#### Scenario: G buffer used as sprite
- **WHEN** HTML_PRINT <IMG G=1>
- **THEN** G1's texture used as image source

### Requirement: Cropping/clipping
The system SHALL support `CroppedImage`: sub-rectangle of a texture (for character spritesheets), per `CroppedImage.cs`.

#### Scenario: Cropped sprite rendered
- **WHEN** character sprite at (0,0,64,64) in sheet
- **THEN** only that region drawn

### Requirement: Resource disposal
All textures/render targets SHALL be disposed on game exit or resource reload.

#### Scenario: Clean disposal
- **WHEN** application exits
- **THEN** all Texture, FrameBuffer disposed; no GPU leaks