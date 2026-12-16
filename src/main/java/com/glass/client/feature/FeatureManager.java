package com.glass.client.feature;

import com.glass.client.feature.impl.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public final class FeatureManager {
    private final List<Feature> features = new ArrayList<>();

    public void init() {
        // Player & Inventory
        register(new SmartTool());
        register(new TotemReplenish());
        register(new NoUseCooldown());
        // Movement
        register(new AutoSprint());
        register(new CreativeFlight());
        register(new StepAssist());
        // Visuals
        register(new FullBright());
        // World
        register(new QuickPearl());
        register(new DummyEntity());
        // Combat (sandbox)
        register(new AutoSwing());
    }

    public void register(Feature f) { features.add(f); }
    public List<Feature> getAll() { return Collections.unmodifiableList(features); }

    public List<Feature> byCategory(Category c) {
        return features.stream().filter(f -> f.getCategory() == c).collect(Collectors.toList());
    }

    public Feature get(String name) {
        for (Feature f : features) if (f.getName().equalsIgnoreCase(name)) return f;
        return null;
    }

    @SuppressWarnings("unchecked")
    public <T extends Feature> T get(Class<T> type) {
        for (Feature f : features) if (type.isInstance(f)) return (T) f;
        return null;
    }
}
