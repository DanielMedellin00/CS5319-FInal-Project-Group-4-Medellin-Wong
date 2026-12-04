package com.medellinwong.RPG.Render;

import com.medellinwong.RPG.Enums.TargetType;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.ActionResolvedEvent;
import com.medellinwong.RPG.Events.BattleTriggeredEvent;
import com.medellinwong.RPG.Events.TickEvent;
import com.medellinwong.RPG.Player.Character;
import com.medellinwong.RPG.Systems.BattleState;
import com.medellinwong.RPG.Systems.TimingChallengeSystem;
import com.medellinwong.RPG.Systems.TimingChallengeSystem.Mark;
import com.medellinwong.RPG.Systems.TimingChallengeSystem.Mode;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class EnemyPoseTracker {

    public enum Pose { IDLE_A, IDLE_B, WINDUP, ATTACK_1, ATTACK_2, ATTACK_3, HURT, DEFEATED }

    public record PoseInfo(Pose pose, float offsetX, float offsetY, float secondsDead) { }

    public static final float IDLE_FRAME_TIME = 0.45f;
    public static final float WINDUP_LEAD = 0.55f;
    public static final float ATTACK_BEFORE = 0.08f;
    public static final float ATTACK_AFTER = 0.22f;
    public static final float HURT_TIME = 0.5f;
    public static final float CAST_TIME = 0.45f;

    private static final Pose[] ATTACK_POSES = {Pose.ATTACK_1, Pose.ATTACK_2, Pose.ATTACK_3};

    private final BattleState battleState;
    private final TimingChallengeSystem timing;

    private float time = 0f;
    private final Map<Character, Float> hurtAt = new IdentityHashMap<>();
    private final Map<Character, Float> castAt = new IdentityHashMap<>();
    private final Map<Character, Float> diedAt = new IdentityHashMap<>();

    public EnemyPoseTracker(EventBus eventBus, BattleState battleState, TimingChallengeSystem timing) {
        this.battleState = battleState;
        this.timing = timing;

        eventBus.subscribe(TickEvent.class, event -> time += event.deltaSeconds());

        eventBus.subscribe(BattleTriggeredEvent.class, event -> {
            hurtAt.clear();
            castAt.clear();
            diedAt.clear();
        });

        eventBus.subscribe(ActionResolvedEvent.class, this::onActionResolved);
    }

    private void onActionResolved(ActionResolvedEvent e) {
        boolean byParty = battleState.getParty().contains(e.actor());

        if (!byParty) {
            if (!e.action().isAttack()) {
                castAt.put(e.actor(), time);
            }
            return;
        }
        if (!e.action().isAttack() || e.power() <= 0f) {
            return;
        }

        List<Character> hit = e.targets().isEmpty() && e.action().getTargetType() == TargetType.ALL_ENEMIES
            ? battleState.getEnemies()
            : e.targets();

        for (Character enemy : hit) {
            hurtAt.put(enemy, time);
            if (!enemy.isAlive() && !diedAt.containsKey(enemy)) {
                diedAt.put(enemy, time + HURT_TIME);
            }
        }
    }

    public PoseInfo poseFor(Character enemy, int index) {
        if (timing.getMode() == Mode.PARRY && timing.getActor() == enemy) {
            PoseInfo attack = attackPose();
            if (attack != null) return attack;
        }

        if (enemy.isAlive()){
            Float hurt = hurtAt.get(enemy);
            if (hurt != null && time - hurt < HURT_TIME) {
                float progress = (time - hurt) / HURT_TIME;
                float shake = (float) Math.sin(time * 60f) * 3f * (1f - progress);
                return new PoseInfo(Pose.HURT, shake, 0f, -1f);
            }
        }
        else {
            Float died = diedAt.get(enemy);
            float secondsDead = died == null ? 99f : Math.max(0f, time - died);
            return new PoseInfo(Pose.DEFEATED, 0f, 0f, secondsDead);
        }

        Float cast = castAt.get(enemy);
        if (cast != null && time - cast < CAST_TIME) {
            return new PoseInfo(Pose.ATTACK_1, 0f, 2f, -1f);
        }

        int frame = (int) ((time + index * 0.2f) / IDLE_FRAME_TIME) % 2;
        return new PoseInfo(frame == 0 ? Pose.IDLE_A : Pose.IDLE_B, 0f, 0f, -1f);
    }

    private PoseInfo attackPose() {
        float t = timing.getTime();
        float[] hits = timing.getHitTimes();
        Mark[] marks = timing.getMarks();

        for (int i = 0; i < hits.length; i++) {
            float h = hits[i];
            if (t >= h - ATTACK_BEFORE && t <= h + ATTACK_AFTER) {
                Pose pose = ATTACK_POSES[i % ATTACK_POSES.length];
                boolean parried = marks[i] == Mark.HIT && t >= h;
                return new PoseInfo(pose, 0f, parried ? 5f : -8f, -1f);
            }
        }
        for (float h : hits) {
            if (t >= h - WINDUP_LEAD && t < h - ATTACK_BEFORE) {
                return new PoseInfo(Pose.WINDUP, 0f, 2f, -1f);
            }
        }
        return null;
    }
}
