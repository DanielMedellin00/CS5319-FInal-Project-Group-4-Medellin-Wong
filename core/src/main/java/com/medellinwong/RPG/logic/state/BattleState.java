package com.medellinwong.RPG.logic.state;

import java.util.*;

import com.medellinwong.RPG.domain.enums.TurnStatus;
import com.medellinwong.RPG.domain.model.Character;

public class BattleState {
    private final List<Character> party;
    private final List<Character> enemies;

    private final Set<Character> actedCharacters =
        Collections.newSetFromMap(new IdentityHashMap<>());

    private int currentTurnIndex = 0;

    public BattleState() {
        this.party = new ArrayList<>();
        this.enemies = new ArrayList<>();
    }

    public void startBattle(List<Character> enemies) {
        actedCharacters.clear();
        this.enemies.clear();
        this.enemies.addAll(enemies);
        currentTurnIndex = 0;
    }

    public void addPartyMembers(List<Character> partyMembers) {
        party.addAll(partyMembers);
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

    public void switchCharacter(Character target) {
        switchTo(target);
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

        for (int i = 0; i < party.size(); i++) {
            int candidateIndex = (currentTurnIndex + i) % party.size();
            Character currentCharacter = party.get(candidateIndex);

            if (currentCharacter.isAlive()) {
                currentTurnIndex = candidateIndex;
                return;
            }
        }

        currentTurnIndex = 0;
    }
}
