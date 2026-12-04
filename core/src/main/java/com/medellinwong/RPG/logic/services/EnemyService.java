package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.logic.contracts.EnemyEncounterHandler;
import com.medellinwong.RPG.domain.enums.BattleOutcome;
import com.medellinwong.RPG.domain.enums.Direction;
import com.medellinwong.RPG.logic.state.PlayerState;
import com.medellinwong.RPG.domain.world.Area;
import com.medellinwong.RPG.domain.world.CollisionMap;
import com.medellinwong.RPG.domain.world.RoamingEnemy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class EnemyService {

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

    private final EnemyEncounterHandler encounterHandler;
    private CollisionMap map;
    private final PlayerState player;
    private final Random rng;

    private final Map<String, List<RoamingEnemy>> enemiesByArea = new HashMap<>();
    private List<RoamingEnemy> enemies = new ArrayList<>();
    private RoamingEnemy engaged = null;
    private float grace = 0f;
    private boolean focused = false;

    public EnemyService(
        EnemyEncounterHandler encounterHandler,
        CollisionMap map,
        PlayerState player,
        Random rng
    ) {
        this.encounterHandler = encounterHandler;
        this.map = map;
        this.player = player;
        this.rng = rng;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    public void onAreaChanged(Area area) {
        map = area.collision();

        enemies = enemiesByArea.computeIfAbsent(area.id(), id -> {
            List<RoamingEnemy> list = new ArrayList<>();

            for (Area.EnemySpawn s : area.enemies()) {
                list.add(new RoamingEnemy(
                    s.type(),
                    map.tileCenterX(s.col()),
                    map.tileBottomY(s.row()),
                    s.stationary()
                ));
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

    public void update(float deltaSeconds) {
        if (!focused || map == null) {
            return;
        }
        float dt = deltaSeconds;
        grace = Math.max(0f, grace - dt);

        for (RoamingEnemy enemy : enemies) {
            updateEnemy(enemy, dt);
        }

        checkTouch();
    }

    private void updateEnemy(RoamingEnemy e, float dt) {
        e.updateAnimation(dt);

        if (e.getStunTimer() > 0f) {
            e.updateStun(dt);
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
            e.setWanderTimer(e.getWanderTimer() - dt);
            if (e.getWanderTimer() <= 0f) {
                e.setWanderTimer(1f + rng.nextFloat() * 1.5f);
                e.setWanderDir(rng.nextInt(4) == 0 ? null : WANDER_DIRS[rng.nextInt(WANDER_DIRS.length)]);
            }
            if (e.getWanderDir() == null) {
                e.setMoving(false);
                return;
            }
            vx = e.getWanderDir().dx * WANDER_SPEED;
            vy = e.getWanderDir().dy * WANDER_SPEED;
        }

        float x = e.getX();
        float y = e.getY();
        boolean moved = false;
        if (map.feetFit(x + vx * dt, y)) { x += vx * dt; moved = true; }
        if (map.feetFit(x, y + vy * dt)) { y += vy * dt; moved = true; }

        if (!moved) {
            e.setWanderTimer(0f);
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
                encounterHandler.onEnemyTouched(e.getType());
                return;
            }
        }
    }

    public void onBattleEnded(BattleOutcome outcome) {
        if (engaged == null) {
            return;
        }

        if (outcome == BattleOutcome.VICTORY) {
            enemies.remove(engaged);
        } else {
            engaged.setStunTimer(STUN_TIME);
        }

        engaged = null;
        grace = POST_BATTLE_GRACE;
    }
}
