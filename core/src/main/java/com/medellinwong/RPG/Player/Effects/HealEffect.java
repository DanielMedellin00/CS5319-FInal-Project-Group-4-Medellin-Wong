package com.medellinwong.RPG.Player.Effects;

import com.medellinwong.RPG.Player.Character;

public class HealEffect implements Effect {

    private final int amount;

    public HealEffect(int amount) {
        this.amount = amount;
    }

    @Override
    public void apply(Character target) {
        target.heal(amount);
    }
}
