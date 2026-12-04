package com.medellinwong.RPG.presentation.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.medellinwong.RPG.presentation.enums.BattleMenuState;
import com.medellinwong.RPG.domain.enums.TurnStatus;
import com.medellinwong.RPG.domain.model.Action;
import com.medellinwong.RPG.domain.model.Character;
import com.medellinwong.RPG.presentation.render.EnemyPoseTracker.Pose;
import com.medellinwong.RPG.presentation.render.EnemyPoseTracker.PoseInfo;
import com.medellinwong.RPG.logic.state.BattleState;

import java.util.*;

public class BattleRenderer {

    private final SpriteBatch batch;

    private final FitViewport viewport;
    private final OrthographicCamera camera;

    private final BitmapFont font;

    private final Texture charBox;
    private final Texture textBox;

    private final ShapeRenderer shapeRenderer;

    private static final float SCENE_W = 320f;
    private static final float SCENE_H = 180f;
    private static final float ENEMY_SPACING = 84f;
    private static final float SMALL_ENEMY_BOTTOM = 62f;
    private static final float BIG_ENEMY_BOTTOM = 36f;
    private static final float FADE_TIME = 0.5f;

    private final EnemyPoseTracker poseTracker;
    private final OrthographicCamera sceneCamera = new OrthographicCamera();
    private final FitViewport sceneViewport = new FitViewport(SCENE_W, SCENE_H, sceneCamera);
    private final Map<String, Texture> loadedTextures = new HashMap<>();
    private final Map<String, EnemyAnimation> enemyAnimations = new HashMap<>();
    private Texture backgroundRegular;
    private Texture backgroundBoss;

    private static class EnemyAnimation {
        final Map<Pose, TextureRegion> frames = new EnumMap<>(Pose.class);
        boolean hasDefeatedFrame;
        float width;
        float height;
    }


    public BattleRenderer(EnemyPoseTracker poseTracker, String charactersJson) {
        this.poseTracker = poseTracker;

        batch = new SpriteBatch();

        FreeTypeFontGenerator generator =
            new FreeTypeFontGenerator(
                Gdx.files.internal("PixelOperator8.ttf")
            );

        FreeTypeFontGenerator.FreeTypeFontParameter parameter =
            new FreeTypeFontGenerator.FreeTypeFontParameter();

        parameter.size = 16;
        parameter.color = Color.WHITE;

        font = generator.generateFont(parameter);
        font.getData().setScale(0.5f);

        generator.dispose();

        viewport = new FitViewport(160, 90);

        charBox = new Texture("battle/character_info_box.png");
        textBox = new Texture("battle/text_box.png");

        camera = new OrthographicCamera();
        camera.setToOrtho(false, 400, 225);

        shapeRenderer = new ShapeRenderer();
        load(charactersJson);
        backgroundRegular = texture("battle/bg_regular.png");
        backgroundBoss = texture("battle/bg_boss.png");
    }

    public void load(String charactersJson) {
        JsonValue root = new JsonReader().parse(charactersJson);

        for (JsonValue field : root.get("enemies")) {
            String name = field.getString("name");
            EnemyAnimation anim = new EnemyAnimation();
            JsonValue battle = field.get("battle");

            if (battle != null) {
                Texture sheet = texture(battle.getString("sheet"));
                int x0 = battle.getInt("x");
                int y0 = battle.getInt("y");
                int fw = battle.getInt("frameWidth");
                int fh = battle.getInt("frameHeight");
                int columns = battle.getInt("columns");
                anim.width = fw;
                anim.height = fh;

                JsonValue frames = battle.get("frames");
                for (Pose pose : Pose.values()) {
                    if (sheet != null && frames.has(pose.name())) {
                        int n = frames.getInt(pose.name());
                        int fx = x0 + (n % columns) * fw;
                        int fy = y0 + (n / columns) * fh;
                        anim.frames.put(pose, new TextureRegion(sheet, fx, fy, fw, fh));
                    }
                }
                anim.hasDefeatedFrame = frames.has(Pose.DEFEATED.name());
            } else {
                String path = field.getString("image", "");
                Texture image = texture(path.isEmpty() ? "enemies/slime_texture.png" : path);
                if (image != null) {
                    anim.width = image.getWidth();
                    anim.height = image.getHeight();
                    for (Pose pose : Pose.values()) {
                        anim.frames.put(pose, new TextureRegion(image, 0, 0, image.getWidth(), image.getHeight()));
                    }
                }
            }

            fillMissingPoses(anim.frames);
            enemyAnimations.put(name, anim);
        }
    }

    private static void fillMissingPoses(Map<Pose, TextureRegion> f) {
        f.putIfAbsent(Pose.IDLE_B, f.get(Pose.IDLE_A));
        f.putIfAbsent(Pose.WINDUP, f.get(Pose.IDLE_B));
        f.putIfAbsent(Pose.ATTACK_1, f.get(Pose.IDLE_A));
        f.putIfAbsent(Pose.ATTACK_2, f.get(Pose.ATTACK_1));
        f.putIfAbsent(Pose.ATTACK_3, f.get(Pose.ATTACK_1));
        f.putIfAbsent(Pose.HURT, f.get(Pose.IDLE_A));
        f.putIfAbsent(Pose.DEFEATED, f.get(Pose.HURT));
    }

    private Texture texture(String path) {
        if (loadedTextures.containsKey(path)) return loadedTextures.get(path);
        Texture t = Gdx.files.internal(path).exists() ? new Texture(Gdx.files.internal(path)) : null;
        loadedTextures.put(path, t);
        return t;
    }

    public void drawCenteredText(SpriteBatch batch,
                                 BitmapFont font,
                                 String text,
                                 float x,
                                 float y){
        GlyphLayout layout = new GlyphLayout(font, text);
        layout.setText(font,
            text,
            Color.WHITE,
            250,
            Align.left,
            true);

        font.draw(
            batch,
            layout,
            x - layout.width / 2f,
            y + layout.height / 2f
        );
    }

    private void writePlayerInformation(Character character, float x, float y, float sizeX, float sizeY, TurnStatus status){
        Color textColor;

        switch (status) {
            case CURRENT:
                textColor = Color.WHITE;
                break;

            case ACTED:
                textColor = new Color(0.55f, 0.55f, 0.55f, 0.65f);
                break;

            default:
                textColor = Color.WHITE;
                break;
        }

        font.setColor(textColor);

        drawCenteredText(
            batch,
            font,
            character.getName(),
            x + sizeX * 0.5f,
            y + 50
        );

        drawCenteredText(
            batch,
            font,
            "Health: " + Math.round(character.getHealth()),
            x + sizeX * 0.5f,
            y + 35
        );

        drawCenteredText(
            batch,
            font,
            "Mana: " + character.getMana(),
            x + sizeX * 0.5f,
            y + 20
        );
    }


    private void renderParty(BattleState battleState) {

        List<Character> party = battleState.getParty();

        int count = party.size();

        if (count == 0) {
            return;
        }

        float sizeX = charBox.getWidth() * 4f;
        float sizeY = charBox.getHeight() * 4f;

        float xLevel = 80;
        float yLevel = -65;


        for (int i = 0; i < count; i++) {

            Character character = battleState.getParty().get(i);
            float x = xLevel + sizeX * (i-2) + (i-2);

            TurnStatus status =
                battleState.getTurnStatus(character);

            switch (status) {
                case DEAD:
                    batch.setColor(0.45f, 0, 0f, 0.45f);
                    break;

                case CURRENT:
                    batch.setColor(Color.GREEN);
                    break;

                case ACTED:
                    batch.setColor(0.45f, 0.45f, 0.45f, 0.45f);
                    break;

                case WAITING:
                    batch.setColor(Color.WHITE);
                    break;
            }

            batch.draw(
                charBox,
                x,
                yLevel,
                sizeX,
                sizeY
            );

            writePlayerInformation(
                character,
                x,
                yLevel,
                sizeX,
                sizeY,
                status
            );
        }

        batch.setColor(Color.WHITE);
    }

    private void renderMainMenu(int selectedOption) {

        String[] options = {
            "ACTION",
            "ITEM",
            "SWITCH",
            "RUN"
        };

        renderMenuOptions(options, selectedOption, false, null, Color.GREEN);
    }

    private void renderActionMenu(
        List<Action> actions,
        int selectedOption
    ) {

        String[] options = {
            "",
            "",
            "",
            ""
        };

        for (int i = 0; i < Math.min(actions.size(), 4); i++) {
            options[i] = actions.get(i).getName();
        }

        renderMenuOptions(options, selectedOption, true, null, Color.GREEN);
    }

    private void renderSwitchMenu(
        BattleState battleState,
        int selectedOption
    ) {

        List<Character> party = battleState.getParty();

        String[] options = {"", "", "", ""};
        boolean[] disabled = {false, false, false, false};

        for (int i = 0; i < Math.min(party.size(), 4); i++) {

            Character character = party.get(i);

            options[i] = character.getName();

            disabled[i] =
                battleState.getTurnStatus(character) == TurnStatus.ACTED
                    || battleState.getTurnStatus(character) == TurnStatus.DEAD
                    || character == battleState.getCurrentCharacter();
        }

        renderMenuOptions(
            options,
            selectedOption,
            true,
            disabled,
            Color.GREEN
        );
    }
    private void renderAllyTargetMenu(
        BattleState battleState,
        int selectedOption) {

        List<Character> party = battleState.getParty();

        String[] options = {"", "", "", ""};
        boolean[] disabled = {false, false, false, false};

        for (int i = 0; i < Math.min(party.size(), 4); i++) {
            Character character = party.get(i);

            options[i] = character.getName();
            disabled[i] = !character.isAlive();
        }

        renderMenuOptions(
            options,
            selectedOption,
            true,
            disabled,
            Color.BLUE
        );
    }



    private void renderMenuOptions(
        String[] options,
        int selectedOption,
        boolean zeroBased,
        boolean[] disabled,
        Color selectedColor
    ) {

        float boxWidth = textBox.getWidth() * 2f;
        float boxHeight = textBox.getHeight();

        float centerX = 160 / 2f;

        float leftX = centerX - boxWidth - 1f;
        float rightX = centerX;

        float topY = 160 - boxHeight - 5f;
        float bottomY = topY - boxHeight - 2f;

        float[] xPositions = {
            leftX, rightX, leftX, rightX
        };

        float[] yPositions = {
            topY, topY, bottomY, bottomY
        };

        for (int i = 0; i < 4; i++) {

            boolean selected = zeroBased
                ? selectedOption == i
                : selectedOption == i + 1;

            boolean unavailable = disabled != null && disabled[i];

            if (unavailable) {
                batch.setColor(0.45f, 0.45f, 0.45f, 0.45f);
            }
            else if (selected) {
                batch.setColor(selectedColor);
            }
            else {
                batch.setColor(Color.WHITE);
            }

            batch.draw(
                textBox,
                xPositions[i],
                yPositions[i],
                boxWidth,
                boxHeight
            );

            batch.setColor(Color.WHITE);

            if (options[i].isEmpty()) {
                continue;
            }

            float textX = xPositions[i] + boxWidth / 2f;
            float textY = yPositions[i] + boxHeight / 2f;

            font.setColor(
                unavailable
                    ? new Color(0.55f, 0.55f, 0.55f, 0.65f)
                    : Color.WHITE
            );

            drawCenteredText(batch,font,options[i], textX, textY);

            font.setColor(Color.WHITE);
        }

        batch.setColor(Color.WHITE);
    }

    private void renderScene(BattleState battleState, int selectedEnemyIndex) {
        List<Character> enemies = battleState.getEnemies();
        boolean bossFight = enemies.stream().anyMatch(Character::isBoss);

        sceneViewport.apply();
        sceneCamera.position.set(SCENE_W / 2f, SCENE_H / 2f, 0);
        sceneCamera.update();
        batch.setProjectionMatrix(sceneCamera.combined);
        shapeRenderer.setProjectionMatrix(sceneCamera.combined);

        batch.begin();
        Texture background = bossFight ? backgroundBoss : backgroundRegular;
        if (background != null) {
            batch.draw(background, 0, 0, SCENE_W, SCENE_H);
        }

        float firstX = SCENE_W / 2f - (enemies.size() - 1) * ENEMY_SPACING / 2f;

        for (int i = 0; i < enemies.size(); i++) {
            Character enemy = enemies.get(i);
            EnemyAnimation anim = enemyAnimations.get(enemy.getName());
            if (anim == null || anim.frames.get(Pose.IDLE_A) == null) continue;

            PoseInfo info = poseTracker.poseFor(enemy, i);

            float alpha = 1f;
            if (info.secondsDead() >= 0f && !anim.hasDefeatedFrame) {
                alpha = Math.max(0f, 1f - info.secondsDead() / FADE_TIME);
                if (alpha <= 0f) continue;
            }

            float x = firstX + i * ENEMY_SPACING - anim.width / 2f + info.offsetX();
            float y = bottomFor(anim) + info.offsetY();
            batch.setColor(1f, 1f, 1f, alpha);
            batch.draw(anim.frames.get(info.pose()), Math.round(x), Math.round(y));
        }
        batch.setColor(Color.WHITE);

        if (selectedEnemyIndex >= 0 && selectedEnemyIndex < enemies.size()) {
            Character target = enemies.get(selectedEnemyIndex);
            EnemyAnimation anim = enemyAnimations.get(target.getName());
            if (anim != null && target.isAlive()) {
                float nameY = Math.min(bottomFor(anim) + anim.height + 8f, 146f);
                drawCenteredText(batch, font, target.getName(), firstX + selectedEnemyIndex * ENEMY_SPACING, nameY);
            }
        }
        batch.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < enemies.size(); i++) {
            Character enemy = enemies.get(i);
            if (!enemy.isAlive()) continue;

            float centerX = firstX + i * ENEMY_SPACING;
            float barW = enemy.isBoss() ? 120f : 40f;
            float barY = enemy.isBoss() ? 146f : SMALL_ENEMY_BOTTOM - 5f;
            float fraction = enemy.getHealth() / enemy.getMaxHealth();

            shapeRenderer.setColor(Color.GRAY);
            shapeRenderer.rect(centerX - barW / 2f, barY, barW, 2f);
            shapeRenderer.setColor(Color.RED);
            shapeRenderer.rect(centerX - barW / 2f, barY, barW * fraction, 2f);
        }
        shapeRenderer.end();

        if (selectedEnemyIndex >= 0 && selectedEnemyIndex < enemies.size()
            && enemies.get(selectedEnemyIndex).isAlive()) {
            EnemyAnimation anim = enemyAnimations.get(enemies.get(selectedEnemyIndex).getName());
            if (anim != null) {
                float centerX = firstX + selectedEnemyIndex * ENEMY_SPACING;

                shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
                shapeRenderer.setColor(Color.RED);
                shapeRenderer.rect(centerX - anim.width / 2f - 2f, bottomFor(anim) - 2f, anim.width + 4f, anim.height + 4f);
                shapeRenderer.end();
            }
        }
    }

    private static float bottomFor(EnemyAnimation anim) {
        return anim.height >= 100f ? BIG_ENEMY_BOTTOM : SMALL_ENEMY_BOTTOM;
    }

    public void render(BattleState battleState, BattleMenuState menuState,
                       int selectedOption,
                       List<Action> availableActions,
                       int selectedEnemyIndex){
        renderScene(
            battleState,
            menuState == BattleMenuState.ENEMY_TARGET_SELECTION ? selectedEnemyIndex : -1
        );

        viewport.apply();

        camera.position.set(
            160 / 2f,
            90 / 2f,
            0
        );


        camera.update();

        batch.setProjectionMatrix(camera.combined);

        batch.begin();

        if (menuState == BattleMenuState.MAIN) {

            renderMainMenu(selectedOption);

        }
        else if (menuState == BattleMenuState.ACTION_SELECTION) {

            renderActionMenu(
                availableActions,
                selectedOption
            );
        }
        else if (menuState == BattleMenuState.SWITCH_SELECTION) {

            renderSwitchMenu(
                battleState,
                selectedOption
            );
        }
        else if (menuState == BattleMenuState.ALLY_TARGET_SELECTION) {
            renderAllyTargetMenu(battleState, selectedOption);
        }

        renderParty(battleState);

        batch.end();
    }

    public void dispose() {
        batch.dispose();
        shapeRenderer.dispose();
        font.dispose();
        textBox.dispose();
        charBox.dispose();
        for (Texture t : loadedTextures.values()) {
            if (t != null) t.dispose();
        }
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
        sceneViewport.update(width, height, true);
    }

}
