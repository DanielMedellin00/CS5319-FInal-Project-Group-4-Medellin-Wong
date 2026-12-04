package com.medellinwong.RPG.logic.contracts;

import com.medellinwong.RPG.domain.enums.Direction;
import com.medellinwong.RPG.domain.world.Area;

public interface AreaChangeHandler {
    void onAreaChanged(Area area, float feetX, float feetY, Direction facing);
}
