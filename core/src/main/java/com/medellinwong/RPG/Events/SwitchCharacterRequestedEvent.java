package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Player.Character;

public class SwitchCharacterRequestedEvent {

    private final Character target;

    public SwitchCharacterRequestedEvent(Character target) {
        this.target = target;
    }

    public Character getTarget() {
        return target;
    }
}
