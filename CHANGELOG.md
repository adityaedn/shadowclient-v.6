# Shadow Client v0.6.0

## Phase 2 — MODS menu and HUD editor

### Right Shift menu
- Renamed the screen title to **MODS**.
- Rebuilt it as a compact centered 460×270 glass window.
- Added working top navigation, category filters, search and pagination.
- Added a 4×2 module-card grid.
- Hidden external, blocked and placeholder modules from the visible menu.
- Added a real Client Settings page instead of mapping the Settings tab to Utility.

### Module settings
- Every visible module now opens a dedicated settings screen.
- HUD modules support scale, background and text-shadow settings.
- Zoom supports configurable FOV.
- FPS cap, render distance and simulation distance support configurable values.
- Binary modules still receive their own information/toggle page.

### HUD editor
- Added drag-and-drop positioning for all internal HUD elements.
- Added enable/disable, reset selected and reset-all controls.
- Positions use normalized coordinates and persist across resolutions and restarts.
- Disabled elements remain visible as faded previews while editing.

### Home screen
- Replaced the baked Not Logged In card with the live Minecraft account name.
- Added the account skin head with a safe fallback icon.
- Removed the baked FPS/Ping panel.
- Changed all five utility icons to a Coming Soon notification.
- Preserved the sharp background, hover effects and visibility toggle.

### Performance and stability
- Added persistent module settings and HUD layout sections to `shadowclient.json`.
- Low Power UI now switches glass rendering to a real reduced-draw-call path.
- No Phase 1 or Phase 2 screen requests framebuffer blur.
- Right Shift closes MODS, module settings, client settings and HUD editor safely.
