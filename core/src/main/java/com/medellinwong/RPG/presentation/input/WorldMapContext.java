
package com.medellinwong.RPG.presentation.input;

import com.badlogic.gdx.Input;
import com.medellinwong.RPG.logic.services.MovementService;

import java.util.function.Consumer;

public class WorldMapContext implements InputContext {

    private final MovementService movementService;
    private final Consumer<Boolean> focusChanged;

    private boolean up, down, left, right;

    public WorldMapContext(
        MovementService movementService,
        Consumer<Boolean> focusChanged
    ) {
        this.movementService = movementService;
        this.focusChanged = focusChanged;
    }

    @Override
    public void enter() {
        releaseAll();
        focusChanged.accept(true);
    }

    @Override
    public void exit() {
        releaseAll();
        focusChanged.accept(false);
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.E) {
            return true;
        }
        return setKey(keycode, true);
    }

    @Override
    public boolean keyUp(int keycode) {
        return setKey(keycode, false);
    }

    private boolean setKey(int keycode, boolean held) {
        switch (keycode) {
            case Input.Keys.W: case Input.Keys.UP:
                up = held;
                break;
            case Input.Keys.S: case Input.Keys.DOWN:
                down = held;
                break;
            case Input.Keys.A: case Input.Keys.LEFT:
                left = held;
                break;
            case Input.Keys.D: case Input.Keys.RIGHT:
                right = held;
                break;
            default:
                return false;
        }

        publishDirection();
        return true;
    }

    private void releaseAll() {
        up = down = left = right = false;
        publishDirection();
    }

    private void publishDirection() {
        int dx = (right ? 1 : 0) - (left ? 1 : 0);
        int dy = (up ? 1 : 0) - (down ? 1 : 0);

        movementService.setInputDirection(dx, dy);
    }
}
