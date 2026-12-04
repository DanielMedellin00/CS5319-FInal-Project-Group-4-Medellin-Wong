package com.medellinwong.RPG.logic.state;

import com.medellinwong.RPG.domain.enums.Direction;
import com.medellinwong.RPG.domain.model.Character;

import java.util.ArrayList;
import java.util.List;

public class PlayerState {

    private final List<Character> party;

    private float x;
    private float y;
    private Direction facing = Direction.DOWN;
    private boolean moving = false;

    public PlayerState() {
        this.x = 0;
        this.y = 0;
        this.party = new ArrayList<>();
    }

    public List<Character> getParty() {
        return party;
    }

    public void setParty(List<Character> newParty) {
        party.clear();
        party.addAll(newParty);
    }

    public void updateMovement(float x, float y, Direction facing, boolean moving) {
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
