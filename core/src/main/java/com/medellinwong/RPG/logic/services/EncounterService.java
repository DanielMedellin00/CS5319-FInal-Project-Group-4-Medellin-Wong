package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.model.Character;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class EncounterService {

    public static final float EXTRA_ENEMY_CHANCE = 0.4f;

    private final Random rng;
    private final Map<String, Character> templates = new LinkedHashMap<>();

    public EncounterService(List<Character> enemyTemplates, Random rng) {
        this.rng = rng;

        for (Character template : enemyTemplates) {
            templates.put(template.getName(), template);
        }
    }

    public List<Character> createParty(String enemyType) {
        Character template = templates.get(enemyType);
        if (template == null) {
            throw new IllegalArgumentException("No enemy named '" + enemyType + "' in characters.json");
        }

        List<Character> enemyParty = new ArrayList<>();
        enemyParty.add(copyOf(template));
        if (!template.isBoss() && rng.nextFloat() < EXTRA_ENEMY_CHANCE) {
            enemyParty.add(copyOf(template));
        }
        return enemyParty;
    }

    private Character copyOf(Character enemy) {
        Character copy = new Character(enemy.getName(), enemy.getMaxHealth(), enemy.getMana());
        copy.setBoss(enemy.isBoss());
        for (Action action : enemy.getActions()) {
            copy.addAction(action);
        }
        return copy;
    }
}
