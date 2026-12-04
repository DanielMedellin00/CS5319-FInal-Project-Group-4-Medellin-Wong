package com.medellinwong.RPG.logic.results;

import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.model.Character;

import java.util.List;

public record ActionResult(
    Character actor,
    Action action,
    List<Character> targets,
    float power,
    String summary
) {
    public ActionResult {
        targets = List.copyOf(targets);
    }
}
