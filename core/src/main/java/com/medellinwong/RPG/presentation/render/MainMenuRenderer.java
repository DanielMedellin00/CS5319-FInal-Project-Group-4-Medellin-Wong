package com.medellinwong.RPG.presentation.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.viewport.FitViewport;

public class MainMenuRenderer {
    private final SpriteBatch batch;
    private final FitViewport viewport;
    private final OrthographicCamera camera;

    private final BitmapFont font;

    public MainMenuRenderer() {
        batch = new SpriteBatch();

        camera = new OrthographicCamera();
        camera.setToOrtho(false, 16, 9);
        camera.position.set(400f/2f, 225f/2f, 0);

        viewport = new FitViewport(400, 225, camera);

        FreeTypeFontGenerator generator =
            new FreeTypeFontGenerator(
                Gdx.files.internal("PixelOperator8.ttf")
            );

        FreeTypeFontGenerator.FreeTypeFontParameter parameter =
            new FreeTypeFontGenerator.FreeTypeFontParameter();

        parameter.size = 16;
        parameter.color = Color.WHITE;

        font = generator.generateFont(parameter);

        generator.dispose();

        font.getData().setScale(0.5f);
    }

    public void render(int selectedOption, String[] options) {

        viewport.apply();
        camera.update();

        batch.setProjectionMatrix(camera.combined);

        batch.begin();

        font.setColor(Color.WHITE);
        font.getData().setScale(1f);

        font.draw(
            batch,
            "Group 4's Turn-based RPG",
            45f,
            165
        );

        font.getData().setScale(0.5f);

        float startY = 115;
        float spacing = 15;

        for (int i = 0; i < options.length; i++) {

            if (i == selectedOption) {
                font.setColor(Color.YELLOW);

                font.draw(
                    batch,
                    "> " + options[i],
                    55,
                    startY - (i * spacing)
                );
            }
            else {
                font.setColor(Color.WHITE);

                font.draw(
                    batch,
                    options[i],
                    55,
                    startY - (i * spacing)
                );
            }
        }

        batch.end();
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    public void dispose() {
        batch.dispose();
        font.dispose();
    }
}
