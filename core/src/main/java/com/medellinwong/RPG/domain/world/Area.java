package com.medellinwong.RPG.domain.world;

import com.medellinwong.RPG.domain.enums.Direction;

import java.util.List;

public record Area(String id, String groundPath, String abovePath, CollisionMap collision,
                   Spot start, String enterMessage, List<EnemySpawn> enemies, List<Warp> warps) {

    public record Spot(int col, int row, Direction facing) { }

    public record EnemySpawn(String type, int col, int row, boolean stationary) { }

    public record Warp(int col, int row, int width, int height, String toArea, Spot destination) {
        public boolean contains(int tileCol, int tileRow) {
            return tileCol >= col && tileCol < col + width && tileRow >= row && tileRow < row + height;
        }
    }

    public Warp warpAt(int tileCol, int tileRow) {
        for (Warp w : warps) {
            if (w.contains(tileCol, tileRow)) return w;
        }
        return null;
    }
}
