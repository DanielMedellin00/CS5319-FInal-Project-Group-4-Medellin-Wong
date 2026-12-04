package com.medellinwong.RPG.data.assets;

public record EnemyMapSpriteData(
    String sheet,
    int frameWidth,
    int frameHeight,
    boolean directional
) {
}
