package com.medellinwong.RPG.Systems;

import java.util.*;

import com.medellinwong.RPG.Enums.TurnStatus;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.BattleTriggeredEvent;
import com.medellinwong.RPG.Events.PartyCreatedEvent;
import com.medellinwong.RPG.Events.SwitchCharacterRequestedEvent;
import com.medellinwong.RPG.Player.Character;

public class BattleState {
    private final List<Character> party;
    private final List<Character> enemies;

    private final EventBus eventBus;

    private final Set<Character> actedCharacters =
        Collections.newSetFromMap(new IdentityHashMap<>());

    private int currentTurnIndex = 0;
    private int selectedEnemyIndex = 0;

    public BattleState(EventBus eventBus) {
        this.eventBus = eventBus;
        this.party = new ArrayList<>();
        this.enemies = new ArrayList<>();

        eventBus.subscribe(BattleTriggeredEvent.class, event -> {
            actedCharacters.clear();
            enemies.clear();
            enemies.addAll(event.getEnemies());
            currentTurnIndex = 0;
        });

        eventBus.subscribe(PartyCreatedEvent.class,
            event -> party.addAll(event.getParty())
        );

        eventBus.subscribe(SwitchCharacterRequestedEvent.class,
            event -> switchTo(event.getTarget())
        );
    }

    public List<Character> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<Character> getParty() {
        return Collections.unmodifiableList(party);
    }

    public Character getCurrentCharacter() {
        if (party.isEmpty() || isRoundComplete()) {
            return null;
        }

        return party.get(currentTurnIndex);
    }

    public boolean areEnemiesDefeated() {
        return enemies.stream().noneMatch(Character::isAlive);
    }

    public boolean isPartyDefeated() {
        return party.stream().noneMatch(Character::isAlive);
    }

    public boolean isRoundComplete() {
        return actedCharacters.size() >= party.size();
    }

    public TurnStatus getTurnStatus(Character character) {
        if (!character.isAlive()) {
            return TurnStatus.DEAD;
        }

        if (actedCharacters.contains(character)) {
            return TurnStatus.ACTED;
        }

        if (character == getCurrentCharacter()) {
            return TurnStatus.CURRENT;
        }

        return TurnStatus.WAITING;
    }

    public void switchTo(Character character) {
        for (int i = 0; i < party.size(); i++) {
            if (party.get(i) == character) {
                currentTurnIndex = i;
            }
        }
    }

    public boolean advanceTurn() {
        Character current = getCurrentCharacter();

        if (current == null) {
            return false;
        }

        actedCharacters.add(current);

        for (int i = 1; i <= party.size(); i++) {
            int nextIndex = (currentTurnIndex + i) % party.size();

            Character nextCharacter = party.get(nextIndex);

            if (!actedCharacters.contains(nextCharacter) && nextCharacter.isAlive()) {
                currentTurnIndex = nextIndex;
                return false;
            }
        }

        return true;
    }

    public void startNextRound() {
        actedCharacters.clear();
        currentTurnIndex = 0;

        for (int i = 0; i < party.size(); i++){
            Character currentCharacter = party.get(currentTurnIndex + i);
            if (currentCharacter.isAlive()) {
                currentTurnIndex += i;
                break;
            }
        }
    }
}
