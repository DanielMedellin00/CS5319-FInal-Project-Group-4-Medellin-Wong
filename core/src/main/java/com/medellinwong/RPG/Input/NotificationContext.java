package com.medellinwong.RPG.Input;

import com.badlogic.gdx.Input;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.NotificationSeenEvent;

public class NotificationContext implements InputContext{

    private final EventBus eventBus;

    public NotificationContext(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Input.Keys.E ||
            keycode == Input.Keys.SPACE) {

            eventBus.publish(
                new NotificationSeenEvent()
            );

            return true;
        }

        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        return true;
    }
}
