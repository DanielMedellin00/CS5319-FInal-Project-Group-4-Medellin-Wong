package com.medellinwong.RPG.domain.model;

import com.medellinwong.RPG.domain.enums.TargetType;
import com.medellinwong.RPG.domain.effects.Effect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Action {

    private final String name;
    private final String description;

    private final int manaCost;

    private final TargetType targetType;

    private final List<Effect> effects;

    private int hits = 1;

    public int getManaCost() {
        return manaCost;
    }

    public String getName(){
        return name;
    }

    public String getDescription(){
        return description;
    }

    public Action(String name, String description, int manaCost, TargetType targetType){
        this.name = name;
        this.description = description;
        this.manaCost = manaCost;
        this.targetType = targetType;

        effects = new ArrayList<>();
    }

    public TargetType getTargetType() {
        return targetType;
    }

    public List<Effect> getEffects() {
        return Collections.unmodifiableList(effects);
    }

    public void addEffect(Effect effect) {
        effects.add(effect);
    }

    public int getHits() {
        return hits;
    }

    public Action withHits(int hits) {
        this.hits = Math.max(1, hits);
        return this;
    }

    public boolean isAttack() {
        boolean targetsOtherSide =
            targetType == TargetType.SINGLE_ENEMY || targetType == TargetType.ALL_ENEMIES;

        boolean doesDamage = false;
        for (Effect effect : effects) {
            if (effect.isDamage()) {
                doesDamage = true;
            }
        }
        return targetsOtherSide && doesDamage;
    }
}
