package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.Enums.TimingInput;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.ActionRequestedEvent;
import com.medellinwong.RPG.Events.ActionResolvedEvent;
import com.medellinwong.RPG.Events.TickEvent;
import com.medellinwong.RPG.Events.TimingChallengeFinishedEvent;
import com.medellinwong.RPG.Events.TimingChallengeStartedEvent;
import com.medellinwong.RPG.Events.TimingInputEvent;
import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Character;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class TimingChallengeSystem {

    public enum Mode { NONE, COMBO, PARRY }

    public enum Mark { PENDING, HIT, MISSED }

    public static final int COMBO_LENGTH = 4;
    public static final float COMBO_TIME_LIMIT = 3.0f;
    public static final float COMBO_BONUS_PER_ARROW = 0.25f;

    public static final float PARRY_WINDOW = 0.15f;
    public static final float PARRY_FIRST_HIT = 1.2f;
    public static final float PARRY_GAP_MIN = 0.55f;
    public static final float PARRY_GAP_MAX = 0.95f;
    public static final float RING_LEAD_TIME = 0.9f;

    public static final float RESULT_PAUSE = 0.7f;

    private final EventBus eventBus;
    private final BattleState battleState;
    private final Random rng;

    private Mode mode = Mode.NONE;
    private Character actor;
    private Action action;
    private List<Character> targets;

    private float time;
    private int index;
    private int successes;
    private Mark[] marks = new Mark[0];
    private TimingInput[] sequence = new TimingInput[0];
    private float[] hitTimes = new float[0];

    private boolean finished;
    private float resultTimer;
    private float power = 1f;

    public TimingChallengeSystem(EventBus eventBus, BattleState battleState, Random rng) {
        this.eventBus = eventBus;
        this.battleState = battleState;
        this.rng = rng;

        eventBus.subscribe(ActionRequestedEvent.class, this::onActionRequested);
        eventBus.subscribe(TimingInputEvent.class, e -> onInput(e.input()));
        eventBus.subscribe(TickEvent.class, e -> onTick(e.deltaSeconds()));
    }

    private void onActionRequested(ActionRequestedEvent e) {
        Character who = e.getActor();
        Action what = e.getAction();

        if (mode != Mode.NONE || !what.isAttack() || !who.canUseAction(what)) {
            eventBus.publish(new ActionResolvedEvent(who, what, e.getTargets(), 1f, ""));
            return;
        }

        if (mode != Mode.NONE || !what.isAttack()) {
            eventBus.publish(new ActionResolvedEvent(who, what, e.getTargets(), 1f, ""));
            return;
        } else if (e.getTargets().size() == 1 && !e.getTargets().getFirst().isAlive()) {
            eventBus.publish(new ActionResolvedEvent(who, what, e.getTargets(), 1f, ""));
            return;
        } else if (!who.canUseAction(what)) {
            eventBus.publish(new ActionResolvedEvent(who, what, e.getTargets(), 1f, ""));
            return;
        }

        actor = who;
        action = what;
        targets = new ArrayList<>(e.getTargets());
        time = 0f;
        index = 0;
        successes = 0;
        finished = false;
        power = 1f;

        if (battleState.getParty().contains(who)) {
            startCombo();
        } else {
            startParry(what.getHits());
        }
    }

    private void startCombo() {
        mode = Mode.COMBO;
        sequence = new TimingInput[COMBO_LENGTH];
        for (int i = 0; i < COMBO_LENGTH; i++) {
            sequence[i] = TimingInput.ARROWS[rng.nextInt(TimingInput.ARROWS.length)];
        }
        marks = new Mark[COMBO_LENGTH];
        Arrays.fill(marks, Mark.PENDING);
        eventBus.publish(new TimingChallengeStartedEvent(Mode.COMBO));
    }

    private void startParry(int hits) {
        mode = Mode.PARRY;
        hitTimes = new float[hits];
        float t = PARRY_FIRST_HIT;
        for (int i = 0; i < hits; i++) {
            hitTimes[i] = t;
            t += PARRY_GAP_MIN + rng.nextFloat() * (PARRY_GAP_MAX - PARRY_GAP_MIN);
        }
        marks = new Mark[hits];
        Arrays.fill(marks, Mark.PENDING);
        eventBus.publish(new TimingChallengeStartedEvent(Mode.PARRY));
    }

    private void onInput(TimingInput input) {
        if (mode == Mode.NONE || finished) {
            return;
        }

        if (mode == Mode.COMBO) {
            if (input == TimingInput.PARRY) {
                return;
            }
            if (input == sequence[index]) {
                marks[index] = Mark.HIT;
                successes++;
                index++;
                if (index == sequence.length) {
                    finish();
                }
            } else {
                missRemaining();
                finish();
            }
            return;
        }

        if (input != TimingInput.PARRY) {
            return;
        }
        if (index >= hitTimes.length) {
            return;
        }

        float offset = time - hitTimes[index];
        marks[index] = Math.abs(offset) <= PARRY_WINDOW ? Mark.HIT : Mark.MISSED;
        if (marks[index] == Mark.HIT) {
            successes++;
        }
        index++;
        if (index == hitTimes.length) {
            finish();
        }
    }

    private void onTick(float dt) {
        if (mode == Mode.NONE) {
            return;
        }
        time += dt;

        if (finished) {
            resultTimer -= dt;
            if (resultTimer <= 0f) {
                complete();
            }
            return;
        }

        if (mode == Mode.COMBO) {
            if (time >= COMBO_TIME_LIMIT) {
                missRemaining();
                finish();
            }
        } else {
            while (index < hitTimes.length && time > hitTimes[index] + PARRY_WINDOW) {
                marks[index] = Mark.MISSED;
                index++;
            }
            if (index == hitTimes.length) {
                finish();
            }
        }
    }

    private void missRemaining() {
        for (int i = index; i < marks.length; i++) {
            marks[i] = Mark.MISSED;
        }
        index = marks.length;
    }

    private void finish() {
        finished = true;
        resultTimer = RESULT_PAUSE;
        power = calculatePower(mode, successes, marks.length);
    }

    public static float calculatePower(Mode mode, int successes, int total) {
        if (mode == Mode.COMBO) {
            return 1f + COMBO_BONUS_PER_ARROW * successes;
        }
        if (mode == Mode.PARRY) {
            return (total - successes) / (float) total;
        }
        return 1f;
    }

    private void complete() {
        Mode endedMode = mode;
        int total = marks.length;
        String summary = buildSummary(endedMode, successes, total, power);

        mode = Mode.NONE;

        eventBus.publish(new TimingChallengeFinishedEvent(endedMode, successes, total, power));
        eventBus.publish(new ActionResolvedEvent(actor, action, targets, power, summary));
    }

    private static String buildSummary(Mode mode, int successes, int total, float power) {
        if (mode == Mode.COMBO) {
            if (successes == total) {
                return String.format("PERFECT combo! x%.2f damage", power);
            }
            return String.format("Combo %d/%d. x%.2f damage", successes, total, power);
        }
        if (successes == total) {
            return "Perfect parry! No damage!";
        }
        return String.format("Parried %d/%d hits.", successes, total);
    }

    public Mode getMode() { return mode; }
    public boolean isFinished() { return finished; }
    public float getTime() { return time; }
    public int getIndex() { return index; }
    public int getSuccesses() { return successes; }
    public float getPower() { return power; }
    public Mark[] getMarks() { return marks.clone(); }
    public TimingInput[] getSequence() { return sequence.clone(); }
    public float[] getHitTimes() { return hitTimes.clone(); }
    public float getComboTimeLeft() { return Math.max(0f, COMBO_TIME_LIMIT - time); }
    public Character getActor() { return actor; }
}
