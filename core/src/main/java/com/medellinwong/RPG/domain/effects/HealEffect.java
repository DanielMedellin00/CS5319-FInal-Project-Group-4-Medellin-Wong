package com.medellinwong.RPG.domain.effects;

import com.medellinwong.RPG.domain.model.Character;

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
