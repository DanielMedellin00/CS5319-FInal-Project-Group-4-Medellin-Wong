package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.domain.enums.BattleOutcome;
import com.medellinwong.RPG.logic.state.BattleState;

import com.medellinwong.RPG.domain.model.Character;

import java.util.Random;

public class ProgressionService {

    private final BattleState battleState;
    private final Random RNG = new Random();

    public ProgressionService(BattleState battleState) {
        this.battleState = battleState;
    }

    public void handleBattleEnded(BattleOutcome outcome) {
        if (outcome != BattleOutcome.VICTORY) {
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
