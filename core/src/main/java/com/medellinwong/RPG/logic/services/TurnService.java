package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.logic.contracts.ActionCompletionHandler;
import com.medellinwong.RPG.logic.contracts.TurnServiceOutput;
import com.medellinwong.RPG.logic.results.ActionResult;
import com.medellinwong.RPG.domain.enums.BattleOutcome;
import com.medellinwong.RPG.logic.state.BattleState;

import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.model.Character;

import java.util.*;

public class TurnService implements ActionCompletionHandler {

    private record QueuedAction(
        Character actor,
        Action action,
        List<Character> targets
    ) {
        private QueuedAction {
            targets = List.copyOf(targets);
        }
    }

    private final TurnServiceOutput output;
    private final BattleState battleState;
    private final TimingChallengeService timingChallengeService;

    private final Queue<QueuedAction> playerActionQueue =
        new LinkedList<>();

    private boolean executingPlayerActions = false;
    private final Random RNG = new Random();

    private boolean enemyPhase = false;
    private boolean waitingForMessage = false;

    private boolean battleEnded = false;
    private boolean pendingDefeatRecovery = false;

    private int enemyIndex = 0;

    public TurnService(
        TurnServiceOutput output,
        BattleState battleState,
        TimingChallengeService timingChallengeService
    ) {
        this.output = output;
        this.battleState = battleState;
        this.timingChallengeService = timingChallengeService;
    }

    public void startBattle() {
        battleEnded = false;
        enemyIndex = 0;
        playerActionQueue.clear();
        executingPlayerActions = false;
        enemyPhase = false;
        waitingForMessage = false;
    }

    public void requestFlee() {
        if (battleState.getEnemies().stream().anyMatch(Character::isBoss)) {
            output.showNotification("You can't run from this fight!");
            return;
        }

        finishBattle(BattleOutcome.FLEE);
    }

    public void onNotificationDismiss() {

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

    public void handlePlayerActionQueued(
        Character actor,
        Action action,
        List<Character> targets
    ) {
        if (!battleState.getParty().contains(actor)) return;
        if (executingPlayerActions || enemyPhase) return;

        playerActionQueue.add(
            new QueuedAction(actor, action, targets)
        );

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

        output.onBattleEnded(outcome, battleState.getEnemies().size());
    }

    private void executeNextPlayerAction() {
        if (battleEnded) return;
        if (waitingForMessage) {
            return;
        }

        while (!playerActionQueue.isEmpty()) {
            QueuedAction queuedAction = playerActionQueue.poll();

            if (!queuedAction.actor.isAlive()) {
                continue;
            }

            timingChallengeService.handleActionRequested(
                queuedAction.actor,
                queuedAction.action,
                queuedAction.targets
            );


            return;
        }

        executingPlayerActions = false;
        beginEnemyPhase();
    }

    @Override
    public void onActionCompleted(ActionResult result) {
        if (executingPlayerActions && battleState.getParty().contains(result.actor())) {
            if (checkBattleOutcome()) return;

            waitingForMessage = true;

            String message = result.actor().getName() + " used " +
                result.action().getName() + "!" +
                (result.summary().isEmpty() ? "" : " " + result.summary());

            output.showNotification(message);
            executeNextPlayerAction();
            return;
        }

        if (enemyPhase && battleState.getEnemies().contains(result.actor())) {
            waitingForMessage = true;

            String message = result.actor().getName() + " used " +
                result.action().getName() + "!" +
                (result.summary().isEmpty() ? "" : " " + result.summary());

            output.showNotification(message);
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

            timingChallengeService.handleActionRequested(
                enemy,
                action,
                targets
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
