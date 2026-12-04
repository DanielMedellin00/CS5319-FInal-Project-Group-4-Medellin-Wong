package com.medellinwong.RPG.logic.contracts;

import com.medellinwong.RPG.logic.results.ActionResult;

public interface ActionCompletionHandler {
    void onActionCompleted(ActionResult result);
}
