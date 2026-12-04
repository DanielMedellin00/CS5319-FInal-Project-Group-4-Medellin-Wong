package com.medellinwong.RPG;

public class GameClock {

    public static final float MAX_DELTA = 0.1f;

    private float totalSeconds = 0f;

    public float tick(float deltaSeconds) {
        float dt = Math.max(0f, Math.min(deltaSeconds, MAX_DELTA));

        totalSeconds += dt;

        return dt;
    }

    public float getTotalSeconds() {
        return totalSeconds;
    }
}
