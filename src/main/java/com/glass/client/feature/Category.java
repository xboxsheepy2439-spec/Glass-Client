package com.glass.client.feature;

public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), VISUALS("Visuals"), PLAYER("Player"), WORLD("World");
    public final String label;
    Category(String label) { this.label = label; }
}
