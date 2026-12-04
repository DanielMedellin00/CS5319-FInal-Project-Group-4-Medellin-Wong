
package com.medellinwong.RPG.logic.services;

import com.medellinwong.RPG.logic.results.ActionResult;
import com.medellinwong.RPG.domain.actions.ActionCatalog;
import com.medellinwong.RPG.logic.state.BattleState;
import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.effects.Effect;
import com.medellinwong.RPG.domain.model.Character;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CombatService {

    private final BattleState battleState;

    public CombatService(BattleState battleState) {
        this.battleState = battleState;
    }

    public ActionResult resolve(Character actor,
                                Action action,
                                List<Character> targets,
                                float power,
                                String summary) {

        if (!actor.canUseAction(action)) {
            return new ActionResult (
                actor,
                ActionCatalog.get("NOTHING"),
                Collections.emptyList(),
                1f,
                action.getName() + " uses " + action.getManaCost() + " MP"
            );
        } else if (targets.size() == 1 && !targets.getFirst().isAlive()) {
            return new ActionResult (
                actor,
                ActionCatalog.get("NOTHING"),
                Collections.emptyList(),
                1f,
                "Enemy was already defeated"
            );
        }


        if (targets.isEmpty()) {
            targets = getTargets(actor, action);
        }

        if (targets.isEmpty()) {
            return new ActionResult(
                actor,
                action,
                targets,
                power,
                summary
            );
        }

        actor.spendMana(action.getManaCost());

        for (Character target : targets) {
            for (Effect effect : action.getEffects()) {
                effect.apply(target, power);
            }
        }

        return new ActionResult(
            actor,
            action,
            targets,
            power,
            summary
        );
    }

    private List<Character> getTargets(Character actor, Action action) {
        switch (action.getTargetType()) {
            case SINGLE_ENEMY:
            case SINGLE_ALLY:
                return Collections.emptyList();

            case ALL_ENEMIES:
                return getLivingCharacters(battleState.getEnemies());

            case ALL_ALLIES:
                return getLivingCharacters(battleState.getParty());

            case SELF:
                return actor.isAlive()
                    ? Collections.singletonList(actor)
                    : Collections.emptyList();

            default:
                return Collections.emptyList();
        }
    }

    private List<Character> getLivingCharacters(
        List<Character> characters
    ) {
        List<Character> living = new ArrayList<>();

        for (Character character : characters) {
            if (character.isAlive()) {
                living.add(character);
            }
        }

        return living;
    }
}
