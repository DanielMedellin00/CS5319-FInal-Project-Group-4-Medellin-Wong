package com.medellinwong.RPG.Input;

import com.badlogic.gdx.Input;
import com.medellinwong.RPG.Enums.BattleMenuState;
import com.medellinwong.RPG.Enums.BattleOutcome;
import com.medellinwong.RPG.Enums.TurnStatus;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.BattleEndedEvent;
import com.medellinwong.RPG.Events.NotificationSendEvent;
import com.medellinwong.RPG.Events.PlayerActionQueuedEvent;
import com.medellinwong.RPG.Events.SwitchCharacterRequestedEvent;
import com.medellinwong.RPG.Events.*;
import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Character;
import com.medellinwong.RPG.Systems.BattleState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BattleContext implements InputContext {

    private final EventBus eventBus;
    private final BattleState battleState;
    private Action pendingAction;

    private BattleMenuState menuState = BattleMenuState.MAIN;

    private int selectedOption = 1;

    public BattleContext(EventBus eventBus, BattleState battleState) {
        this.eventBus = eventBus;
        this.battleState = battleState;
    }

    @Override
    public boolean keyDown(int keycode) {

        if (menuState == BattleMenuState.MAIN) {
            handleMainMenuInput(keycode);
        }
        else if (menuState == BattleMenuState.ACTION_SELECTION) {
            handleActionMenuInput(keycode);
        }
        else if (menuState == BattleMenuState.SWITCH_SELECTION) {
            handleSwitchMenuInput(keycode);
        }
        else if (menuState == BattleMenuState.ALLY_TARGET_SELECTION) {
            handleAllyTargetInput(keycode);
        }
        else if (menuState == BattleMenuState.ENEMY_TARGET_SELECTION) {
            handleEnemyTargetInput(keycode);
        }

        return true;
    }

    private void handleMainMenuInput(int keycode) {

        switch (keycode) {

            case Input.Keys.W:
                if (selectedOption >= 3) {
                    selectedOption -= 2;
                }
                break;

            case Input.Keys.S:
                if (selectedOption <= 2) {
                    selectedOption += 2;
                }
                break;

            case Input.Keys.A:
                if (selectedOption == 2) {
                    selectedOption = 1;
                }
                else if (selectedOption == 4) {
                    selectedOption = 3;
                }
                break;

            case Input.Keys.D:
                if (selectedOption == 1) {
                    selectedOption = 2;
                }
                else if (selectedOption == 3) {
                    selectedOption = 4;
                }
                break;

            case Input.Keys.E:
            case Input.Keys.SPACE:
                confirmSelection();
                break;
        }
    }

    private void handleActionMenuInput(int keycode) {

        List<Action> actions = getAvailableActions();

        if (actions.isEmpty()) {
            return;
        }

        switch (keycode) {

            case Input.Keys.W:
                if (selectedOption >= 2) {
                    selectedOption -= 2;
                }
                break;

            case Input.Keys.S:
                if (selectedOption + 2 < actions.size()) {
                    selectedOption += 2;
                }
                break;

            case Input.Keys.A:
                if (selectedOption % 2 == 1) {
                    selectedOption--;
                }
                break;

            case Input.Keys.D:
                if (selectedOption % 2 == 0
                    && selectedOption + 1 < actions.size()) {
                    selectedOption++;
                }
                break;

            case Input.Keys.E:
            case Input.Keys.SPACE:
                confirmActionSelection();
                break;

            case Input.Keys.ESCAPE:
            case Input.Keys.Q:
                returnToMainMenu();
                break;
        }
    }

    private void handleSwitchMenuInput(int keycode) {

        switch (keycode) {

            case Input.Keys.W:
                if (selectedOption >= 2) {
                    selectedOption -= 2;
                }
                break;

            case Input.Keys.S:
                if (selectedOption + 2 < battleState.getParty().size()) {
                    selectedOption += 2;
                }
                break;

            case Input.Keys.A:
                if (selectedOption % 2 == 1) {
                    selectedOption--;
                }
                break;

            case Input.Keys.D:
                if (selectedOption % 2 == 0
                    && selectedOption + 1 < battleState.getParty().size()) {
                    selectedOption++;
                }
                break;

            case Input.Keys.E:
            case Input.Keys.SPACE:
                confirmSwitchSelection();
                break;

            case Input.Keys.ESCAPE:
            case Input.Keys.Q:
                returnToMainMenu();
                break;
        }
    }

    private void confirmSelection() {

        switch (selectedOption) {

            case 1:
                openActionMenu();
                break;
            case 2: // Item selection
                break;
            case 3:
                openSwitchMenu();
                break;
            case 4:
                if (battleState.getEnemies().stream().anyMatch(Character::isBoss)) {
                    eventBus.publish(new NotificationSendEvent("You can't run from this fight!"));
                } else {
                    eventBus.publish(new BattleEndedEvent(BattleOutcome.FLEE));
                }
                break;
        }
    }

    public List<Action> getAvailableActions() {

        Character current = battleState.getCurrentCharacter();

        if (current == null) {
            return Collections.emptyList();
        }

        return current.getActions();
    }

    private void confirmActionSelection() {
        List<Action> actions = getAvailableActions();

        if (selectedOption < 0 || selectedOption >= actions.size()) {
            return;
        }

        Action action = actions.get(selectedOption);

        switch (action.getTargetType()) {

            case SINGLE_ALLY:
                openAllyTargetMenu(action);
                break;

            case SINGLE_ENEMY:
                openEnemyTargetMenu(action);
                break;

            default:
                Character actor = battleState.getCurrentCharacter();

                eventBus.publish(
                    new PlayerActionQueuedEvent(actor, action)
                );

                returnToMainMenu();
                break;
        }
    }

    public void openActionMenu() {
        menuState = BattleMenuState.ACTION_SELECTION;
        selectedOption = 0;
    }

    public void returnToMainMenu() {
        menuState = BattleMenuState.MAIN;
        selectedOption = 1;
    }

    public int getSelectedOption() {
        return selectedOption;
    }

    public BattleMenuState getMenuState() {
        return menuState;
    }

    @Override
    public boolean keyUp(int keycode) {
        return false;
    }

    private List<Character> getAvailableSwitchTargets() {

        List<Character> available = new ArrayList<>();

        for (Character character : battleState.getParty()) {

            TurnStatus status = battleState.getTurnStatus(character);

            if (status != TurnStatus.ACTED
                && character != battleState.getCurrentCharacter()) {
                available.add(character);
            }
        }

        return available;
    }

    private void confirmSwitchSelection() {

        List<Character> party = battleState.getParty();

        if (selectedOption < 0 || selectedOption >= party.size()) {
            return;
        }

        Character target = party.get(selectedOption);

        if (battleState.getTurnStatus(target) == TurnStatus.ACTED
            || target == battleState.getCurrentCharacter()) {
            return;
        }

        eventBus.publish(
            new SwitchCharacterRequestedEvent(target)
        );

        returnToMainMenu();
    }

    public void openSwitchMenu() {

        menuState = BattleMenuState.SWITCH_SELECTION;

        selectedOption = 0;

        List<Character> party = battleState.getParty();

        for (int i = 0; i < party.size(); i++) {

            Character character = party.get(i);

            if (battleState.getTurnStatus(character) != TurnStatus.ACTED
                && character != battleState.getCurrentCharacter()) {

                selectedOption = i;
                break;
            }
        }

    }

    public void openAllyTargetMenu(Action action) {
        pendingAction = action;
        menuState = BattleMenuState.ALLY_TARGET_SELECTION;
        selectedOption = 0;

        List<Character> party = battleState.getParty();

        for (int i = 0; i < party.size(); i++) {
            if (party.get(i).isAlive()) {
                selectedOption = i;
                break;
            }
        }
    }

    private void confirmAllyTargetSelection() {
        List<Character> party = battleState.getParty();

        if (pendingAction == null) {
            return;
        }

        if (selectedOption < 0 || selectedOption >= party.size()) {
            return;
        }

        Character target = party.get(selectedOption);

        if (!target.isAlive()) {
            return;
        }

        Character actor = battleState.getCurrentCharacter();

        eventBus.publish(
            new PlayerActionQueuedEvent(
                actor,
                pendingAction,
                Collections.singletonList(target)
            )
        );

        pendingAction = null;
        returnToMainMenu();
    }

    private void handleAllyTargetInput(int keycode) {
        switch (keycode) {
            case Input.Keys.W:
                if (selectedOption >= 2) {
                    selectedOption -= 2;
                }
                break;

            case Input.Keys.S:
                if (selectedOption + 2 < battleState.getParty().size()) {
                    selectedOption += 2;
                }
                break;

            case Input.Keys.A:
                if (selectedOption % 2 == 1) {
                    selectedOption--;
                }
                break;

            case Input.Keys.D:
                if (selectedOption % 2 == 0
                    && selectedOption + 1 < battleState.getParty().size()) {
                    selectedOption++;
                }
                break;

            case Input.Keys.E:
            case Input.Keys.SPACE:
                confirmAllyTargetSelection();
                break;

            case Input.Keys.ESCAPE:
            case Input.Keys.Q:
                pendingAction = null;
                returnToMainMenu();
                break;
        }
    }

    public void openEnemyTargetMenu(Action action) {
        pendingAction = action;
        menuState = BattleMenuState.ENEMY_TARGET_SELECTION;

        List<Character> enemies = battleState.getEnemies();

        selectedOption = -1;

        for (int i = 0; i < enemies.size(); i++) {
            if (enemies.get(i).isAlive()) {
                selectedOption = i;
                break;
            }
        }

        if (selectedOption == -1) {
            pendingAction = null;
            menuState = BattleMenuState.ACTION_SELECTION;
        }
    }

    private void handleEnemyTargetInput(int keycode) {
        switch (keycode) {
            case Input.Keys.A:
                moveEnemySelection(-1);
                break;

            case Input.Keys.D:
                moveEnemySelection(1);
                break;

            case Input.Keys.E:
            case Input.Keys.SPACE:
                confirmEnemyTarget();
                break;

            case Input.Keys.ESCAPE:
            case Input.Keys.Q:
                cancelEnemyTarget();
                break;
        }
    }

    private void moveEnemySelection(int direction) {
        List<Character> enemies = battleState.getEnemies();

        if (enemies.isEmpty()) {
            return;
        }

        int index = selectedOption;

        for (int i = 0; i < enemies.size(); i++) {
            index = (index + direction + enemies.size()) % enemies.size();

            if (enemies.get(index).isAlive()) {
                selectedOption = index;
                return;
            }
        }
    }

    private void confirmEnemyTarget() {
        List<Character> enemies = battleState.getEnemies();

        if (pendingAction == null ||
            selectedOption < 0 ||
            selectedOption >= enemies.size()) {
            return;
        }

        Character target = enemies.get(selectedOption);

        if (!target.isAlive()) {
            return;
        }

        Character actor = battleState.getCurrentCharacter();

        eventBus.publish(
            new PlayerActionQueuedEvent(
                actor,
                pendingAction,
                Collections.singletonList(target)
            )
        );

        pendingAction = null;
        returnToMainMenu();
    }

    private void cancelEnemyTarget() {
        if (pendingAction == null) {
            returnToMainMenu();
            return;
        }

        List<Action> actions = getAvailableActions();

        int actionIndex = actions.indexOf(pendingAction);

        pendingAction = null;
        menuState = BattleMenuState.ACTION_SELECTION;
        selectedOption = Math.max(0, actionIndex);
    }


}
