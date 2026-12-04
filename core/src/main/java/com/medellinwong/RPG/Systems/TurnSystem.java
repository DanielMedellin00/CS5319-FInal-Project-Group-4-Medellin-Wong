package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.Enums.BattleOutcome;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.*;
import com.medellinwong.RPG.Events.*;

import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Character;

import java.util.*;

public class TurnSystem {

    private final EventBus eventBus;
    private final BattleState battleState;

    private final Queue<PlayerActionQueuedEvent> playerActionQueue =
        new LinkedList<>();

    private boolean executingPlayerActions = false;
    private final Random RNG = new Random();

    private boolean enemyPhase = false;
    private boolean waitingForMessage = false;

    private boolean battleEnded = false;
    private boolean pendingDefeatRecovery = false;

    private int enemyIndex = 0;

    public TurnSystem(
        EventBus eventBus,
        BattleState battleState) {

        this.eventBus = eventBus;
        this.battleState = battleState;

        eventBus.subscribe(
            ActionCompletedEvent.class,
            this::handleActionCompleted
        );

        eventBus.subscribe(
            PlayerActionQueuedEvent.class,
            this::handlePlayerActionQueued
        );

        eventBus.subscribe(
            BattleTriggeredEvent.class,
            event -> {
                battleEnded = false;
                enemyIndex = 0;
                playerActionQueue.clear();
                executingPlayerActions = false;
                enemyPhase = false;
                waitingForMessage = false;
            }
        );

        eventBus.subscribe(
            NotificationDismissEvent.class,
            this::onNotificationDismiss
        );
    }

    private void onNotificationDismiss(
        NotificationDismissEvent event) {

        if (battleEnded) {
            if (pendingDefeatRecovery) {
                for (Character character : battleState.getParty()) {
                    character.reset();
                }

                pendingDefeatRecovery = false;
            }

            return;
        }

        if (!waitingForMessage) return;

        waitingForMessage = false;

        if (checkBattleOutcome()) return;

        if (executingPlayerActions) {
            executeNextPlayerAction();
        } else if (enemyPhase) {
            performNextEnemyAction();
        }
    }

    private void handlePlayerActionQueued(PlayerActionQueuedEvent event) {
        if (!battleState.getParty().contains(event.getActor())) {
            return;
        }

        if (executingPlayerActions || enemyPhase) {
            return;
        }

        playerActionQueue.add(event);

        boolean roundComplete = battleState.advanceTurn();

        if (roundComplete) {
            executingPlayerActions = true;
            executeNextPlayerAction();
        }
    }

    private boolean checkBattleOutcome() {
        if (battleEnded) return true;

        if (battleState.areEnemiesDefeated()) {
            finishBattle(BattleOutcome.VICTORY);
            return true;
        }

        if (battleState.isPartyDefeated()) {
            finishBattle(BattleOutcome.DEFEAT);

            return true;
        }

        return false;
    }

    private void finishBattle(BattleOutcome outcome) {
        battleEnded = true;

        playerActionQueue.clear();

        executingPlayerActions = false;
        enemyPhase = false;
        waitingForMessage = false;

        if (outcome == BattleOutcome.DEFEAT) {
            pendingDefeatRecovery = true;
        }

        eventBus.publish(new BattleEndedEvent(outcome, battleState.getEnemies().size()));
    }

    private void executeNextPlayerAction() {
        if (battleEnded) return;
        if (waitingForMessage) {
            return;
        }

        while (!playerActionQueue.isEmpty()) {
            PlayerActionQueuedEvent queuedAction =
                playerActionQueue.poll();

            if (!queuedAction.getActor().isAlive()) {
                continue;
            }

            eventBus.publish(
                new ActionRequestedEvent(
                    queuedAction.getActor(),
                    queuedAction.getAction(),
                    queuedAction.getTargets()
                )
            );


            return;
        }

        executingPlayerActions = false;
        beginEnemyPhase();
    }

    private void handleActionCompleted(ActionCompletedEvent event) {

        if (executingPlayerActions &&
            battleState.getParty().contains(event.getActor())) {

            if (checkBattleOutcome()) return;
            waitingForMessage = true;

            String message =
                event.getActor().getName()
                    + " used "
                    + event.getAction().getName()
                    + "!"
                    + (event.getSummary().isEmpty() ? "" : " " + event.getSummary());

            eventBus.publish(new NotificationSendEvent(message));

            executeNextPlayerAction();

            return;
        }

        if (enemyPhase &&
            battleState.getEnemies().contains(event.getActor())) {

            waitingForMessage = true;

            String message =
                event.getActor().getName()
                    + " used "
                    + event.getAction().getName()
                    + "!"
                    + (event.getSummary().isEmpty() ? "" : " " + event.getSummary());

            eventBus.publish(new NotificationSendEvent(message));
        }
    }

    private void beginEnemyPhase() {
        enemyPhase = true;
        enemyIndex = 0;

        performNextEnemyAction();
    }

    private void continueEnemyPhase() {
        if (!waitingForMessage) {
            return;
        }

        waitingForMessage = false;

        performNextEnemyAction();
    }

    private void performNextEnemyAction() {
        if (battleEnded) return;

        List<Character> enemies = battleState.getEnemies();

        while (enemyIndex < enemies.size()) {

            Character enemy = enemies.get(enemyIndex);

            enemyIndex++;

            if (!enemy.isAlive()) {
                continue;
            }

            Action action = chooseEnemyAction(enemy);

            if (action == null) {
                continue;
            }

            List<Character> targets =
                getEnemyTargets(enemy, action);

            if (targets.isEmpty()) {
                continue;
            }

            eventBus.publish(
                new ActionRequestedEvent(
                    enemy,
                    action,
                    targets
                )
            );

            return;
        }

        finishEnemyPhase();
    }

    private Action chooseEnemyAction(Character enemy) {
        ArrayList<Action> usableActions = new ArrayList<>();

        for (Action action : enemy.getActions()) {
            if (enemy.canUseAction(action)) {
                usableActions.add(action);
            }
        }

        if (!usableActions.isEmpty()) {
            return usableActions.get(RNG.nextInt(0, usableActions.size()));
        }

        return null;
    }

    private List<Character> getEnemyTargets(
        Character enemy,
        Action action) {

        List<Character> party = battleState.getParty();
        List<Character> enemies = battleState.getEnemies();

        switch (action.getTargetType()) {

            case SINGLE_ENEMY:
                ArrayList<Character> aliveCharacters = new ArrayList<>();

                for (Character character : party) {
                    if (character.isAlive()) {
                        aliveCharacters.add(character);
                    }
                }

                if (!aliveCharacters.isEmpty()) {
                    Character choosenCharacter = aliveCharacters.get(RNG.nextInt(0, aliveCharacters.size()));
                    return Collections.singletonList(choosenCharacter);
                }
                break;

            case ALL_ENEMIES:
                return getLivingCharacters(party);

            case SINGLE_ALLY:
                for (Character character : enemies) {
                    if (character.isAlive()) {
                        return Collections.singletonList(character);
                    }
                }
                break;

            case ALL_ALLIES:
                return getLivingCharacters(enemies);

            case SELF:
                return enemy.isAlive()
                    ? Collections.singletonList(enemy)
                    : Collections.emptyList();
        }

        return Collections.emptyList();
    }

    private List<Character> getLivingCharacters(
        List<Character> characters) {

        List<Character> living = new ArrayList<>();

        for (Character character : characters) {
            if (character.isAlive()) {
                living.add(character);
            }
        }

        return living;
    }

    private void finishEnemyPhase() {
        enemyPhase = false;
        waitingForMessage = false;

        playerActionQueue.clear();
        executingPlayerActions = false;

        battleState.startNextRound();
    }
}
