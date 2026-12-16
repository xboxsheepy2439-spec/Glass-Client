package com.glass.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
    private final E[] constants;

    public EnumSetting(String name, E def) {
        super(name, def);
        this.constants = def.getDeclaringClass().getEnumConstants();
    }

    public E[] getConstants() { return constants; }
    public void cycle() { value = constants[(value.ordinal() + 1) % constants.length]; }
    public boolean is(E e) { return value == e; }

    @Override public JsonElement toJson() { return new JsonPrimitive(value.name()); }
    @Override public void fromJson(JsonElement e) {
        if (!e.isJsonPrimitive()) return;
        for (E c : constants) if (c.name().equalsIgnoreCase(e.getAsString())) { value = c; return; }
    }
}
