package com.medellinwong.RPG.domain.actions;

import com.medellinwong.RPG.domain.enums.TargetType;
import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.effects.DamageEffect;
import com.medellinwong.RPG.domain.effects.HealEffect;

import java.util.HashMap;
import java.util.Map;

public class ActionCatalog {

    private static final Map<String, Action> ACTIONS = new HashMap<>();

    static {
        Action heal = new Action("Heal", "Heals", 10, TargetType.SINGLE_ALLY);
        heal.addEffect(new HealEffect(20));
        register("HEAL", heal);

        Action slash = new Action("Slash", "Slashes an enemy", 0, TargetType.SINGLE_ENEMY);
        slash.addEffect(new DamageEffect(15));
        register("SLASH", slash);

        Action poke = new Action("Poke", "Pokes an enemy", 0, TargetType.SINGLE_ENEMY);
        poke.addEffect(new DamageEffect(5));
        register("POKE", poke);

        Action spin = new Action("Spin", "Spins to hit all enemies", 5, TargetType.ALL_ENEMIES);
        spin.addEffect(new DamageEffect(5));
        register("SPIN", spin);

        Action fireball = new Action("Fireball", "Shoots a fireball", 15, TargetType.ALL_ENEMIES);
        fireball.addEffect(new DamageEffect(15));
        register("FIREBALL", fireball);

        Action iceBeam = new Action("Ice Beam", "Shoots an ice beam at an enemy", 10, TargetType.SINGLE_ENEMY);
        iceBeam.addEffect(new DamageEffect(25));
        register("ICE_BEAM", iceBeam);

        Action healAll = new Action("Heal All", "Heals all allies", 25, TargetType.ALL_ALLIES);
        healAll.addEffect(new HealEffect(15));
        register("HEAL_ALL", healAll);

        Action dissolve = new Action("Dissolve", "Dissolves an enemy", 0, TargetType.SINGLE_ENEMY);
        dissolve.addEffect(new DamageEffect(15));
        register("DISSOLVE", dissolve);

        Action slam = new Action("Slam", "Slams the ground, hitting all enemies", 0, TargetType.ALL_ENEMIES);
        slam.addEffect(new DamageEffect(15));
        register("SLAM", slam);

        Action tripleClaw = new Action("Triple Claw", "Claws three times", 0, TargetType.SINGLE_ENEMY);
        tripleClaw.addEffect(new DamageEffect(12));
        register("TRIPLE_CLAW", tripleClaw.withHits(3));

        Action maskBite = new Action("Mask Bite", "Bites with its mask", 0, TargetType.SINGLE_ENEMY);
        maskBite.addEffect(new DamageEffect(7));
        register("MASK_BITE", maskBite);

        Action doubleSlash = new Action("Double Slash", "Two heavy sword swings", 0, TargetType.SINGLE_ENEMY);
        doubleSlash.addEffect(new DamageEffect(16));
        register("DOUBLE_SLASH", doubleSlash.withHits(2));

        Action witheredSweep = new Action("Withered Sweep", "A wide swing at the whole party", 4, TargetType.ALL_ENEMIES);
        witheredSweep.addEffect(new DamageEffect(8));
        register("WITHERED_SWEEP", witheredSweep);

        Action goggleBeam = new Action("Goggle Beam", "Fires beams from its goggles three times", 0, TargetType.SINGLE_ENEMY);
        goggleBeam.addEffect(new DamageEffect(21));
        register("GOGGLE_BEAM", goggleBeam.withHits(3));

        Action grinCrush = new Action("Grin Crush", "A two-hit headbutt with a terrible grin", 0, TargetType.SINGLE_ENEMY);
        grinCrush.addEffect(new DamageEffect(16));
        register("GRIN_CRUSH", grinCrush.withHits(2));

        Action mindWave = new Action("Mind Wave", "A humming wave that hits the whole party", 8, TargetType.ALL_ENEMIES);
        mindWave.addEffect(new DamageEffect(9));
        register("MIND_WAVE", mindWave);

        Action nothing = new Action("nothing", "Default move when a move takes too much mana", 0, TargetType.SELF);
        nothing.addEffect(new DamageEffect(0));
        register("NOTHING", nothing);

        Action suckaPunch = new Action("Sucka Punch", "A cheap shot to one enemy", 0, TargetType.SINGLE_ENEMY);
        suckaPunch.addEffect(new DamageEffect(15));
        register("SUCKA_PUNCH", suckaPunch);

        Action roundHouse = new Action("Round House", "A spinning kick that hits every enemy", 5, TargetType.ALL_ENEMIES);
        roundHouse.addEffect(new DamageEffect(8));
        register("ROUND_HOUSE", roundHouse);

        Action fireFist = new Action("Fire Fist", "A blazing punch to one enemy", 10, TargetType.SINGLE_ENEMY);
        fireFist.addEffect(new DamageEffect(24));
        register("FIRE_FIST", fireFist);

        Action goldRush = new Action("Gold Rush", "A golden dash through every enemy", 8, TargetType.ALL_ENEMIES);
        goldRush.addEffect(new DamageEffect(10));
        register("GOLD_RUSH", goldRush);

        Action chainChop = new Action("Chain Chop", "A heavy chop to one enemy", 6, TargetType.SINGLE_ENEMY);
        chainChop.addEffect(new DamageEffect(20));
        register("CHAIN_CHOP", chainChop);

        Action iceSpike = new Action("Ice Spike", "A sharp spike of ice at one enemy", 4, TargetType.SINGLE_ENEMY);
        iceSpike.addEffect(new DamageEffect(14));
        register("ICE_SPIKE", iceSpike);

    }

    private static void register(String id, Action action) {
        ACTIONS.put(id.toUpperCase(), action);
    }

    public static Action get(String id) {
        Action action = ACTIONS.get(id.toUpperCase());
        if (action == null) {
            throw new IllegalArgumentException("Unknown action ID in JSON: " + id);
        }
        return action;
    }

    private ActionCatalog() {}
}
