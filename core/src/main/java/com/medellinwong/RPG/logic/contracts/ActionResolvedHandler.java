package com.medellinwong.RPG.logic.contracts;

import com.medellinwong.RPG.logic.results.ActionResult;

public interface ActionResolvedHandler {
    void onActionResolved(ActionResult result);
}
