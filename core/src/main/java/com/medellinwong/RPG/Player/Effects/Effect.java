package com.medellinwong.RPG.Player.Effects;

import com.medellinwong.RPG.Player.Character;

public interface Effect {
    void apply(Character target);

    default void apply(Character target, float power) {
        apply(target);
    }

    default boolean isDamage() {
        return false;
    }
}
