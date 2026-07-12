# Shadow Client v0.6.0

A client-side Fabric mod for **Minecraft 1.21.11** and Java 21.

## Phase 2 highlights

- Compact Right Shift screen titled **MODS**
- Search, top tabs, sidebar categories, 4×2 cards and paging
- Only internally implemented modules appear in the menu
- Every visible module opens a dedicated settings page
- Drag-and-drop HUD editor with saved positions and scale
- Live account name and skin on the home screen
- Home FPS/Ping panel removed
- All five home utility icons display **Coming Soon**
- Phase 1 sharp background, loading screen, hover animation and visibility toggle preserved
- No Shadow screen calls Minecraft framebuffer blur

## Requirements

- Minecraft 1.21.11
- Fabric Loader 0.19.2 or newer compatible release
- Fabric API for Minecraft 1.21.11
- Java 21

Optional performance mods such as Sodium, Lithium, ModernFix and ImmediatelyFast are detected, but they are not required for the visible Shadow modules.

## Build

Use the included GitHub Actions workflow at:

```text
.github/workflows/build.yml
```

The verified artifact is uploaded as `ShadowClientV2-v0.6.0-phase2-mods-hud-editor`.
