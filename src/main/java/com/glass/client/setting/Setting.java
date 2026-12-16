package com.glass.client.setting;

import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
    private final String name;
    protected T value;
    private final T defaultValue;
    private BooleanSupplier visibleWhen = () -> true;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.value = defaultValue;
        this.defaultValue = defaultValue;
    }

    public String getName() { return name; }
    public T get() { return value; }
    public void set(T v) { this.value = v; }
    public T getDefault() { return defaultValue; }
    public void reset() { this.value = defaultValue; }

    public Setting<T> visibleWhen(BooleanSupplier s) { this.visibleWhen = s; return this; }
    public boolean isVisible() { return visibleWhen.getAsBoolean(); }

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement e);
}
