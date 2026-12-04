package com.medellinwong.RPG.Systems;

import com.medellinwong.RPG.Actions;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.ActionCompletedEvent;
import com.medellinwong.RPG.Events.ActionResolvedEvent;
import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Effects.Effect;
import com.medellinwong.RPG.Player.Character;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CombatSystem {

    private final EventBus eventBus;
    private final BattleState battleState;

    public CombatSystem(EventBus eventBus, BattleState battleState) {

        this.eventBus = eventBus;
        this.battleState = battleState;

        eventBus.subscribe(
            ActionResolvedEvent.class,
            this::handleAction
        );
    }

    private void handleAction(ActionResolvedEvent event) {
        Character actor = event.actor();
        Action action = event.action();
        float power = event.power();

        List<Character> targets;

        if (!event.targets().isEmpty()) {
            targets = event.targets();
        } else {
            targets = getTargets(actor, action);
        }

        if (!actor.canUseAction(action)) {
            eventBus.publish(new ActionCompletedEvent(actor, Actions.get("NOTHING"),
                action.getName() + " uses " + action.getManaCost() + " MP")
            );
            return;
        } else if (targets.size() == 1 && !targets.getFirst().isAlive()) {
            eventBus.publish(new ActionCompletedEvent(actor, Actions.get("NOTHING"),
                "Enemy was already defeated")
            );
            return;
        }

        if (!actor.canUseAction(action)) {
            return;
        }

        if (targets.isEmpty()) {
            eventBus.publish(new ActionCompletedEvent(actor, action, event.summary()));
            return;
        }

        actor.spendMana(action.getManaCost());

        for (Character target : targets) {
            for (Effect effect : action.getEffects()) {
                effect.apply(target, power);
            }
        }

        eventBus.publish(new ActionCompletedEvent(actor, action, event.summary()));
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

    private List<Character> getLivingCharacters(List<Character> characters) {
        List<Character> living = new ArrayList<>();

        for (Character character : characters) {
            if (character.isAlive()) {
                living.add(character);
            }
        }

        return living;
    }
}
