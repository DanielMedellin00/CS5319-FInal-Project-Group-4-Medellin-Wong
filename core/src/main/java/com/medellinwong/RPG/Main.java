package com.medellinwong.RPG;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.ScreenUtils;
import com.medellinwong.RPG.logic.contracts.TurnServiceOutput;
import com.medellinwong.RPG.logic.services.*;
import com.medellinwong.RPG.presentation.input.*;
import com.medellinwong.RPG.logic.services.*;
import com.medellinwong.RPG.domain.enums.BattleOutcome;
import com.medellinwong.RPG.domain.enums.Direction;
import com.medellinwong.RPG.data.assets.EnemyMapSpriteData;
import com.medellinwong.RPG.presentation.input.*;
import com.medellinwong.RPG.presentation.state.CharacterVisuals;
import com.medellinwong.RPG.presentation.state.PartyTrail;
import com.medellinwong.RPG.logic.state.PlayerState;
import com.medellinwong.RPG.data.assets.AssetReader;
import com.medellinwong.RPG.data.assets.GdxAssetReader;
import com.medellinwong.RPG.data.json.JsonGameDataLoader;
import com.medellinwong.RPG.presentation.render.BattleRenderer;
import com.medellinwong.RPG.presentation.render.EnemyPoseTracker;
import com.medellinwong.RPG.presentation.render.MainMenuRenderer;
import com.medellinwong.RPG.presentation.render.NotificationUI;
import com.medellinwong.RPG.presentation.render.TimingChallengeRenderer;
import com.medellinwong.RPG.presentation.render.WorldRenderer;
import com.medellinwong.RPG.logic.state.BattleState;
import com.medellinwong.RPG.domain.model.Character;
import com.medellinwong.RPG.domain.world.Area;
import com.medellinwong.RPG.domain.world.CollisionMap;

import java.util.*;

public class Main extends ApplicationAdapter {

    private static final String CHARACTERS_JSON = "battle/characters.json";
    private static final String[] AREA_IDS = {"forest_village", "boss_cave"};

    private GameClock gameClock;

    private InputContextManager contextManager;
    private InputHandler inputHandler;

    private WorldMapContext worldMapContext;
    private BattleContext battleContext;
    private MainMenuContext mainMenuContext;
    private NotificationContext notificationContext;
    private TimingChallengeContext timingChallengeContext;

    private PlayerState player;
    private PartyTrail partyTrail;
    private AreaService areaService;

    private MovementService movementService;
    private EnemyService enemyService;
    private EncounterService encounterService;
    private ProgressionService levelingSystem;
    private CombatService combatSystem;
    private TurnService turnSystem;
    private TimingChallengeService timingChallengeSystem;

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

        gameClock = new GameClock();

        AssetReader assetReader = new GdxAssetReader();
        JsonGameDataLoader dataLoader = new JsonGameDataLoader(assetReader);
        String charactersJson = dataLoader.readCharactersJson(CHARACTERS_JSON);
        List<Character> loadedParty = dataLoader.loadParty(charactersJson);

        List<String> spritePaths =
            dataLoader.loadPartySpritePaths(charactersJson);

        Map<Character, CharacterVisuals> partyVisuals = new IdentityHashMap<>();

        for (int i = 0; i < loadedParty.size(); i++) {
            partyVisuals.put(
                loadedParty.get(i),
                new CharacterVisuals(spritePaths.get(i))
            );
        }

        List<Character> enemyTemplates = dataLoader.loadEnemyTemplates(charactersJson);
        Map<String, Area> areas = dataLoader.loadAreas(AREA_IDS);

        battleState = new BattleState();


        player = new PlayerState();
        partyTrail = new PartyTrail();

        combatSystem = new CombatService(battleState);
        levelingSystem = new ProgressionService(battleState);


        timingChallengeSystem = new TimingChallengeService(
            battleState,
            combatSystem,
            rng
        );
        turnSystem = new TurnService(
            new TurnServiceOutput() {
                @Override
                public void showNotification(String message) {
                    Main.this.showNotification(message);
                }

                @Override
                public void onBattleEnded(BattleOutcome outcome, int enemyCount) {
                    levelingSystem.handleBattleEnded(outcome);

                    String message = "????";

                    if (outcome == BattleOutcome.VICTORY) {
                        message = "Victory! You defeated all enemies!";
                    } else if (outcome == BattleOutcome.DEFEAT) {
                        message = "Defeat! Your party has fallen!";
                    } else if (outcome == BattleOutcome.FLEE) {
                        message = "Your party has fled!";
                    }

                    previousContext = battleContext;
                    battleFinished = true;

                    notificationUI.showMessage(message);
                    contextManager.setContext(notificationContext);

                    enemyService.onBattleEnded(outcome);
                }
            },
            battleState,
            timingChallengeSystem
        );

        timingChallengeSystem.setActionCompletionHandler(turnSystem);


        movementService = new MovementService(
            player,
            null,
            this::handleTileTriggered,
            partyTrail::onPlayerMoved
        );

        enemyService = new EnemyService(this::handleEnemyTouched, null, player, rng);

        encounterService = new EncounterService(enemyTemplates, rng);

        areaService = new AreaService(
            this::handleAreaChanged,
            this::showNotification,
            areas
        );

        contextManager = new InputContextManager();
        worldMapContext = new WorldMapContext(
            movementService,
            this::handleWorldFocusChanged
        );
        battleContext = new BattleContext(turnSystem, battleState);
        notificationContext = new NotificationContext(this::handleNotificationDismissed);
        mainMenuContext = new MainMenuContext(
            () -> contextManager.setContext(worldMapContext),
            this::resumeGame,
            () -> Gdx.app.exit()
        );
        timingChallengeContext = new TimingChallengeContext(timingChallengeSystem);

        inputHandler = new InputHandler(contextManager);
        Gdx.input.setInputProcessor(inputHandler);

        worldRenderer = new WorldRenderer(
            player,
            partyTrail,
            party,
            enemyService,
            areaService,
            convertEnemyMapSprites(dataLoader.loadEnemyMapSprites(charactersJson)),
            partyVisuals
        );
        enemyPoseTracker = new EnemyPoseTracker(battleState, timingChallengeSystem);

        timingChallengeSystem.setActionResolvedHandler(enemyPoseTracker);

        battleRenderer = new BattleRenderer(enemyPoseTracker, charactersJson);
        notificationUI = new NotificationUI();
        mainMenuRenderer = new MainMenuRenderer();
        timingChallengeRenderer = new TimingChallengeRenderer(timingChallengeSystem);

        battleState.addPartyMembers(loadedParty);
        party.addAll(loadedParty);
        player.setParty(loadedParty);
        areaService.start(AREA_IDS[0]);

        contextManager.setContext(mainMenuContext);
    }


    private static Map<String, WorldRenderer.MapSprite> convertEnemyMapSprites(
        Map<String, EnemyMapSpriteData> data
    ) {
        Map<String, WorldRenderer.MapSprite> sprites = new HashMap<>();

        data.forEach((name, sprite) -> sprites.put(
            name,
            new WorldRenderer.MapSprite(
                sprite.sheet(),
                sprite.frameWidth(),
                sprite.frameHeight(),
                sprite.directional()
            )
        ));

        return sprites;
    }


    private void handleAreaChanged(
        Area area,
        float feetX,
        float feetY,
        Direction facing
    ) {
        movementService.onAreaChanged(area, feetX, feetY, facing);
        enemyService.onAreaChanged(area);
        worldRenderer.onAreaChanged();
    }

    private void handleTileTriggered(int tileType, int col, int row) {
        if (tileType == CollisionMap.WARP) {
            areaService.handleTileTrigger(tileType, col, row);
        } else if (tileType == CollisionMap.DOOR) {
            showNotification("The door is locked.");
        }
    }

    private void handleEnemyTouched(String enemyType) {
        List<Character> enemies = encounterService.createParty(enemyType);

        battleState.startBattle(enemies);
        turnSystem.startBattle();
        enemyPoseTracker.onBattleStarted();
        enterBattle();
    }

    private void handleWorldFocusChanged(boolean focused) {
        movementService.setFocused(focused);
        enemyService.setFocused(focused);
    }

    private void showNotification(String message) {
        if (contextManager.getCurrentContext() != notificationContext) {
            if (contextManager.getCurrentContext() == timingChallengeContext
                && timingChallengeSystem.getMode() == TimingChallengeService.Mode.NONE) {
                previousContext = battleContext;
            } else {
                previousContext = contextManager.getCurrentContext();
            }
        }

        notificationUI.showMessage(message);
        contextManager.setContext(notificationContext);
    }

    private void handleNotificationDismissed() {

        if (battleFinished) {
            contextManager.setContext(worldMapContext);
            previousContext = null;
            battleFinished = false;
        } else if (previousContext != null) {
            contextManager.setContext(previousContext);
        }

        previousContext = null;

        notificationUI.clearMessage();

        turnSystem.onNotificationDismiss();
    }

    private void startBattle(List<Character> enemies) {
        battleState.startBattle(enemies);
        turnSystem.startBattle();
        enemyPoseTracker.onBattleStarted();
        enterBattle();
    }


    @Override
    public void render() {
        float delta = Gdx.graphics.getDeltaTime();

        timingChallengeSystem.update(delta);

        float dt = gameClock.tick(delta);

        movementService.update(dt);
        enemyService.update(dt);
        enemyPoseTracker.update(dt);

        if (timingChallengeSystem.consumeChallengeStarted()) {
            contextManager.setContext(timingChallengeContext);
        }

        if (timingChallengeSystem.consumeChallengeFinished()) {
            if (contextManager.getCurrentContext() == timingChallengeContext) {
                contextManager.setContext(battleContext);
            }
        }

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
