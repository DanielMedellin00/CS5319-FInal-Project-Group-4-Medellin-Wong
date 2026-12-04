package com.medellinwong.RPG.Input;

import com.badlogic.gdx.Input;
import com.medellinwong.RPG.EventBus;

import com.medellinwong.RPG.Events.NewGameRequestedEvent;
import com.medellinwong.RPG.Events.QuitGameRequestedEvent;

public class MainMenuContext implements InputContext {

    private final EventBus eventBus;

    private final String[] options = {
        "New Game",
        "Continue",
        "Quit"
    };

    private int selectedOption = 0;

    public MainMenuContext(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public boolean keyDown(int keycode) {
        switch (keycode) {

            case Input.Keys.W:
            case Input.Keys.UP:
                moveSelection(-1);
                return true;

            case Input.Keys.S:
            case Input.Keys.DOWN:
                moveSelection(1);
                return true;

            case Input.Keys.E:
            case Input.Keys.ENTER:
                confirmSelection();
                return true;
        }

        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        return true;
    }

    private void moveSelection(int direction) {
        selectedOption += direction;

        if (selectedOption < 0) {
            selectedOption = options.length - 1;
        }
        else if (selectedOption >= options.length) {
            selectedOption = 0;
        }
    }

    private void confirmSelection() {
        switch (selectedOption) {

            case 0:
                eventBus.publish(new NewGameRequestedEvent());
                break;

            case 1:
                break;

            case 2:
                eventBus.publish(new QuitGameRequestedEvent());
                break;
        }
    }

    public int getSelectedOption() {
        return selectedOption;
    }

    public String[] getOptions() {
        return options.clone();
    }
}
