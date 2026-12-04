package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.Enums.Direction;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.AreaChangedEvent;
import com.medellinwong.RPG.Events.MoveInputEvent;
import com.medellinwong.RPG.Events.PlayerMovedEvent;
import com.medellinwong.RPG.Events.TickEvent;
import com.medellinwong.RPG.Events.TileTriggerEvent;
import com.medellinwong.RPG.Events.WorldFocusEvent;
import com.medellinwong.RPG.Player.Player;
import com.medellinwong.RPG.World.CollisionMap;

public class MovementSystem {

    public static final float WALK_SPEED = 72f;

    public static final float DIAGONAL_SCALE = 0.7071f;

    private final EventBus eventBus;
    private final Player player;
    private CollisionMap map;

    private int inputDx = 0;
    private int inputDy = 0;
    private boolean focused = false;

    private int lastCol = -1;
    private int lastRow = -1;
    private int lastType = CollisionMap.WALK;

    public MovementSystem(EventBus eventBus, Player player, CollisionMap map) {
        this.eventBus = eventBus;
        this.player = player;
        this.map = map;

        eventBus.subscribe(MoveInputEvent.class, event -> {
            inputDx = event.dx();
            inputDy = event.dy();
        });

        eventBus.subscribe(WorldFocusEvent.class, event -> {
            focused = event.focused();
            if (!focused) {
                inputDx = 0;
                inputDy = 0;
                if (player.isMoving()) {
                    publishMove(player.getX(), player.getY(), player.getFacing(), false);
                }
            }
        });

        eventBus.subscribe(TickEvent.class, this::onTick);

        eventBus.subscribe(AreaChangedEvent.class, e -> {
            this.map = e.area().collision();
            spawn(e.feetX(), e.feetY(), e.facing());
        });
    }

    public void spawn(float feetX, float feetY, Direction facing) {
        lastCol = map.tileCol(feetX);
        lastRow = map.tileRow(feetY + 1);
        lastType = map.tileAt(lastCol, lastRow);
        publishMove(feetX, feetY, facing, false);
    }

    private void onTick(TickEvent tick) {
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
        float step = WALK_SPEED * tick.deltaSeconds() * (diagonal ? DIAGONAL_SCALE : 1f);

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
        boolean special = type == CollisionMap.DOOR || type == CollisionMap.WARP;
        boolean enteredNewKind = type != lastType;
        lastType = type;
        if (special && enteredNewKind) {
            eventBus.publish(new TileTriggerEvent(type, col, row));
        }
    }

    private void publishMove(float x, float y, Direction facing, boolean moving) {
        eventBus.publish(new PlayerMovedEvent(x, y, facing, moving));
    }
}
