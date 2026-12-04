package com.medellinwong.RPG.presentation.input;

public class InputContextManager {

    private InputContext currentContext;

    public void setContext(InputContext context) {
        if (currentContext != null) {
            currentContext.exit();
        }

        currentContext = context;

        if (currentContext != null) {
            currentContext.enter();
        }
    }

    public InputContext getCurrentContext() {
        return currentContext;
    }

    public boolean keyDown(int keycode) {
        if (currentContext == null) {
            return false;
        }

        return currentContext.keyDown(keycode);
    }

    public boolean keyUp(int keycode) {
        if (currentContext == null) {
            return false;
        }

        return currentContext.keyUp(keycode);
    }
}
