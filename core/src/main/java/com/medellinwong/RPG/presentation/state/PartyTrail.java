package com.medellinwong.RPG.presentation.state;

import com.medellinwong.RPG.domain.enums.Direction;

import java.util.ArrayList;
import java.util.List;

public class PartyTrail {

    public static final int SPACING = 14;
    public static final int FOLLOWERS = 3;

    public record Crumb(float x, float y, Direction facing) { }

    private final List<Crumb> crumbs = new ArrayList<>();
    private boolean moving = false;

    public PartyTrail() {

    }

    public void onPlayerMoved(
        float x,
        float y,
        Direction facing,
        boolean isMoving
    ) {
        moving = isMoving;

        if (crumbs.isEmpty()) {
            for (int i = 0; i <= SPACING * FOLLOWERS; i++) {
                crumbs.add(new Crumb(x, y, facing));
            }
            return;
        }

        Crumb last = crumbs.get(0);
        float dist = (float) Math.hypot(x - last.x(), y - last.y());

        if (dist > 40f) {
            crumbs.clear();
            onPlayerMoved(x, y, facing, isMoving);
            return;
        }

        if (dist >= 1f) {
            crumbs.add(0, new Crumb(x, y, facing));

            while (crumbs.size() > SPACING * FOLLOWERS + 1) {
                crumbs.remove(crumbs.size() - 1);
            }
        } else {
            crumbs.set(0, new Crumb(last.x(), last.y(), facing));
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
