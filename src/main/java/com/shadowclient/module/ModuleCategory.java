package com.shadowclient.module;

public enum ModuleCategory {
    HUD("HUD"),
    VISUALS("Visuals"),
    PVP("PvP"),
    UTILITY("Utility"),
    PERFORMANCE("Performance");

    private final String displayName;

    ModuleCategory(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
