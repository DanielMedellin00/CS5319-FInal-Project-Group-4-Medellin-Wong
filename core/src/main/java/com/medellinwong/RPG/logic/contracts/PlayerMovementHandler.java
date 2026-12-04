package com.medellinwong.RPG.logic.contracts;

import com.medellinwong.RPG.domain.enums.Direction;

public interface PlayerMovementHandler {
    void onPlayerMoved(float x, float y, Direction facing, boolean moving);
}
