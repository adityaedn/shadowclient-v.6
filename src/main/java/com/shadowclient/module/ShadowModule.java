package com.shadowclient.module;

public final class ShadowModule {
    private final String id;
    private final String name;
    private final ModuleCategory category;
    private final String description;
    private final boolean implemented;
    private final ModuleRisk risk;
    private boolean enabled;

    public ShadowModule(
            String id,
            String name,
            ModuleCategory category,
            String description,
            boolean enabled,
            boolean implemented,
            ModuleRisk risk
    ) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.enabled = enabled && implemented;
        this.implemented = implemented;
        this.risk = risk;
    }

    public String id() { return id; }
    public String name() { return name; }
    public ModuleCategory category() { return category; }
    public String description() { return description; }
    public boolean enabled() { return enabled; }
    public boolean implemented() { return implemented; }
    public ModuleRisk risk() { return risk; }

    public void setEnabled(boolean enabled) {
        this.enabled = implemented && enabled;
    }

    public void toggle() {
        if (implemented) enabled = !enabled;
    }
}
