package com.medellinwong.RPG.logic.contracts;

import com.medellinwong.RPG.domain.enums.BattleOutcome;

public interface TurnServiceOutput extends NotificationOutput {
    void onBattleEnded(BattleOutcome outcome, int enemyCount);
}
