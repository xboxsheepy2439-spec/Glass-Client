package com.glass.client.event;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Lightweight pub/sub bus. Subscribe returns a handle used to unsubscribe. */
public final class EventBus {
    public static final EventBus INSTANCE = new EventBus();

    public record Subscription(Class<?> type, Consumer<?> handler) {}

    private final Map<Class<?>, CopyOnWriteArrayList<Consumer<?>>> handlers = new ConcurrentHashMap<>();

    private EventBus() {}

    public <T extends Event> Subscription subscribe(Class<T> type, Consumer<T> handler) {
        handlers.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(handler);
        return new Subscription(type, handler);
    }

    public void unsubscribe(Subscription s) {
        CopyOnWriteArrayList<Consumer<?>> list = handlers.get(s.type());
        if (list != null) list.remove(s.handler());
    }

    @SuppressWarnings("unchecked")
    public <T extends Event> T post(T event) {
        CopyOnWriteArrayList<Consumer<?>> list = handlers.get(event.getClass());
        if (list == null) return event;
        for (Consumer<?> c : list) {
            try {
                ((Consumer<T>) c).accept(event);
            } catch (Throwable t) {
                com.glass.client.GlassClient.LOGGER.error("Event handler failed for {}", event.getClass().getSimpleName(), t);
            }
        }
        return event;
    }
}
