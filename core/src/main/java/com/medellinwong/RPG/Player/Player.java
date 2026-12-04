package com.medellinwong.RPG.Player;

import com.medellinwong.RPG.Enums.Direction;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.PartyCreatedEvent;
import com.medellinwong.RPG.Events.PlayerMovedEvent;

import java.util.ArrayList;
import java.util.List;

public class Player {

    private final EventBus eventBus;
    private final List<Character> party;

    private float x;
    private float y;
    private Direction facing = Direction.DOWN;
    private boolean moving = false;

    public Player(EventBus eventBus) {
        this.eventBus = eventBus;
        this.x = 0;
        this.y = 0;

        party = new ArrayList<>();

        eventBus.subscribe(
            PlayerMovedEvent.class,
            this::move
        );

        eventBus.subscribe(
            PartyCreatedEvent.class,
            event -> party.addAll(event.getParty())
        );
    }

    public List<Character> getParty() {
        return party;
    }

    public void move(PlayerMovedEvent event) {
        this.x = event.getX();
        this.y = event.getY();
        this.facing = event.getFacing();
        this.moving = event.isMoving();
    }

    public float getX() { return x; }
    public float getY() { return y; }
    public Direction getFacing() { return facing; }
    public boolean isMoving() { return moving; }
}
