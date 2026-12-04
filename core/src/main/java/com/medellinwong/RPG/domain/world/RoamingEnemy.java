package com.medellinwong.RPG.domain.world;

import com.medellinwong.RPG.domain.enums.Direction;

public class RoamingEnemy {

    private final String type;
    private float x;
    private float y;
    private Direction facing = Direction.DOWN;
    private boolean moving = false;

    private float wanderTimer = 0f;
    private Direction wanderDir = null;
    private float stunTimer = 0f;
    private float animTime = 0f;

    private final boolean stationary;

    public RoamingEnemy(String type, float x, float y) {
        this(type, x, y, false);
    }

    public RoamingEnemy(String type, float x, float y, boolean stationary) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.stationary = stationary;
    }

    public boolean isStationary() { return stationary; }

    public String getType() { return type; }
    public float getX() { return x; }
    public float getY() { return y; }
    public Direction getFacing() { return facing; }
    public boolean isMoving() { return moving; }
    public boolean isStunned() { return stunTimer > 0f; }
    public float getAnimTime() { return animTime; }

    public void setPosition(float x, float y) { this.x = x; this.y = y; }
    public void setFacing(Direction facing) { this.facing = facing; }
    public void setMoving(boolean moving) { this.moving = moving; }

    public float getWanderTimer() {
        return wanderTimer;
    }

    public void setWanderTimer(float wanderTimer) {
        this.wanderTimer = wanderTimer;
    }

    public Direction getWanderDir() {
        return wanderDir;
    }

    public void setWanderDir(Direction wanderDir) {
        this.wanderDir = wanderDir;
    }

    public float getStunTimer() {
        return stunTimer;
    }

    public void setStunTimer(float stunTimer) {
        this.stunTimer = stunTimer;
    }

    public void setAnimTime(float animTime) {
        this.animTime = animTime;
    }

    public void updateAnimation(float deltaTime) {
        animTime += deltaTime;
    }

    public void updateStun(float deltaTime) {
        if (stunTimer > 0f) {
            stunTimer = Math.max(0f, stunTimer - deltaTime);
        }
    }
}
