package com.medellinwong.RPG.Events;

import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.Character;

public class ActionCompletedEvent {

    private final Character actor;
    private final Action action;
    private final String summary;

    public ActionCompletedEvent(Character actor, Action action) {
        this(actor, action, "");
    }

    public ActionCompletedEvent(Character actor, Action action, String summary) {
        this.actor = actor;
        this.action = action;
        this.summary = summary == null ? "" : summary;
    }

    public Character getActor() {
        return actor;
    }

    public Action getAction() {
        return action;
    }

    public String getSummary() {
        return summary;
    }
}
