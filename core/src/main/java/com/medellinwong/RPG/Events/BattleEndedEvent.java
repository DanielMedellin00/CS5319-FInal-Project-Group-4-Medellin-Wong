package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Enums.BattleOutcome;

public class BattleEndedEvent {
    private final BattleOutcome outcome;
    private final int enemyPartySize;

    public BattleEndedEvent(BattleOutcome outcome){
        this.outcome = outcome;
        this.enemyPartySize = 0;
    }

    public BattleEndedEvent(BattleOutcome outcome, int enemyPartySize) {
        this.outcome = outcome;
        this.enemyPartySize = enemyPartySize;
    }

    public BattleOutcome getOutcome() {
        return outcome;
    }

    public int getEnemyPartySize(){
        return enemyPartySize;
    }
}
