package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.AreaChangedEvent;
import com.medellinwong.RPG.Events.NotificationSendEvent;
import com.medellinwong.RPG.Events.TileTriggerEvent;
import com.medellinwong.RPG.World.Area;
import com.medellinwong.RPG.World.CollisionMap;

import java.util.Map;

public class AreaSystem {

    private final EventBus eventBus;
    private final Map<String, Area> areas;
    private Area current;

    public AreaSystem(EventBus eventBus, Map<String, Area> areas) {
        this.eventBus = eventBus;
        this.areas = areas;

        eventBus.subscribe(TileTriggerEvent.class, e -> {
            if (e.tileType() != CollisionMap.WARP || current == null) return;
            Area.Warp warp = current.warpAt(e.col(), e.row());
            if (warp != null) {
                enter(warp.toArea(), warp.destination());
            }
        });
    }

    public void start(String areaId) {
        Area area = get(areaId);
        enter(areaId, area.start());
    }

    private void enter(String areaId, Area.Spot spot) {
        current = get(areaId);
        CollisionMap map = current.collision();
        eventBus.publish(new AreaChangedEvent(current,
            map.tileCenterX(spot.col()), map.tileBottomY(spot.row()), spot.facing()));

        if (!current.enterMessage().isEmpty()) {
            eventBus.publish(new NotificationSendEvent(current.enterMessage()));
        }
    }

    private Area get(String areaId) {
        Area area = areas.get(areaId);
        if (area == null) {
            throw new IllegalArgumentException("No area called '" + areaId + "' (is assets/world/" + areaId + ".json there?)");
        }
        return area;
    }

    public Area getCurrentArea() {
        return current;
    }
}
