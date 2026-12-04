package com.medellinwong.RPG.World;

import com.medellinwong.RPG.Enums.Direction;

public class RoamingEnemy {

    private final String type;
    private float x;
    private float y;
    private Direction facing = Direction.DOWN;
    private boolean moving = false;

    public float wanderTimer = 0f;
    public Direction wanderDir = null;
    public float stunTimer = 0f;
    public float animTime = 0f;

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
}
