package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.Enums.BattleOutcome;
import com.medellinwong.RPG.Enums.Direction;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.AreaChangedEvent;
import com.medellinwong.RPG.Events.BattleEndedEvent;
import com.medellinwong.RPG.Events.EnemyTouchedEvent;
import com.medellinwong.RPG.Events.TickEvent;
import com.medellinwong.RPG.Events.WorldFocusEvent;
import com.medellinwong.RPG.Player.Player;
import com.medellinwong.RPG.World.Area;
import com.medellinwong.RPG.World.CollisionMap;
import com.medellinwong.RPG.World.RoamingEnemy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class EnemySystem {

    public static final float WANDER_SPEED = 22f;
    public static final float CHASE_SPEED = 40f;
    public static final float CHASE_RADIUS = 70f;
    public static final float TOUCH_DISTANCE = 12f;
    public static final float POST_BATTLE_GRACE = 2.0f;
    public static final float STUN_TIME = 3.0f;
    public static final float BOSS_TOUCH_DISTANCE = 18f;
    public static final float ARRIVAL_GRACE = 1.5f;

    private static final Direction[] WANDER_DIRS = {
        Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT
    };

    private final EventBus eventBus;
    private CollisionMap map;
    private final Player player;
    private final Random rng;

    private final Map<String, List<RoamingEnemy>> enemiesByArea = new HashMap<>();
    private List<RoamingEnemy> enemies = new ArrayList<>();
    private RoamingEnemy engaged = null;
    private float grace = 0f;
    private boolean focused = false;

    public EnemySystem(EventBus eventBus, CollisionMap map, Player player, Random rng) {
        this.eventBus = eventBus;
        this.map = map;
        this.player = player;
        this.rng = rng;

        eventBus.subscribe(TickEvent.class, this::onTick);
        eventBus.subscribe(WorldFocusEvent.class, e -> focused = e.focused());
        eventBus.subscribe(BattleEndedEvent.class, this::onBattleEnded);
        eventBus.subscribe(AreaChangedEvent.class, this::onAreaChanged);
    }

    private void onAreaChanged(AreaChangedEvent event) {
        Area area = event.area();
        map = area.collision();
        enemies = enemiesByArea.computeIfAbsent(area.id(), id -> {
            List<RoamingEnemy> list = new ArrayList<>();
            for (Area.EnemySpawn s : area.enemies()) {
                list.add(new RoamingEnemy(s.type(), map.tileCenterX(s.col()), map.tileBottomY(s.row()), s.stationary()));
            }
            return list;
        });
        grace = ARRIVAL_GRACE;
    }

    public RoamingEnemy spawn(String type, float feetX, float feetY) {
        RoamingEnemy enemy = new RoamingEnemy(type, feetX, feetY);
        enemies.add(enemy);
        return enemy;
    }

    public List<RoamingEnemy> getEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    private void onTick(TickEvent tick) {
        if (!focused || map == null) {
            return;
        }
        float dt = tick.deltaSeconds();
        grace = Math.max(0f, grace - dt);

        for (RoamingEnemy enemy : enemies) {
            updateEnemy(enemy, dt);
        }

        checkTouch();
    }

    private void updateEnemy(RoamingEnemy e, float dt) {
        e.animTime += dt;

        if (e.stunTimer > 0f) {
            e.stunTimer -= dt;
            e.setMoving(false);
            return;
        }

        if (e.isStationary()) {
            e.setMoving(false);
            return;
        }

        float toPlayerX = player.getX() - e.getX();
        float toPlayerY = player.getY() - e.getY();
        float distance = (float) Math.hypot(toPlayerX, toPlayerY);

        float vx;
        float vy;

        if (distance < CHASE_RADIUS && distance > 0.5f && grace <= 0f) {
            vx = toPlayerX / distance * CHASE_SPEED;
            vy = toPlayerY / distance * CHASE_SPEED;
        } else {
            e.wanderTimer -= dt;
            if (e.wanderTimer <= 0f) {
                e.wanderTimer = 1f + rng.nextFloat() * 1.5f;
                e.wanderDir = rng.nextInt(4) == 0 ? null : WANDER_DIRS[rng.nextInt(WANDER_DIRS.length)];
            }
            if (e.wanderDir == null) {
                e.setMoving(false);
                return;
            }
            vx = e.wanderDir.dx * WANDER_SPEED;
            vy = e.wanderDir.dy * WANDER_SPEED;
        }

        float x = e.getX();
        float y = e.getY();
        boolean moved = false;
        if (map.feetFit(x + vx * dt, y)) { x += vx * dt; moved = true; }
        if (map.feetFit(x, y + vy * dt)) { y += vy * dt; moved = true; }

        if (!moved) {
            e.wanderTimer = 0f;
        }

        e.setPosition(x, y);
        e.setMoving(moved);
        int dx = Math.abs(vx) >= Math.abs(vy) ? (int) Math.signum(vx) : 0;
        int dy = Math.abs(vy) > Math.abs(vx) ? (int) Math.signum(vy) : 0;
        Direction facing = Direction.fromVector(dx, dy);
        if (facing != null) {
            e.setFacing(facing);
        }
    }

    private void checkTouch() {
        if (grace > 0f || engaged != null) {
            return;
        }
        for (RoamingEnemy e : enemies) {
            if (e.isStunned()) continue;
            float distance = (float) Math.hypot(player.getX() - e.getX(), player.getY() - e.getY());
            float reach = e.isStationary() ? BOSS_TOUCH_DISTANCE : TOUCH_DISTANCE;
            if (distance < reach) {
                engaged = e;
                eventBus.publish(new EnemyTouchedEvent(e.getType()));
                return;
            }
        }
    }

    private void onBattleEnded(BattleEndedEvent event) {
        if (engaged == null) {
            return;
        }
        if (event.getOutcome() == BattleOutcome.VICTORY) {
            enemies.remove(engaged);
        } else {
            engaged.stunTimer = STUN_TIME;
        }
        engaged = null;
        grace = POST_BATTLE_GRACE;
    }
}
