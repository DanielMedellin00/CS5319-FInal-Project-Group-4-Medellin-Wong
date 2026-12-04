package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.logic.contracts.ActionCompletionHandler;
import com.medellinwong.RPG.logic.contracts.ActionResolvedHandler;
import com.medellinwong.RPG.logic.results.ActionResult;
import com.medellinwong.RPG.domain.enums.TimingInput;
import com.medellinwong.RPG.logic.state.BattleState;
import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.model.Character;

import java.util.*;


public class TimingChallengeService {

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

    private final BattleState battleState;
    private final CombatService combatService;
    private ActionCompletionHandler actionCompletionHandler;
    private ActionResolvedHandler actionResolvedHandler;
    private final Random rng;

    private boolean challengeJustStarted;
    private boolean challengeJustFinished;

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

    public TimingChallengeService(
        BattleState battleState,
        CombatService combatService,
        Random rng
    ) {
        this.battleState = battleState;
        this.combatService = combatService;
        this.rng = rng;
    }

    public void setActionResolvedHandler(ActionResolvedHandler handler) {
        this.actionResolvedHandler = handler;
    }

    public void handleTimingInput(TimingInput input) {
        onInput(input);
    }

    public void update(float deltaSeconds) {
        onTick(deltaSeconds);
    }

    public void setActionCompletionHandler(ActionCompletionHandler handler) {
        this.actionCompletionHandler = handler;
    }


    private void resolveAction(
        Character actor,
        Action action,
        List<Character> chosenTargets,
        float power,
        String summary
    ) {
        ActionResult result = combatService.resolve(
            actor,
            action,
            chosenTargets,
            power,
            summary
        );

        actionResolvedHandler.onActionResolved(result);
        actionCompletionHandler.onActionCompleted(result);
    }

    public void handleActionRequested(
        Character who,
        Action what,
        List<Character> requestedTargets
    ) {
        challengeJustStarted = false;
        challengeJustFinished = false;

        if (mode != Mode.NONE || !what.isAttack()) {
            resolveAction(who, what, requestedTargets, 1f, "");
            return;
        } else if (requestedTargets.size() == 1 && !requestedTargets.getFirst().isAlive()) {
            resolveAction(who, what, requestedTargets, 1f, "");
            return;
        } else if (!who.canUseAction(what)) {
            resolveAction(who, what, requestedTargets, 1f, "");
            return;
        }

        actor = who;
        action = what;
        targets = new ArrayList<>(requestedTargets);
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
        challengeJustStarted = true;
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
        challengeJustStarted = true;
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

        challengeJustFinished = true;

        resolveAction(actor, action, targets, power, summary);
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

    public boolean consumeChallengeStarted() {
        boolean started = challengeJustStarted;
        challengeJustStarted = false;
        return started;
    }

    public boolean consumeChallengeFinished() {
        boolean finished = challengeJustFinished;
        challengeJustFinished = false;
        return finished;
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
