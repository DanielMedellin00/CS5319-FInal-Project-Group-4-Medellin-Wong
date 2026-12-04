package com.medellinwong.RPG.Input;

import com.badlogic.gdx.Input;
import com.medellinwong.RPG.Enums.TimingInput;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.TimingInputEvent;

public class TimingChallengeContext implements InputContext {

    private final EventBus eventBus;

    public TimingChallengeContext(EventBus eventBus) {
        this.eventBus = eventBus;
    }

    @Override
    public boolean keyDown(int keycode) {
        TimingInput input = toTimingInput(keycode);
        if (input != null) {
            eventBus.publish(new TimingInputEvent(input));
        }
        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        return true;
    }

    static TimingInput toTimingInput(int keycode) {
        switch (keycode) {
            case Input.Keys.W: case Input.Keys.UP:    return TimingInput.UP;
            case Input.Keys.S: case Input.Keys.DOWN:  return TimingInput.DOWN;
            case Input.Keys.A: case Input.Keys.LEFT:  return TimingInput.LEFT;
            case Input.Keys.D: case Input.Keys.RIGHT: return TimingInput.RIGHT;
            case Input.Keys.SPACE:                    return TimingInput.PARRY;
            default:                                  return null;
        }
    }
}
