package com.shadowclient.module;

/**
 * Safety label used by Shadow's multiplayer-safe mode.
 * SAFE modules are visual/HUD only. CAUTION modules may be disallowed by some
 * server rules even though they do not modify packets. BLOCKED modules are
 * disabled automatically in multiplayer while Safe Mode is enabled.
 */
public enum ModuleRisk {
    SAFE("Safe"),
    CAUTION("Check server rules"),
    BLOCKED_MULTIPLAYER("Singleplayer only");

    private final String label;

    ModuleRisk(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
