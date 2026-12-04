package com.medellinwong.RPG.data.json;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.medellinwong.RPG.domain.actions.ActionCatalog;
import com.medellinwong.RPG.domain.enums.Direction;
import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.model.Character;
import com.medellinwong.RPG.domain.world.Area;
import com.medellinwong.RPG.domain.world.CollisionMap;
import com.medellinwong.RPG.data.assets.AssetReader;
import com.medellinwong.RPG.data.assets.EnemyMapSpriteData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JsonGameDataLoader {

    private final AssetReader assets;

    public JsonGameDataLoader(AssetReader assets) {
        this.assets = assets;
    }

    public String readCharactersJson(String path) {
        return assets.readText(path);
    }

    public List<Character> loadParty(String charactersJson) {
        JsonValue root = new JsonReader().parse(charactersJson);
        List<Character> party = new ArrayList<>();

        for (JsonValue field : root.get("party")) {
            Character character = new Character(
                field.getString("name"),
                field.getFloat("hp"),
                field.getInt("mp"));
            addActions(character, field.get("actions"));
            party.add(character);
        }
        return party;
    }

    public List<String> loadPartySpritePaths(String charactersJson) {
        JsonValue root = new JsonReader().parse(charactersJson);
        List<String> spritePaths = new ArrayList<>();

        for (JsonValue field : root.get("party")) {
            spritePaths.add(field.getString("sprite", ""));
        }

        return spritePaths;
    }

    public List<Character> loadEnemyTemplates(String charactersJson) {
        JsonValue root = new JsonReader().parse(charactersJson);
        List<Character> templates = new ArrayList<>();
        JsonValue enemies = root.get("enemies");

        for (JsonValue field : enemies) {
            Character enemy = new Character(
                field.getString("name"),
                field.getInt("hp"),
                field.getInt("mp"));
            enemy.setBoss(field.getBoolean("boss", false));
            addActions(enemy, field.get("actions"));
            templates.add(enemy);
        }
        return templates;
    }

    public Map<String, Area> loadAreas(String... areaIds) {
        Map<String, Area> areas = new HashMap<>();
        for (String id : areaIds) {
            JsonValue json = new JsonReader().parse(assets.readText("world/" + id + ".json"));
            CollisionMap collision = CollisionMap.parseCsv(assets.readText(json.getString("collision")));

            List<Area.EnemySpawn> enemies = new ArrayList<>();
            for (JsonValue enemy : json.get("enemies")) {
                enemies.add(new Area.EnemySpawn(
                    enemy.getString("type"),
                    enemy.getInt("col"),
                    enemy.getInt("row"),
                    enemy.getBoolean("stationary", false)));
            }

            List<Area.Warp> warps = new ArrayList<>();
            for (JsonValue warp : json.get("warps")) {
                warps.add(new Area.Warp(
                    warp.getInt("col"),
                    warp.getInt("row"),
                    warp.getInt("width"),
                    warp.getInt("height"),
                    warp.getString("toArea"),
                    new Area.Spot(
                        warp.getInt("toCol"),
                        warp.getInt("toRow"),
                        Direction.valueOf(warp.getString("facing", "DOWN")))));
            }

            JsonValue start = json.get("playerStart");
            areas.put(id, new Area(
                id,
                json.getString("ground"),
                json.getString("above", ""),
                collision,
                new Area.Spot(
                    start.getInt("col"),
                    start.getInt("row"),
                    Direction.valueOf(start.getString("facing", "DOWN"))),
                json.getString("enterMessage", ""),
                enemies,
                warps));
        }
        return areas;
    }


    public Map<String, EnemyMapSpriteData> loadEnemyMapSprites(String charactersJson) {
        JsonValue root = new JsonReader().parse(charactersJson);
        Map<String, EnemyMapSpriteData> sprites = new HashMap<>();

        for (JsonValue enemy : root.get("enemies")) {
            JsonValue map = enemy.get("map");

            if (map == null) {
                continue;
            }

            sprites.put(
                enemy.getString("name"),
                new EnemyMapSpriteData(
                    map.getString("sheet"),
                    map.getInt("frameWidth"),
                    map.getInt("frameHeight"),
                    map.getBoolean("directional", true)
                )
            );
        }

        return sprites;
    }


    private void addActions(Character character, JsonValue actionIds) {
        for (JsonValue actionId : actionIds) {
            Action action = ActionCatalog.get(actionId.asString());
            character.addAction(action);
        }
    }
}
