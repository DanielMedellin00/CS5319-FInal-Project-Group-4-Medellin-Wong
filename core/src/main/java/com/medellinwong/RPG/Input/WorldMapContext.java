package com.medellinwong.RPG.Input;

import com.badlogic.gdx.Input;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.InteractRequestedEvent;
import com.medellinwong.RPG.Events.MoveInputEvent;
import com.medellinwong.RPG.Events.WorldFocusEvent;

public class WorldMapContext implements InputContext {

    private final EventBus eventBus;

    private boolean up, down, left, right;

    public WorldMapContext(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public void enter() {
        releaseAll();
        eventBus.publish(new WorldFocusEvent(true));
    }

    @Override
    public void exit() {
        releaseAll();
        eventBus.publish(new WorldFocusEvent(false));
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.E) {
            eventBus.publish(new InteractRequestedEvent());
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
            case Input.Keys.W: case Input.Keys.UP:    up = held;    break;
            case Input.Keys.S: case Input.Keys.DOWN:  down = held;  break;
            case Input.Keys.A: case Input.Keys.LEFT:  left = held;  break;
            case Input.Keys.D: case Input.Keys.RIGHT: right = held; break;
            default: return false;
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
        eventBus.publish(new MoveInputEvent(dx, dy));
    }
}
