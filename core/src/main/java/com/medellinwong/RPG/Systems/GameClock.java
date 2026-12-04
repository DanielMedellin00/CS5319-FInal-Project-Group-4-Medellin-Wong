package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.TickEvent;

public class GameClock {

    public static final float MAX_DELTA = 0.1f;

    private final EventBus eventBus;
    private float totalSeconds = 0f;

    public GameClock(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    public void tick(float deltaSeconds) {
        float dt = Math.max(0f, Math.min(deltaSeconds, MAX_DELTA));
        totalSeconds += dt;
        eventBus.publish(new TickEvent(dt));
    }

    public float getTotalSeconds() {
        return totalSeconds;
    }
}
