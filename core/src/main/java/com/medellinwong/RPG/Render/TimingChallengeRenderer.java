package com.medellinwong.RPG.Render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.medellinwong.RPG.Enums.TimingInput;
import com.medellinwong.RPG.Systems.TimingChallengeSystem;
import com.medellinwong.RPG.Systems.TimingChallengeSystem.Mark;
import com.medellinwong.RPG.Systems.TimingChallengeSystem.Mode;

public class TimingChallengeRenderer {

    private static final float W = 320f;
    private static final float H = 180f;

    private static final Color PANEL = new Color(0.05f, 0.04f, 0.12f, 0.85f);
    private static final Color PENDING = new Color(0.85f, 0.85f, 0.9f, 1f);
    private static final Color CURRENT = new Color(1f, 0.85f, 0.2f, 1f);
    private static final Color HIT = new Color(0.35f, 0.95f, 0.45f, 1f);
    private static final Color MISSED = new Color(0.95f, 0.3f, 0.3f, 1f);

    private final TimingChallengeSystem system;

    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(W, H, camera);
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final SpriteBatch batch = new SpriteBatch();
    private final BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();

    public TimingChallengeRenderer(TimingChallengeSystem system) {
        this.system = system;

        FreeTypeFontGenerator generator =
            new FreeTypeFontGenerator(Gdx.files.internal("PixelOperator8.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter =
            new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = 8;
        parameter.color = Color.WHITE;
        font = generator.generateFont(parameter);
        generator.dispose();
    }

    public void render() {
        if (system.getMode() == Mode.NONE) {
            return;
        }

        viewport.apply();
        camera.position.set(W / 2f, H / 2f, 0);
        camera.update();
        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        if (system.getMode() == Mode.COMBO) {
            renderCombo();
        } else {
            renderParry();
        }
    }

    private void renderCombo() {
        TimingInput[] sequence = system.getSequence();
        Mark[] marks = system.getMarks();

        float boxSize = 24f;
        float gap = 8f;
        float rowWidth = sequence.length * boxSize + (sequence.length - 1) * gap;
        float startX = (W - rowWidth) / 2f;
        float boxY = 118f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);

        shapes.setColor(PANEL);
        shapes.rect(startX - 16, 96, rowWidth + 32, 68);

        for (int i = 0; i < sequence.length; i++) {
            float x = startX + i * (boxSize + gap);
            Color color = colorFor(marks[i], i == system.getIndex() && !system.isFinished());

            shapes.setColor(color);
            shapes.rect(x, boxY, boxSize, boxSize);
            shapes.setColor(PANEL);
            shapes.rect(x + 2, boxY + 2, boxSize - 4, boxSize - 4);

            shapes.setColor(color);
            drawArrow(x + boxSize / 2f, boxY + boxSize / 2f, 8f, sequence[i]);
        }

        float barWidth = rowWidth;
        float fraction = system.getComboTimeLeft() / TimingChallengeSystem.COMBO_TIME_LIMIT;
        shapes.setColor(0.25f, 0.25f, 0.3f, 1f);
        shapes.rect(startX, 104, barWidth, 5);
        shapes.setColor(fraction > 0.3f ? HIT : MISSED);
        shapes.rect(startX, 104, barWidth * fraction, 5);

        shapes.end();

        batch.begin();
        if (system.isFinished()) {
            int hit = system.getSuccesses();
            String result = hit == sequence.length ? "PERFECT!" : hit + "/" + sequence.length;
            drawCentered(result + String.format("  x%.2f", system.getPower()), 156, hit > 0 ? HIT : MISSED);
        } else {
            drawCentered("COMBO!  Type the arrows (W A S D)", 156, Color.WHITE);
        }
        batch.end();
    }

    private void renderParry() {
        float[] hitTimes = system.getHitTimes();
        Mark[] marks = system.getMarks();
        int next = system.getIndex();
        float time = system.getTime();

        float cx = W / 2f;
        float cy = 118f;
        float targetRadius = 10f;

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(PANEL);
        shapes.rect(cx - 90, 70, 180, 108);

        float pipStart = cx - (hitTimes.length - 1) * 7f;
        for (int i = 0; i < hitTimes.length; i++) {
            shapes.setColor(colorFor(marks[i], i == next && !system.isFinished()));
            shapes.circle(pipStart + i * 14f, 78, 3f, 12);
        }
        shapes.end();

        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(Color.WHITE);
        shapes.circle(cx, cy, targetRadius, 32);

        if (!system.isFinished() && next < hitTimes.length) {
            float timeUntilImpact = hitTimes[next] - time;
            if (timeUntilImpact <= TimingChallengeSystem.RING_LEAD_TIME) {
                float t = Math.max(0f, timeUntilImpact / TimingChallengeSystem.RING_LEAD_TIME);
                float radius = targetRadius + 40f * t;
                boolean inWindow = Math.abs(timeUntilImpact) <= TimingChallengeSystem.PARRY_WINDOW;
                shapes.setColor(inWindow ? HIT : CURRENT);
                shapes.circle(cx, cy, radius, 40);
                shapes.circle(cx, cy, radius + 1, 40);
            }
        }
        shapes.end();

        batch.begin();
        String headline = "PARRY!  Press SPACE when the ring lands";
        Color headlineColor = Color.WHITE;
        if (next > 0 && next <= marks.length && time - hitTimes[next - 1] < 0.4f) {
            boolean parried = marks[next - 1] == Mark.HIT;
            headline = parried ? "PARRIED!" : "OUCH!";
            headlineColor = parried ? HIT : MISSED;
        }
        if (system.isFinished()) {
            headline = "Parried " + system.getSuccesses() + "/" + marks.length;
            headlineColor = system.getSuccesses() == marks.length ? HIT : CURRENT;
        }
        drawCentered(headline, 176, headlineColor);
        batch.end();
    }

    private static Color colorFor(Mark mark, boolean isCurrent) {
        if (mark == Mark.HIT) return HIT;
        if (mark == Mark.MISSED) return MISSED;
        return isCurrent ? CURRENT : PENDING;
    }

    private void drawArrow(float cx, float cy, float s, TimingInput dir) {
        double angle;
        switch (dir) {
            case RIGHT:
                angle = -Math.PI / 2;
                break;
            case DOWN:
                angle = Math.PI;
                break;
            case LEFT:
                angle = Math.PI / 2;
                break;
            default:
                angle = 0;
                break;
        }
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);

        float[][] head = {{0, s}, {-s * 0.8f, 0}, {s * 0.8f, 0}};
        float[][] shaftA = {{-s * 0.3f, 0}, {s * 0.3f, 0}, {s * 0.3f, -s}};
        float[][] shaftB = {{-s * 0.3f, 0}, {s * 0.3f, -s}, {-s * 0.3f, -s}};

        for (float[][] tri : new float[][][]{head, shaftA, shaftB}) {
            float[] p = new float[6];
            for (int i = 0; i < 3; i++) {
                p[i * 2] = cx + tri[i][0] * cos - tri[i][1] * sin;
                p[i * 2 + 1] = cy + tri[i][0] * sin + tri[i][1] * cos;
            }
            shapes.triangle(p[0], p[1], p[2], p[3], p[4], p[5]);
        }
    }

    private void drawCentered(String text, float y, Color color) {
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, text, (W - layout.width) / 2f, y);
        font.setColor(Color.WHITE);
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    public void dispose() {
        shapes.dispose();
        batch.dispose();
        font.dispose();
    }
}
