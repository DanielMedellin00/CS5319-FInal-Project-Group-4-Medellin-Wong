package com.medellinwong.RPG.domain.effects;

import com.medellinwong.RPG.domain.model.Character;

public interface Effect {
    void apply(Character target);

    default void apply(Character target, float power) {
        apply(target);
    }

    default boolean isDamage() {
        return false;
    }
}
