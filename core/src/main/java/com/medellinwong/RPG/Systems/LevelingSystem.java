package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.Enums.BattleOutcome;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.BattleEndedEvent;

import com.medellinwong.RPG.Player.Character;

import java.util.Random;

public class LevelingSystem {

    private final EventBus eventBus;
    private final BattleState battleState;
    private final Random RNG = new Random();

    public LevelingSystem(EventBus eventBus, BattleState battleState) {
        this.eventBus = eventBus;
        this.battleState = battleState;

        eventBus.subscribe(
            BattleEndedEvent.class,
            this::handleBattleEnded
        );
    }

    private void handleBattleEnded(BattleEndedEvent event) {
        if (event.getOutcome() != BattleOutcome.VICTORY) {
            return;
        }

        int experienceReward = calculateExperienceReward();

        for (Character character : battleState.getParty()) {
            int levelsGained = character.gainExperience(experienceReward);

            System.out.println(
                character.getName() + " gained "
                    + experienceReward + " EXP"
            );

            if (levelsGained > 0) {
                System.out.println(
                    character.getName() + " grew to level "
                        + character.getLevel() + "!"
                );
            }
        }
    }

    private int calculateExperienceReward() {
        int totalHP = 0;

        for (Character enemy : battleState.getEnemies()) {
            totalHP += (int) enemy.getMaxHealth();
        }

        return totalHP/2 * RNG.nextInt(15, 25)/100;
    }
}
