package com.medellinwong.RPG.Events;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Character;

public class PlayerActionQueuedEvent {
    private final Character actor;
    private final Action action;
    private final List<Character> targets;

    public PlayerActionQueuedEvent(
        Character actor,
        Action action
    ) {
        this.actor = actor;
        this.action = action;
        this.targets = Collections.emptyList();
    }

    public PlayerActionQueuedEvent(
        Character actor,
        Action action,
        List<Character> targets
    ) {
        this.actor = actor;
        this.action = action;
        this.targets = new ArrayList<>(targets);
    }

    public Character getActor() {
        return actor;
    }

    public Action getAction() {
        return action;
    }

    public List<Character> getTargets() {
        return Collections.unmodifiableList(targets);
    }
}
