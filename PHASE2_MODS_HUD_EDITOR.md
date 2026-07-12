# Phase 2 implementation notes

## Standalone rule

The MODS grid only displays modules whose `implemented` flag is true. External integrations and deliberately blocked features remain registered for compatibility reporting, but they do not appear as fake usable cards.

## Dedicated settings

The Options button opens `ShadowModuleSettingsScreen`. Settings persist through `ModuleSettings` and `ShadowConfig`.

## HUD editor

`ShadowHudEditorScreen` renders editable previews, stores normalized positions through `HudLayoutManager`, and saves on release or close.

## Client settings

The Settings tab opens `ShadowClientSettingsScreen` with Safe Mode, Low Power UI, Discord Presence, HUD Editor and Reset HUD Layout controls.

## Home account

The title screen reads the active Minecraft session username and requests its skin through Minecraft's own skin provider. No account token is read or stored.
