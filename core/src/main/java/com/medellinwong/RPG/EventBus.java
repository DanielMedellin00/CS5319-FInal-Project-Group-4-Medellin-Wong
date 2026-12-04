package com.medellinwong.RPG;

import java.util.*;

public class EventBus {

    private final Map<Class<?>, List<EventListener<?>>> listeners =
        new HashMap<>();

    public <T> void subscribe(
        Class<T> eventType,
        EventListener<T> listener) {

        listeners.computeIfAbsent(
            eventType,
            k -> new ArrayList<>()
        ).add(listener);
    }

    public <T> void unsubscribe(
        Class<T> eventType,
        EventListener<T> listener) {

        List<EventListener<?>> eventListeners =
            listeners.get(eventType);

        if (eventListeners != null) {
            eventListeners.remove(listener);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> void publish(T event) {

        List<EventListener<?>> eventListeners =
            listeners.get(event.getClass());

        if (eventListeners == null) {
            return;
        }

        for (EventListener<?> listener :
            new ArrayList<>(eventListeners)) {

            ((EventListener<T>) listener).onEvent(event);
        }
    }
}
