package com.medellinwong.RPG.domain.enums;

public enum Direction {
    DOWN(0, -1),
    UP(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0),
    DOWN_LEFT(-1, -1),
    DOWN_RIGHT(1, -1),
    UP_LEFT(-1, 1),
    UP_RIGHT(1, 1);

    public final int dx;
    public final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public static Direction fromVector(int dx, int dy) {
        for (Direction d : values()) {
            if (d.dx == Integer.signum(dx) && d.dy == Integer.signum(dy)) {
                return d;
            }
        }
        return null;
    }

    public Direction toFourWay() {
        if (dx < 0) return LEFT;
        if (dx > 0) return RIGHT;
        return this; // already UP or DOWN
    }
}
