package com.medellinwong.RPG.domain.world;

public class CollisionMap {

    public static final int TILE = 16;

    public static final int WALK = 0;
    public static final int BLOCKED = 1;
    public static final int DOOR = 2;
    public static final int WARP = 3;

    public static final float FEET_W = 10f;
    public static final float FEET_H = 4f;

    private final int[][] tiles;
    private final int cols;
    private final int rows;

    public CollisionMap(int[][] tiles) {
        this.tiles = tiles;
        this.rows = tiles.length;
        this.cols = rows == 0 ? 0 : tiles[0].length;
    }

    public static CollisionMap parseCsv(String csv) {
        java.util.List<int[]> rowList = new java.util.ArrayList<>();
        for (String line : csv.split("\\R")) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] parts = line.split(",");
            int[] row = new int[parts.length];
            for (int i = 0; i < parts.length; i++) {
                row[i] = Integer.parseInt(parts[i].trim());
            }
            rowList.add(row);
        }
        return new CollisionMap(rowList.toArray(new int[0][]));
    }

    public int getCols() { return cols; }
    public int getRows() { return rows; }
    public float getWidthPixels() { return cols * TILE; }
    public float getHeightPixels() { return rows * TILE; }

    public int tileCol(float worldX) {
        return (int) Math.floor(worldX / TILE);
    }


    public int tileRow(float worldY) {
        return (rows - 1) - (int) Math.floor(worldY / TILE);
    }

    public int tileAt(int col, int row) {
        if (col < 0 || row < 0 || col >= cols || row >= rows) {
            return BLOCKED;
        }
        return tiles[row][col];
    }

    public int tileAtWorld(float worldX, float worldY) {
        return tileAt(tileCol(worldX), tileRow(worldY));
    }

    public boolean isWalkable(float worldX, float worldY) {
        return tileAtWorld(worldX, worldY) != BLOCKED;
    }

    public boolean feetFit(float feetX, float feetY) {
        float left = feetX - FEET_W / 2f;
        float right = feetX + FEET_W / 2f - 0.01f;
        float bottom = feetY;
        float top = feetY + FEET_H - 0.01f;

        return isWalkable(left, bottom) && isWalkable(right, bottom)
            && isWalkable(left, top) && isWalkable(right, top);
    }

    public float tileCenterX(int col) { return col * TILE + TILE / 2f; }
    public float tileBottomY(int row) { return (rows - 1 - row) * TILE + 2f; }
}
