package com.medellinwong.RPG.presentation.state;

public record CharacterVisuals(String spritePath) {
    public CharacterVisuals {
        spritePath = spritePath == null ? "" : spritePath;
    }
}
