package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Player.Character;

import java.util.List;

public class BattleTriggeredEvent {
    List<Character> enemies;

    public BattleTriggeredEvent(List<Character> enemies){
        this.enemies = enemies;
    }

    public List<Character> getEnemies(){
        return enemies;
    }
}
