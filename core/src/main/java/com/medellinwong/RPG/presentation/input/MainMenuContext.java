
package com.medellinwong.RPG.presentation.input;

import com.badlogic.gdx.Input;

public class MainMenuContext implements InputContext {

    private final Runnable onNewGame;
    private final Runnable onResume;
    private final Runnable onQuit;

    private final String[] options = {
        "New Game",
        "Continue",
        "Quit"
    };

    private int selectedOption = 0;

    public MainMenuContext(
        Runnable onNewGame,
        Runnable onResume,
        Runnable onQuit
    ) {
        this.onNewGame = onNewGame;
        this.onResume = onResume;
        this.onQuit = onQuit;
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
                onNewGame.run();
                break;

            case 1:
                onResume.run();
                break;

            case 2:
                onQuit.run();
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
