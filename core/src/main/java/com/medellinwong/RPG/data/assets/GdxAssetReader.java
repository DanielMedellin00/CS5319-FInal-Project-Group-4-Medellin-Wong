package com.medellinwong.RPG.data.assets;

import com.badlogic.gdx.Gdx;

public class GdxAssetReader implements AssetReader {
    @Override
    public String readText(String path) {
        return Gdx.files.internal(path).readString();
    }
}
