package com.medellinwong.RPG.presentation.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.medellinwong.RPG.domain.enums.Direction;
import com.medellinwong.RPG.domain.model.Character;
import com.medellinwong.RPG.presentation.state.CharacterVisuals;
import com.medellinwong.RPG.presentation.state.PartyTrail;
import com.medellinwong.RPG.logic.state.PlayerState;
import com.medellinwong.RPG.logic.services.AreaService;
import com.medellinwong.RPG.logic.services.EnemyService;
import com.medellinwong.RPG.domain.world.Area;
import com.medellinwong.RPG.domain.world.CollisionMap;
import com.medellinwong.RPG.domain.world.RoamingEnemy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorldRenderer {

    public static final int VIEW_W = 320;
    public static final int VIEW_H = 180;

    private static final int FRAME_W = 24;
    private static final int FRAME_H = 32;
    private static final float WALK_FRAME_TIME = 0.16f;

    private static final Map<Direction, int[]> PARTY_FRAMES = new EnumMap<>(Direction.class);
    static {
        PARTY_FRAMES.put(Direction.DOWN, new int[]{0, 0});
        PARTY_FRAMES.put(Direction.LEFT, new int[]{0, 2});
        PARTY_FRAMES.put(Direction.RIGHT, new int[]{1, 0});
        PARTY_FRAMES.put(Direction.UP, new int[]{1, 2});
        PARTY_FRAMES.put(Direction.DOWN_RIGHT, new int[]{2, 0});
        PARTY_FRAMES.put(Direction.DOWN_LEFT, new int[]{2, 2});
        PARTY_FRAMES.put(Direction.UP_RIGHT, new int[]{3, 0});
        PARTY_FRAMES.put(Direction.UP_LEFT, new int[]{3, 2});
    }

    private static final Map<Direction, int[]> ENEMY_FRAMES = new EnumMap<>(Direction.class);
    static {
        ENEMY_FRAMES.put(Direction.DOWN, new int[]{0, 0});
        ENEMY_FRAMES.put(Direction.RIGHT, new int[]{0, 2});
        ENEMY_FRAMES.put(Direction.LEFT, new int[]{1, 0});
        ENEMY_FRAMES.put(Direction.UP, new int[]{1, 2});
    }

    public record MapSprite(String sheet, int frameWidth, int frameHeight, boolean directional) { }

    private static final float FADE_TIME = 0.6f;

    private record Drawable(float feetX, float feetY, TextureRegion frame, Color fallbackColor, float bob) { }

    private final SpriteBatch batch;
    private final OrthographicCamera camera;
    private final FitViewport viewport;

    private final PlayerState player;
    private final PartyTrail trail;
    private final List<Character> party;
    private final EnemyService enemyService;
    private final AreaService areaService;
    private final Map<String, MapSprite> enemySprites;

    private final Texture pixel;
    private final Map<Character, CharacterVisuals> partyVisuals;

    private final Map<String, Texture> images = new HashMap<>();
    private final Map<String, TextureRegion[][]> sheets = new HashMap<>();
    private final List<Texture> ownedTextures = new ArrayList<>();

    private float animTime = 0f;
    private float fade = 0f;

    public WorldRenderer(PlayerState player, PartyTrail trail, List<Character> party,
                         EnemyService enemyService, AreaService areaService,
                         Map<String, MapSprite> enemySprites, Map<Character, CharacterVisuals> partyVisuals) {
        this.player = player;
        this.trail = trail;
        this.party = party;
        this.enemyService = enemyService;
        this.areaService = areaService;
        this.enemySprites = enemySprites;
        this.partyVisuals = partyVisuals;

        batch = new SpriteBatch();
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_W, VIEW_H, camera);


        Pixmap white = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        white.setColor(Color.WHITE);
        white.fill();
        pixel = new Texture(white);
        white.dispose();
        ownedTextures.add(pixel);
    }

    public void onAreaChanged() {
        fade = FADE_TIME;
    }

    public void render(float deltaSeconds) {
        animTime += deltaSeconds;

        Area area = areaService.getCurrentArea();
        if (area == null) {
            return;
        }
        CollisionMap map = area.collision();
        Texture ground = image(area.groundPath());
        Texture above = image(area.abovePath());

        viewport.apply();
        updateCamera(map);
        batch.setProjectionMatrix(camera.combined);

        batch.begin();

        if (ground != null) {
            batch.draw(ground, 0, 0);
        } else {
            batch.setColor(0.15f, 0.35f, 0.2f, 1f);
            batch.draw(pixel, 0, 0, map.getWidthPixels(), map.getHeightPixels());
            batch.setColor(Color.WHITE);
        }

        List<Drawable> drawables = new ArrayList<>();
        addParty(drawables);
        addEnemies(drawables);
        drawables.sort((a, b) -> Float.compare(b.feetY(), a.feetY()));
        for (Drawable d : drawables) {
            draw(d);
        }

        if (above != null) {
            batch.draw(above, 0, 0);
        }

        if (fade > 0f) {
            batch.setColor(0f, 0f, 0f, fade / FADE_TIME);
            batch.draw(pixel, camera.position.x - VIEW_W / 2f, camera.position.y - VIEW_H / 2f, VIEW_W, VIEW_H);
            batch.setColor(Color.WHITE);
            fade = Math.max(0f, fade - deltaSeconds);
        }

        batch.end();
    }

    private void updateCamera(CollisionMap map) {
        float halfW = VIEW_W / 2f;
        float halfH = VIEW_H / 2f;
        float camX = clamp(player.getX(), halfW, map.getWidthPixels() - halfW);
        float camY = clamp(player.getY() + 16f, halfH, map.getHeightPixels() - halfH);

        camera.position.set(Math.round(camX), Math.round(camY), 0);
        camera.update();
    }

    private void addParty(List<Drawable> out) {
        boolean walking = player.isMoving();
        int walkFrame = walking ? (int) (animTime / WALK_FRAME_TIME) % 2 : 0;

        for (int n = 1; n < party.size() && n <= PartyTrail.FOLLOWERS; n++) {
            PartyTrail.Crumb spot = trail.follower(n);
            if (spot == null) continue;
            TextureRegion frame = partyFrame(party.get(n), spot.facing(), walkFrame);
            out.add(new Drawable(spot.x(), spot.y(), frame, Color.SKY, 0f));
        }

        Character leader = party.isEmpty() ? null : party.get(0);
        TextureRegion frame = leader == null ? null : partyFrame(leader, player.getFacing(), walkFrame);
        out.add(new Drawable(player.getX(), player.getY(), frame, Color.YELLOW, 0f));
    }

    private TextureRegion partyFrame(Character member, Direction facing, int walkFrame) {
        CharacterVisuals visuals = partyVisuals.get(member);

        if (visuals == null) return null;

        TextureRegion[][] frames = sheet(
            visuals.spritePath(),
            FRAME_W,
            FRAME_H
        );

        if (frames == null) return null;

        int[] rc = PARTY_FRAMES.get(facing);
        return frames[rc[0]][rc[1] + walkFrame];
    }

    private void addEnemies(List<Drawable> out) {
        for (RoamingEnemy e : enemyService.getEnemies()) {
            if (e.isStunned() && ((int) (animTime * 10)) % 2 == 0) {
                continue;
            }
            MapSprite sprite = enemySprites.get(e.getType());
            TextureRegion frame = null;
            float bob = 0f;
            if (sprite != null) {
                TextureRegion[][] frames = sheet(sprite.sheet(), sprite.frameWidth(), sprite.frameHeight());
                if (frames != null) {
                    if (sprite.directional()) {
                        int walkFrame = e.isMoving() ? (int) (e.getAnimTime() / WALK_FRAME_TIME) % 2 : 0;
                        int[] rc = ENEMY_FRAMES.get(e.getFacing().toFourWay());
                        frame = frames[rc[0]][rc[1] + walkFrame];
                    } else {
                        frame = frames[0][(int) (e.getAnimTime() / 0.4f) % 2];
                        bob = (float) Math.sin(e.getAnimTime() * 2.5f) * 2f;
                    }
                }
            }
            out.add(new Drawable(e.getX(), e.getY(), frame, Color.RED, bob));
        }
    }

    private void draw(Drawable d) {
        if (d.frame() != null) {
            float w = d.frame().getRegionWidth();
            batch.draw(d.frame(), Math.round(d.feetX() - w / 2f), Math.round(d.feetY() - 1 + d.bob()));
        } else {
            batch.setColor(d.fallbackColor());
            batch.draw(pixel, d.feetX() - 6, d.feetY(), 12, 20);
            batch.setColor(Color.WHITE);
        }
    }

    private TextureRegion[][] sheet(String path, int frameW, int frameH) {
        if (path == null || path.isEmpty()) return null;
        String key = path + "@" + frameW + "x" + frameH;
        if (sheets.containsKey(key)) return sheets.get(key);

        Texture texture = image(path);
        TextureRegion[][] frames = texture == null ? null : TextureRegion.split(texture, frameW, frameH);
        sheets.put(key, frames);
        return frames;
    }

    private Texture image(String path) {
        if (path == null || path.isEmpty()) return null;
        if (images.containsKey(path)) return images.get(path);

        Texture texture = null;
        if (Gdx.files.internal(path).exists()) {
            texture = new Texture(Gdx.files.internal(path));
            ownedTextures.add(texture);
        } else {
            Gdx.app.log("WorldRenderer", "Missing image (using a placeholder): " + path);
        }
        images.put(path, texture);
        return texture;
    }

    private static float clamp(float value, float min, float max) {
        if (max < min) return (min + max) / 2f;
        return Math.max(min, Math.min(max, value));
    }

    public void resize(int width, int height) {
        viewport.update(width, height, false);
    }

    public void dispose() {
        batch.dispose();
        for (Texture t : ownedTextures) {
            t.dispose();
        }
    }
}
