package com.medellinwong.RPG.domain.effects;

import com.medellinwong.RPG.domain.model.Character;

public class DamageEffect implements Effect {

    private final int amount;

    public DamageEffect(int amount) {
        this.amount = amount;
    }

    @Override
    public void apply(Character target) {
        target.takeDamage(amount);
    }

    @Override
    public void apply(Character target, float power) {
        target.takeDamage(Math.round(amount * power));
    }

    @Override
    public boolean isDamage() {
        return amount > 0;
    }

    public int getAmount() {
        return amount;
    }
}
