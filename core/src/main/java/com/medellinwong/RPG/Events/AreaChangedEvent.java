package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Enums.Direction;
import com.medellinwong.RPG.World.Area;

public record AreaChangedEvent(Area area, float feetX, float feetY, Direction facing) { }
