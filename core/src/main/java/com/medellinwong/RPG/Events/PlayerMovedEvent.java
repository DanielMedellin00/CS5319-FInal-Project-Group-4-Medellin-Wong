package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Enums.Direction;

public class PlayerMovedEvent {

    private final float x;
    private final float y;
    private final Direction facing;
    private final boolean moving;

    public PlayerMovedEvent(float x, float y, Direction facing, boolean moving) {
        this.x = x;
        this.y = y;
        this.facing = facing;
        this.moving = moving;
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public Direction getFacing() { return facing; }
    public boolean isMoving() { return moving; }
}
