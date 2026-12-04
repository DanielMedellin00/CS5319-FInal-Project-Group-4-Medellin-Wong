package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.logic.contracts.AreaChangeHandler;
import com.medellinwong.RPG.logic.contracts.NotificationOutput;
import com.medellinwong.RPG.domain.world.Area;
import com.medellinwong.RPG.domain.world.CollisionMap;

import java.util.Map;

public class AreaService {

    private final AreaChangeHandler areaChangeHandler;
    private final NotificationOutput notificationOutput;
    private final Map<String, Area> areas;
    private Area current;

    public AreaService(
        AreaChangeHandler areaChangeHandler,
        NotificationOutput notificationOutput,
        Map<String, Area> areas
    ) {
        this.areaChangeHandler = areaChangeHandler;
        this.notificationOutput = notificationOutput;
        this.areas = areas;
    }

    public void handleTileTrigger(int tileType, int col, int row) {
        if (tileType != CollisionMap.WARP || current == null) {
            return;
        }

        Area.Warp warp = current.warpAt(col, row);

        if (warp != null) {
            enter(warp.toArea(), warp.destination());
        }
    }

    public void start(String areaId) {
        Area area = get(areaId);
        enter(areaId, area.start());
    }

    private void enter(String areaId, Area.Spot spot) {
        current = get(areaId);

        CollisionMap map = current.collision();

        areaChangeHandler.onAreaChanged(
            current,
            map.tileCenterX(spot.col()),
            map.tileBottomY(spot.row()),
            spot.facing()
        );

        if (!current.enterMessage().isEmpty()) {
            notificationOutput.showNotification(current.enterMessage());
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
