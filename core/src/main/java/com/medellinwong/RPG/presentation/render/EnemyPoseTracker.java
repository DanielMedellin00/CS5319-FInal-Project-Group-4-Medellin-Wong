package com.medellinwong.RPG.presentation.render;

import com.medellinwong.RPG.logic.results.ActionResult;
import com.medellinwong.RPG.logic.contracts.ActionResolvedHandler;
import com.medellinwong.RPG.domain.enums.TargetType;
import com.medellinwong.RPG.domain.model.Character;
import com.medellinwong.RPG.logic.state.BattleState;
import com.medellinwong.RPG.logic.services.TimingChallengeService;
import com.medellinwong.RPG.logic.services.TimingChallengeService.Mark;
import com.medellinwong.RPG.logic.services.TimingChallengeService.Mode;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;


public class EnemyPoseTracker implements ActionResolvedHandler {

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
    private final TimingChallengeService timing;

    private float time = 0f;

    private final Map<Character, Float> hurtAt = new IdentityHashMap<>();
    private final Map<Character, Float> castAt = new IdentityHashMap<>();
    private final Map<Character, Float> diedAt = new IdentityHashMap<>();

    public EnemyPoseTracker(BattleState battleState, TimingChallengeService timing) {
        this.battleState = battleState;
        this.timing = timing;
    }

    public void update(float deltaSeconds) {
        time += deltaSeconds;
    }

    public void onBattleStarted() {
        hurtAt.clear();
        castAt.clear();
        diedAt.clear();
    }

    @Override
    public void onActionResolved(ActionResult result) {
        boolean byParty = battleState.getParty().contains(result.actor());

        if (!byParty) {
            if (!result.action().isAttack()) {
                castAt.put(result.actor(), time);
            }
            return;
        }

        if (!result.action().isAttack() || result.power() <= 0f) {
            return;
        }

        List<Character> hit =
            result.targets().isEmpty()
                && result.action().getTargetType() == TargetType.ALL_ENEMIES
                ? battleState.getEnemies()
                : result.targets();

        for (Character enemy : hit) {
            if (enemy.isAlive()){
                hurtAt.put(enemy, time);
            }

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
