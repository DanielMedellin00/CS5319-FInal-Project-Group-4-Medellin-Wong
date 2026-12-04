package com.medellinwong.RPG.presentation.input;

import com.badlogic.gdx.Input;
import com.medellinwong.RPG.domain.enums.TimingInput;
import com.medellinwong.RPG.logic.services.TimingChallengeService;

public class TimingChallengeContext implements InputContext {

    private final TimingChallengeService timingChallengeService;

    public TimingChallengeContext(TimingChallengeService timingChallengeService) {
        this.timingChallengeService = timingChallengeService;
    }

    @Override
    public boolean keyDown(int keycode) {
        TimingInput input = toTimingInput(keycode);

        if (input != null) {
            timingChallengeService.handleTimingInput(input);
        }

        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        return true;
    }

    static TimingInput toTimingInput(int keycode) {
        switch (keycode) {
            case Input.Keys.W:
            case Input.Keys.UP:
                return TimingInput.UP;

            case Input.Keys.S:
            case Input.Keys.DOWN:
                return TimingInput.DOWN;

            case Input.Keys.A:
            case Input.Keys.LEFT:
                return TimingInput.LEFT;

            case Input.Keys.D:
            case Input.Keys.RIGHT:
                return TimingInput.RIGHT;

            case Input.Keys.SPACE:
                return TimingInput.PARRY;

            default:
                return null;
        }
    }
}
