package com.medellinwong.RPG.Systems;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.medellinwong.RPG.Actions;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.BattleTriggeredEvent;
import com.medellinwong.RPG.Events.EnemyTouchedEvent;
import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Character;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class EncounterSystem {

    public static final float EXTRA_ENEMY_CHANCE = 0.4f;

    private final EventBus eventBus;
    private final Random RNG;

    private final Map<String, Character> templates = new LinkedHashMap<>();

    public EncounterSystem(EventBus eventBus, String charactersJson, Random rng) {
        this.eventBus = eventBus;
        this.RNG = rng;

        eventBus.subscribe(
            EnemyTouchedEvent.class,
            event -> eventBus.publish(new BattleTriggeredEvent(createParty(event.enemyType())))
        );

        load(charactersJson);
    }

    public List<Character> createParty(String enemyType) {
        Character template = templates.get(enemyType);
        if (template == null) {
            throw new IllegalArgumentException("No enemy named '" + enemyType + "' in characters.json");
        }

        List<Character> enemyParty = new ArrayList<>();
        enemyParty.add(copyOf(template));
        if (!template.isBoss() && RNG.nextFloat() < EXTRA_ENEMY_CHANCE) {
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

    private void load(String fileContents) {
        JsonValue root = new JsonReader().parse(fileContents);
        JsonValue enemies = root.get("enemies");

        for (JsonValue field : enemies) {
            String name = field.getString("name");
            int hp = field.getInt("hp");
            int mp = field.getInt("mp");

            Character enemy = new Character(name, hp, mp);
            enemy.setBoss(field.getBoolean("boss", false));

            for (JsonValue actionId : field.get("actions")) {
                Action action = Actions.get(actionId.asString());
                enemy.addAction(action);
            }

            templates.put(name, enemy);
        }
    }
}
