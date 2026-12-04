package com.medellinwong.RPG;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.ScreenUtils;
import com.medellinwong.RPG.Enums.BattleOutcome;
import com.medellinwong.RPG.Enums.Direction;
import com.medellinwong.RPG.Events.*;
import com.medellinwong.RPG.Input.*;
import com.medellinwong.RPG.Systems.*;
import com.medellinwong.RPG.Events.*;
import com.medellinwong.RPG.Input.*;
import com.medellinwong.RPG.Player.Action;
import com.medellinwong.RPG.Player.PartyTrail;
import com.medellinwong.RPG.Player.Player;
import com.medellinwong.RPG.Render.BattleRenderer;
import com.medellinwong.RPG.Render.EnemyPoseTracker;
import com.medellinwong.RPG.Render.MainMenuRenderer;
import com.medellinwong.RPG.Render.NotificationUI;
import com.medellinwong.RPG.Render.TimingChallengeRenderer;
import com.medellinwong.RPG.Render.WorldRenderer;
import com.medellinwong.RPG.Systems.*;
import com.medellinwong.RPG.Player.Character;
import com.medellinwong.RPG.World.Area;
import com.medellinwong.RPG.World.CollisionMap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Main extends ApplicationAdapter {

    private static final String CHARACTERS_JSON = "battle/characters.json";
    private static final String[] AREA_IDS = {"forest_village", "boss_cave"};

    private EventBus eventBus;
    private GameClock gameClock;

    private InputContextManager contextManager;
    private InputHandler inputHandler;

    private WorldMapContext worldMapContext;
    private BattleContext battleContext;
    private MainMenuContext mainMenuContext;
    private NotificationContext notificationContext;
    private TimingChallengeContext timingChallengeContext;

    private Player player;
    private PartyTrail partyTrail;
    private AreaSystem areaSystem;

    private MovementSystem movementSystem;
    private EnemySystem enemySystem;
    private EncounterSystem encounterSystem;
    private LevelingSystem levelingSystem;
    private CombatSystem combatSystem;
    private TurnSystem turnSystem;
    private TimingChallengeSystem timingChallengeSystem;

    private WorldRenderer worldRenderer;
    private BattleRenderer battleRenderer;
    private NotificationUI notificationUI;
    private MainMenuRenderer mainMenuRenderer;
    private TimingChallengeRenderer timingChallengeRenderer;
    private EnemyPoseTracker enemyPoseTracker;

    private BattleState battleState;
    private InputContext previousContext;

    private boolean battleFinished = false;
    private List<Character> party;

    @Override
    public void create() {
        party = new ArrayList<>();
        Random rng = new Random();

        eventBus = new EventBus();
        gameClock = new GameClock(eventBus);

        String charactersJson = Gdx.files.internal(CHARACTERS_JSON).readString();
        Map<String, Area> areas = loadAreas();

        battleState = new BattleState(eventBus);
        player = new Player(eventBus);
        partyTrail = new PartyTrail(eventBus);

        combatSystem = new CombatSystem(eventBus, battleState);
        levelingSystem = new LevelingSystem(eventBus, battleState);
        turnSystem = new TurnSystem(eventBus, battleState);
        timingChallengeSystem = new TimingChallengeSystem(eventBus, battleState, rng);

        movementSystem = new MovementSystem(eventBus, player, null);
        enemySystem = new EnemySystem(eventBus, null, player, rng);
        encounterSystem = new EncounterSystem(eventBus, charactersJson, rng);
        areaSystem = new AreaSystem(eventBus, areas);

        contextManager = new InputContextManager();
        worldMapContext = new WorldMapContext(eventBus);
        battleContext = new BattleContext(eventBus, battleState);
        notificationContext = new NotificationContext(eventBus);
        mainMenuContext = new MainMenuContext(eventBus);
        timingChallengeContext = new TimingChallengeContext(eventBus);

        inputHandler = new InputHandler(contextManager);
        Gdx.input.setInputProcessor(inputHandler);

        worldRenderer = new WorldRenderer(eventBus, player, partyTrail, party, enemySystem, areaSystem, readEnemyMapSprites(charactersJson));
        enemyPoseTracker = new EnemyPoseTracker(eventBus, battleState, timingChallengeSystem);
        battleRenderer = new BattleRenderer(enemyPoseTracker, charactersJson);
        notificationUI = new NotificationUI(eventBus);
        mainMenuRenderer = new MainMenuRenderer();
        timingChallengeRenderer = new TimingChallengeRenderer(timingChallengeSystem);

        subscribeScreenSwitching();

        loadParty(charactersJson);
        areaSystem.start(AREA_IDS[0]);

        contextManager.setContext(mainMenuContext);
    }

    private void subscribeScreenSwitching() {
        eventBus.subscribe(NotificationSendEvent.class, event -> {
            if (contextManager.getCurrentContext() != notificationContext) {
                previousContext = contextManager.getCurrentContext();
            }
            contextManager.setContext(notificationContext);
        });

        eventBus.subscribe(NotificationSeenEvent.class, event -> {
            if (battleFinished) {
                contextManager.setContext(worldMapContext);
                previousContext = null;
                battleFinished = false;
            } else if (previousContext != null) {
                contextManager.setContext(previousContext);
            }
            previousContext = null;
            eventBus.publish(new NotificationDismissEvent());
        });

        eventBus.subscribe(BattleEndedEvent.class, event -> {
            String message = "????";
            if (event.getOutcome() == BattleOutcome.VICTORY) {
                message = "Victory! You defeated all enemies!";
            } else if (event.getOutcome() == BattleOutcome.DEFEAT) {
                message = "Defeat! Your party has fallen!";
            } else if (event.getOutcome() == BattleOutcome.FLEE) {
                message = "Your party has fled!";
            }
            previousContext = battleContext;
            battleFinished = true;
            eventBus.publish(new NotificationSendEvent(message));
        });

        eventBus.subscribe(BattleTriggeredEvent.class, event -> enterBattle());

        eventBus.subscribe(TimingChallengeStartedEvent.class,
            event -> contextManager.setContext(timingChallengeContext));
        eventBus.subscribe(TimingChallengeFinishedEvent.class,
            event -> contextManager.setContext(battleContext));

        eventBus.subscribe(TileTriggerEvent.class, event -> {
            if (event.tileType() == CollisionMap.DOOR) {
                eventBus.publish(new NotificationSendEvent("The door is locked."));
            }
        });

        eventBus.subscribe(PartyCreatedEvent.class, event -> party.addAll(event.getParty()));
        eventBus.subscribe(NewGameRequestedEvent.class, event -> contextManager.setContext(worldMapContext));
        eventBus.subscribe(ResumeGameRequestedEvent.class, event -> resumeGame());
        eventBus.subscribe(QuitGameRequestedEvent.class, event -> Gdx.app.exit());
    }

    public void loadParty(String charactersJson) {
        List<Character> newParty = new ArrayList<>();
        JsonValue root = new JsonReader().parse(charactersJson);

        for (JsonValue field : root.get("party")) {
            String name = field.getString("name");
            float hp = field.getFloat("hp");
            int mp = field.getInt("mp");
            Character character = new Character(name, hp, mp);
            character.setSpritePath(field.getString("sprite", ""));

            for (JsonValue actionId : field.get("actions")) {
                Action action = Actions.get(actionId.asString());
                character.addAction(action);
            }
            newParty.add(character);
        }

        eventBus.publish(new PartyCreatedEvent(newParty));
    }

    private static Map<String, WorldRenderer.MapSprite> readEnemyMapSprites(String charactersJson) {
        Map<String, WorldRenderer.MapSprite> sprites = new HashMap<>();
        for (JsonValue enemy : new JsonReader().parse(charactersJson).get("enemies")) {
            JsonValue map = enemy.get("map");
            if (map == null) continue;
            sprites.put(enemy.getString("name"), new WorldRenderer.MapSprite(
                map.getString("sheet"),
                map.getInt("frameWidth"),
                map.getInt("frameHeight"),
                map.getBoolean("directional", true)));
        }
        return sprites;
    }

    private static Map<String, Area> loadAreas() {
        Map<String, Area> areas = new HashMap<>();
        for (String id : AREA_IDS) {
            JsonValue json = new JsonReader().parse(Gdx.files.internal("world/" + id + ".json").readString());
            CollisionMap collision = CollisionMap.parseCsv(
                Gdx.files.internal(json.getString("collision")).readString());

            List<Area.EnemySpawn> enemies = new ArrayList<>();
            for (JsonValue e : json.get("enemies")) {
                enemies.add(new Area.EnemySpawn(e.getString("type"), e.getInt("col"), e.getInt("row"),
                    e.getBoolean("stationary", false)));
            }

            List<Area.Warp> warps = new ArrayList<>();
            for (JsonValue w : json.get("warps")) {
                warps.add(new Area.Warp(w.getInt("col"), w.getInt("row"), w.getInt("width"), w.getInt("height"),
                    w.getString("toArea"),
                    new Area.Spot(w.getInt("toCol"), w.getInt("toRow"), Direction.valueOf(w.getString("facing", "DOWN")))));
            }

            JsonValue start = json.get("playerStart");
            areas.put(id, new Area(id,
                json.getString("ground"),
                json.getString("above", ""),
                collision,
                new Area.Spot(start.getInt("col"), start.getInt("row"), Direction.valueOf(start.getString("facing", "DOWN"))),
                json.getString("enterMessage", ""),
                enemies,
                warps));
        }
        return areas;
    }

    @Override
    public void render() {
        float delta = Gdx.graphics.getDeltaTime();
        gameClock.tick(delta);

        ScreenUtils.clear(0, 0, 0, 1);
        InputContext current = contextManager.getCurrentContext();

        boolean messageOpen = current == notificationContext;
        boolean showWorld = current == worldMapContext
            || (messageOpen && previousContext == worldMapContext);
        boolean showBattle = current == battleContext
            || current == timingChallengeContext
            || (messageOpen && previousContext == battleContext);

        if (current == mainMenuContext) {
            mainMenuRenderer.render(
                mainMenuContext.getSelectedOption(),
                mainMenuContext.getOptions()
            );
        }

        if (showWorld) {
            worldRenderer.render(delta);
        } else if (showBattle) {
            battleRenderer.render(
                battleState,
                battleContext.getMenuState(),
                battleContext.getSelectedOption(),
                battleContext.getAvailableActions(),
                battleContext.getSelectedOption()
            );
            timingChallengeRenderer.render();
        }

        notificationUI.render();
    }

    @Override
    public void resize(int width, int height) {
        mainMenuRenderer.resize(width, height);
        worldRenderer.resize(width, height);
        battleRenderer.resize(width, height);
        notificationUI.resize(width, height);
        timingChallengeRenderer.resize(width, height);
    }

    @Override
    public void dispose() {
        mainMenuRenderer.dispose();
        worldRenderer.dispose();
        battleRenderer.dispose();
        notificationUI.dispose();
        timingChallengeRenderer.dispose();
    }

    public void enterBattle() {
        contextManager.setContext(battleContext);
    }

    public void resumeGame() {
        if (previousContext != null) {
            contextManager.setContext(previousContext);
            previousContext = null;
        }
    }

    public void returnToWorldMap() {
        contextManager.setContext(worldMapContext);
    }
}
