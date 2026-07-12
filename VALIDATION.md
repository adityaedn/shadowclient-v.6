# Validation — v0.6.0

Completed locally:

- Java 21 parser pass over all source files; no Java syntax errors found
- GitHub Actions YAML parse
- Fabric metadata and mixin JSON parse
- Required source/resource presence checks
- PNG signature and dimension checks
- UTF-8 BOM scan
- Version consistency checks
- Confirmed no `applyBlur(` calls in home, loading, MODS, settings or HUD-editor screens
- Confirmed MODS filters out non-implemented modules
- Audited 62 visible standalone modules: 21 HUD, 10 Visuals, 2 PvP information, 4 Utility and 25 Performance
- Confirmed the 6 external integrations and 2 blocked entries do not appear as usable cards
- Confirmed home utility buttons all use Coming Soon
- Confirmed baked home FPS/Ping and Not Logged In panels were removed
- Confirmed source ZIP integrity and SHA-256 generation

The complete Fabric Loom compilation is performed by the included GitHub Actions workflow because the local artifact environment does not contain the Minecraft/Fabric dependency cache.
