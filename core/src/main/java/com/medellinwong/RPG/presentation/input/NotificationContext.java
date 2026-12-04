package com.medellinwong.RPG.presentation.input;

import com.badlogic.gdx.Input;

public class NotificationContext implements InputContext {

    private final Runnable onDismiss;

    public NotificationContext(Runnable onDismiss) {
        this.onDismiss = onDismiss;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.E ||
            keycode == Input.Keys.SPACE) {

            onDismiss.run();
            return true;
        }

        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        return true;
    }
}
