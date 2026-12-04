package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.logic.contracts.PlayerMovementHandler;
import com.medellinwong.RPG.logic.contracts.TileTriggerHandler;
import com.medellinwong.RPG.domain.enums.Direction;
import com.medellinwong.RPG.logic.state.PlayerState;
import com.medellinwong.RPG.domain.world.Area;
import com.medellinwong.RPG.domain.world.CollisionMap;

public class MovementService {

    public static final float WALK_SPEED = 72f;
    public static final float DIAGONAL_SCALE = 0.7071f;

    private final PlayerState player;
    private final TileTriggerHandler tileTriggerHandler;
    private final PlayerMovementHandler playerMovementHandler;
    private CollisionMap map;

    private int inputDx = 0;
    private int inputDy = 0;
    private boolean focused = false;

    private int lastCol = -1;
    private int lastRow = -1;
    private int lastType = CollisionMap.WALK;

    public MovementService(
        PlayerState player,
        CollisionMap map,
        TileTriggerHandler tileTriggerHandler,
        PlayerMovementHandler playerMovementHandler
    ) {
        this.player = player;
        this.map = map;
        this.tileTriggerHandler = tileTriggerHandler;
        this.playerMovementHandler = playerMovementHandler;
    }

    public void setInputDirection(int dx, int dy) {
        inputDx = dx;
        inputDy = dy;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;

        if (!focused) {
            inputDx = 0;
            inputDy = 0;

            if (player.isMoving()) {
                publishMove(
                    player.getX(),
                    player.getY(),
                    player.getFacing(),
                    false
                );
            }
        }
    }

    public void update(float deltaSeconds) {
        onTick(deltaSeconds);
    }

    public void onAreaChanged(Area area, float feetX, float feetY, Direction facing) {
        this.map = area.collision();
        spawn(feetX, feetY, facing);
    }

    public void spawn(float feetX, float feetY, Direction facing) {
        lastCol = map.tileCol(feetX);
        lastRow = map.tileRow(feetY + 1);
        lastType = map.tileAt(lastCol, lastRow);
        publishMove(feetX, feetY, facing, false);
    }

    private void onTick(float deltaSeconds) {
        if (!focused || map == null) {
            return;
        }

        Direction dir = Direction.fromVector(inputDx, inputDy);

        if (dir == null) {
            if (player.isMoving()) {
                publishMove(player.getX(), player.getY(), player.getFacing(), false);
            }
            return;
        }

        boolean diagonal = dir.dx != 0 && dir.dy != 0;
        float step = WALK_SPEED * deltaSeconds * (diagonal ? DIAGONAL_SCALE : 1f);

        float x = player.getX();
        float y = player.getY();
        float wantX = x + dir.dx * step;
        float wantY = y + dir.dy * step;

        if (map.feetFit(wantX, y)) {
            x = wantX;
        }
        if (map.feetFit(x, wantY)) {
            y = wantY;
        }

        publishMove(x, y, dir, true);
        checkTileTrigger(x, y);
    }

    private void checkTileTrigger(float x, float y) {
        int col = map.tileCol(x);
        int row = map.tileRow(y + 1);

        if (col == lastCol && row == lastRow) {
            return;
        }

        lastCol = col;
        lastRow = row;

        int type = map.tileAt(col, row);
        boolean special = type == CollisionMap.DOOR
            || type == CollisionMap.WARP;
        boolean enteredNewKind = type != lastType;

        lastType = type;

        if (special && enteredNewKind) {
            tileTriggerHandler.onTileTriggered(type, col, row);
        }
    }

    private void publishMove(float x, float y, Direction facing, boolean moving) {
        player.updateMovement(x, y, facing, moving);

        playerMovementHandler.onPlayerMoved(
            x,
            y,
            facing,
            moving
        );
    }
}
