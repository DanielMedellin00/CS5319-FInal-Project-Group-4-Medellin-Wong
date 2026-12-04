package com.medellinwong.RPG.presentation.input;

import com.badlogic.gdx.InputAdapter;

public class InputHandler extends InputAdapter {

    private final InputContextManager contextManager;

    public InputHandler(InputContextManager contextManager) {
        this.contextManager = contextManager;
    }

    @Override
    public boolean keyDown(int keycode) {
        return contextManager.keyDown(keycode);
    }

    @Override
    public boolean keyUp(int keycode) {
        return contextManager.keyUp(keycode);
    }
}
