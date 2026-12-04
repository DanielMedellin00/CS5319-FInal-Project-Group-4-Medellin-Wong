package com.medellinwong.RPG.Player;

import com.medellinwong.RPG.Enums.Direction;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.PlayerMovedEvent;

import java.util.ArrayList;
import java.util.List;

public class PartyTrail {

    public static final int SPACING = 14;
    public static final int FOLLOWERS = 3;

    public record Crumb(float x, float y, Direction facing) { }

    private final List<Crumb> crumbs = new ArrayList<>();
    private boolean moving = false;

    public PartyTrail(EventBus eventBus) {
        eventBus.subscribe(PlayerMovedEvent.class, this::onPlayerMoved);
    }

    void onPlayerMoved(PlayerMovedEvent e) {
        moving = e.isMoving();

        if (crumbs.isEmpty()) {
            for (int i = 0; i <= SPACING * FOLLOWERS; i++) {
                crumbs.add(new Crumb(e.getX(), e.getY(), e.getFacing()));
            }
            return;
        }

        Crumb last = crumbs.get(0);
        float dist = (float) Math.hypot(e.getX() - last.x(), e.getY() - last.y());

        if (dist > 40f) {
            crumbs.clear();
            onPlayerMoved(e);
            return;
        }

        if (dist >= 1f) {
            crumbs.add(0, new Crumb(e.getX(), e.getY(), e.getFacing()));
            while (crumbs.size() > SPACING * FOLLOWERS + 1) {
                crumbs.remove(crumbs.size() - 1);
            }
        } else {
            crumbs.set(0, new Crumb(last.x(), last.y(), e.getFacing()));
        }
    }

    public Crumb follower(int n) {
        int index = Math.min(n * SPACING, crumbs.size() - 1);
        return index < 0 ? null : crumbs.get(index);
    }

    public boolean isMoving() {
        return moving;
    }
}
