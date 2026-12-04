package com.medellinwong.RPG.Render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.medellinwong.RPG.EventBus;
import com.medellinwong.RPG.Events.NotificationSeenEvent;
import com.medellinwong.RPG.Events.NotificationSendEvent;

public class NotificationUI {
    private final EventBus eventBus;
    private final SpriteBatch batch;
    private final Texture textBox;

    private final FitViewport viewport;
    private final OrthographicCamera camera;

    private String message;

    private final BitmapFont font;

    public NotificationUI(EventBus eventBus) {
        batch = new SpriteBatch();
        this.eventBus = eventBus;

        textBox = new Texture("uioverlay/text_box.png");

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

        camera = new OrthographicCamera();
        camera.setToOrtho(false, 16, 9);
        camera.position.set(400f/2f, 225f/2f, 0);

        viewport = new FitViewport(400, 225, camera);
        font.getData().setScale(0.5f);



        eventBus.subscribe(
            NotificationSendEvent.class,
            event -> message = event.getMessage()
        );

        eventBus.subscribe(
            NotificationSeenEvent.class,
            event -> message = null
        );
    }

    public void render(){
        if (message == null) {
            return;
        }

        float sizeX = textBox.getWidth() * 5;
        float sizeY = textBox.getHeight() * 4;

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        batch.draw(
            textBox,
            (400 - sizeX) / 2f,
            (320) / 2f,
            sizeX,
            sizeY
        );

        font.setColor(Color.WHITE);
        font.draw(batch, message, 50f, 210f, 300f, Align.left, true);



        font.setColor(Color.LIGHT_GRAY);
        font.draw(batch, "Press E to continue", 225f, 177f);

        font.setColor(Color.WHITE);

        batch.end();
    }

    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    public void dispose() {
        textBox.dispose();
        batch.dispose();
        font.dispose();
    }
}
