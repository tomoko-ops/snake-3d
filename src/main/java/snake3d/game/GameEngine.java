package snake3d.game;

import org.joml.Vector2i;
import org.joml.Vector3f;
import snake3d.audio.SoundEngine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Core 20x20 grid game logic, smooth sub-tick interpolation, food/combo system, particles, and state management.
 */
public class GameEngine {
    public static final int GRID_SIZE = 20;
    public static final float GOLDEN_DURATION = 8.5f;
    public static final float COMBO_WINDOW = 4.5f;

    private static final int MAX_COMBO = 5;
    private static final int APPLES_PER_BONUS = 5;
    private static final int MAX_AMBIENT_PARTICLES = 26;

    private final SoundEngine sound;
    private final Random rng = new Random();

    private GameState state = GameState.MENU;
    private MapTheme currentMap = MapTheme.NEON;
    private SnakeSkin currentSkin = SnakeSkin.EMERALD;
    private boolean wrapWalls = false;
    private boolean cameraAngled = false;
    private float cameraBlend = 0.0f;

    private final List<Vector2i> segments = new ArrayList<>();
    private final List<Vector2i> prevSegments = new ArrayList<>();
    private Direction direction = Direction.RIGHT;
    private final Deque<Direction> inputQueue = new ArrayDeque<>(2);

    private float moveProgress = 1.0f;
    private float tickDuration = 0.145f;
    private float elapsedTime = 0.0f;

    private final Vector2i food = new Vector2i(14, 10);
    private boolean bonusActive = false;
    private final Vector2i bonusFood = new Vector2i(6, 6);
    private float bonusTimer = 0.0f;

    private int score = 0;
    private int highScore = 0;
    private boolean newRecord = false;
    private int applesEaten = 0;
    private int combo = 1;
    private float comboTimer = 0.0f;
    private int pendingGrowth = 0;

    private final List<Float> digestPulses = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Shockwave> shockwaves = new ArrayList<>();

    private float cameraShake = 0.0f;
    private final Vector3f burstLightPos = new Vector3f(0.0f, 1.0f, 0.0f);
    private final Vector3f burstLightColor = new Vector3f(1.0f, 0.4f, 0.2f);
    private float burstLightIntensity = 0.0f;

    public GameEngine(SoundEngine sound) {
        this.sound = sound;
        this.highScore = loadHighScore();
        loadPrefs();
        resetBoard(GameState.MENU);
        seedAmbientParticles();
    }

    public static float gridToWorldX(int gx) {
        return gx - (GRID_SIZE - 1) * 0.5f;
    }

    public static float gridToWorldZ(int gz) {
        return gz - (GRID_SIZE - 1) * 0.5f;
    }

    public void startGame() {
        resetBoard(GameState.PLAYING);
        sound.playStart();
    }

    public void resetBoard(GameState targetState) {
        segments.clear();
        prevSegments.clear();
        inputQueue.clear();
        digestPulses.clear();
        shockwaves.clear();

        // Remove non-ambient burst particles while preserving ambient atmosphere
        particles.removeIf(p -> !p.ambient);

        int startX = 9;
        int startZ = 10;
        for (int i = 0; i < 4; i++) {
            segments.add(new Vector2i(startX - i, startZ));
            prevSegments.add(new Vector2i(startX - i, startZ));
        }
        direction = Direction.RIGHT;
        moveProgress = 1.0f;
        tickDuration = 0.145f;
        score = 0;
        newRecord = false;
        applesEaten = 0;
        combo = 1;
        comboTimer = 0.0f;
        pendingGrowth = 0;
        bonusActive = false;
        bonusTimer = 0.0f;
        cameraShake = 0.0f;
        burstLightIntensity = 0.0f;

        spawnFood();
        state = targetState;
    }

    /**
     * Populates a picturesque active mid-game scene for visual inspection and screenshot capture.
     */
    public void setupShowcaseState() {
        setupShowcaseState(currentMap, currentSkin);
    }

    public void setupShowcaseState(MapTheme map, SnakeSkin skin) {
        this.currentMap = map != null ? map : MapTheme.NEON;
        this.currentSkin = skin != null ? skin : SnakeSkin.EMERALD;
        resetBoard(GameState.PLAYING);
        particles.clear();
        seedAmbientParticles();
        segments.clear();
        prevSegments.clear();

        int[][] coords = {
                {12, 9},  // head approaching ruby apple at (14, 9)
                {11, 9},
                {10, 9},
                {9, 9},
                {9, 10},
                {9, 11},
                {8, 11},
                {7, 11},
                {6, 11},
                {6, 10},
                {6, 9},
                {5, 9}
        };
        for (int[] c : coords) {
            segments.add(new Vector2i(c[0], c[1]));
            prevSegments.add(new Vector2i(c[0], c[1]));
        }
        direction = Direction.RIGHT;
        moveProgress = 0.45f;
        // Shift prevSegments one cell back along path for live smooth interpolation look
        prevSegments.get(0).set(11, 9);
        prevSegments.get(1).set(10, 9);
        prevSegments.get(2).set(9, 9);
        prevSegments.get(3).set(9, 10);
        prevSegments.get(4).set(9, 11);
        prevSegments.get(5).set(8, 11);
        prevSegments.get(6).set(7, 11);
        prevSegments.get(7).set(6, 11);
        prevSegments.get(8).set(6, 10);
        prevSegments.get(9).set(6, 9);
        prevSegments.get(10).set(5, 9);
        prevSegments.get(11).set(4, 9);

        food.set(14, 9);
        bonusActive = true;
        bonusFood.set(12, 14);
        bonusTimer = GOLDEN_DURATION * 0.65f;

        score = 140;
        highScore = 280;
        applesEaten = 9;
        combo = 3;
        comboTimer = COMBO_WINDOW * 0.72f;
        tickDuration = computeTickDuration();

        digestPulses.add(0.28f);
        digestPulses.add(0.68f);

        float fx = gridToWorldX(12);
        float fz = gridToWorldZ(14);
        spawnBurst(fx, 0.55f, fz, 1.0f, 0.82f, 0.22f, 22);
        Vector3f sg = currentSkin.headGlowColor;
        shockwaves.add(new Shockwave(gridToWorldX(12), gridToWorldZ(9), sg.x, sg.y, sg.z, 2.3f, 0.70f));
        triggerBurstLight(gridToWorldX(12), 0.7f, gridToWorldZ(14), 1.0f, 0.8f, 0.25f, 3.5f);
    }

    public MapTheme getMapTheme() {
        return currentMap;
    }

    public void setMapTheme(MapTheme map) {
        if (map == null || map == currentMap) {
            return;
        }
        currentMap = map;
        savePrefs();
        particles.removeIf(p -> p.ambient);
        seedAmbientParticles();
        if (state == GameState.PLAYING || state == GameState.PAUSED) {
            resetBoard(GameState.PLAYING);
        } else {
            resetBoard(state);
        }
    }

    public void nextMap() {
        setMapTheme(currentMap.next());
    }

    public void prevMap() {
        setMapTheme(currentMap.prev());
    }

    public SnakeSkin getSnakeSkin() {
        return currentSkin;
    }

    public void setSnakeSkin(SnakeSkin skin) {
        if (skin == null || skin == currentSkin) {
            return;
        }
        currentSkin = skin;
        savePrefs();
    }

    public void nextSkin() {
        setSnakeSkin(currentSkin.next());
    }

    public void prevSkin() {
        setSnakeSkin(currentSkin.prev());
    }

    public List<Vector2i> getObstacles() {
        return currentMap.getObstacles();
    }

    public boolean isObstacle(int gx, int gz) {
        for (Vector2i ob : currentMap.getObstacles()) {
            if (ob.x == gx && ob.y == gz) {
                return true;
            }
        }
        return false;
    }

    public void queueDirection(Direction next) {
        if (state != GameState.PLAYING || next == null) {
            return;
        }
        Direction lastPlanned = inputQueue.isEmpty() ? direction : inputQueue.peekLast();
        if (next == lastPlanned || next.isOpposite(lastPlanned)) {
            return;
        }
        if (inputQueue.size() < 2) {
            inputQueue.addLast(next);
        }
    }

    public void togglePause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
        } else if (state == GameState.PAUSED) {
            state = GameState.PLAYING;
        }
    }

    public void toggleWrapWalls() {
        if (state == GameState.MENU || state == GameState.PAUSED || state == GameState.GAME_OVER) {
            wrapWalls = !wrapWalls;
        }
    }

    public void toggleCameraAngle() {
        cameraAngled = !cameraAngled;
    }

    public void update(float rawDt) {
        float dt = Math.min(rawDt, 0.05f);
        elapsedTime += dt;

        // Smooth camera angle blend
        float targetBlend = cameraAngled ? 1.0f : 0.0f;
        cameraBlend += (targetBlend - cameraBlend) * Math.min(1.0f, dt * 7.0f);

        // Decay camera shake and transient burst light
        cameraShake = Math.max(0.0f, cameraShake - dt * 2.4f);
        burstLightIntensity = Math.max(0.0f, burstLightIntensity - dt * 5.2f);

        updateParticlesAndShockwaves(dt);

        if (state != GameState.PLAYING) {
            return;
        }

        // Update combo decay
        if (combo > 1) {
            comboTimer -= dt;
            if (comboTimer <= 0.0f) {
                combo = 1;
                comboTimer = 0.0f;
            }
        }

        // Update golden bonus crystal timer
        if (bonusActive) {
            bonusTimer -= dt;
            if (bonusTimer <= 0.0f) {
                bonusActive = false;
                bonusTimer = 0.0f;
            }
        }

        // Advance digestion pulses down the snake
        for (int i = digestPulses.size() - 1; i >= 0; i--) {
            float p = digestPulses.get(i) + dt * 1.45f;
            if (p >= 1.0f) {
                digestPulses.remove(i);
            } else {
                digestPulses.set(i, p);
            }
        }

        // Advance movement tick interpolation
        moveProgress += dt / tickDuration;
        while (moveProgress >= 1.0f && state == GameState.PLAYING) {
            moveProgress -= 1.0f;
            stepGrid();
        }
    }

    private void stepGrid() {
        // Snapshot previous positions for smooth visual interpolation
        prevSegments.clear();
        for (Vector2i seg : segments) {
            prevSegments.add(new Vector2i(seg));
        }

        if (!inputQueue.isEmpty()) {
            Direction nextDir = inputQueue.pollFirst();
            if (!nextDir.isOpposite(direction)) {
                if (nextDir != direction) {
                    sound.playTurn();
                }
                direction = nextDir;
            }
        }

        Vector2i head = segments.get(0);
        int nx = head.x + direction.dx;
        int nz = head.y + direction.dz;

        if (wrapWalls) {
            nx = Math.floorMod(nx, GRID_SIZE);
            nz = Math.floorMod(nz, GRID_SIZE);
        } else if (nx < 0 || nx >= GRID_SIZE || nz < 0 || nz >= GRID_SIZE) {
            triggerGameOver();
            return;
        }

        if (isObstacle(nx, nz)) {
            triggerGameOver();
            return;
        }

        boolean willEatFood = (nx == food.x && nz == food.y);
        boolean willEatBonus = bonusActive && (nx == bonusFood.x && nz == bonusFood.y);
        boolean willGrow = pendingGrowth > 0 || willEatFood || willEatBonus;

        // Check self-collision (tail tip vacates its cell if not growing)
        int checkLimit = willGrow ? segments.size() : segments.size() - 1;
        for (int i = 0; i < checkLimit; i++) {
            Vector2i seg = segments.get(i);
            if (seg.x == nx && seg.y == nz) {
                triggerGameOver();
                return;
            }
        }

        // Advance snake body
        segments.add(0, new Vector2i(nx, nz));
        if (pendingGrowth > 0) {
            pendingGrowth--;
            prevSegments.add(new Vector2i(prevSegments.get(prevSegments.size() - 1)));
        } else if (willEatFood || willEatBonus) {
            // Keep tail this tick (grows by 1) and duplicate last prevSegment so length matches
            prevSegments.add(new Vector2i(prevSegments.get(prevSegments.size() - 1)));
        } else {
            segments.remove(segments.size() - 1);
        }

        float wx = gridToWorldX(nx);
        float wz = gridToWorldZ(nz);

        if (willEatFood) {
            if (comboTimer > 0.0f) {
                combo = Math.min(MAX_COMBO, combo + 1);
            } else {
                combo = 1;
            }
            comboTimer = COMBO_WINDOW;

            score += 10 * combo;
            applesEaten++;
            updateHighScore();
            tickDuration = computeTickDuration();

            digestPulses.add(0.0f);
            spawnBurst(wx, 0.45f, wz, 1.0f, 0.28f, 0.22f, 24);
            shockwaves.add(new Shockwave(wx, wz, 1.0f, 0.35f, 0.22f, 3.2f, 0.58f));
            triggerBurstLight(wx, 0.8f, wz, 1.0f, 0.35f, 0.2f, 4.2f);
            sound.playEat(combo);

            spawnFood();
            if (!bonusActive && applesEaten % APPLES_PER_BONUS == 0) {
                spawnBonusCrystal();
            }
        }

        if (willEatBonus) {
            if (comboTimer > 0.0f) {
                combo = Math.min(MAX_COMBO, combo + 1);
            }
            comboTimer = COMBO_WINDOW;

            score += 50 * combo;
            pendingGrowth += 1;
            updateHighScore();
            tickDuration = computeTickDuration();

            bonusActive = false;
            bonusTimer = 0.0f;

            digestPulses.add(0.0f);
            spawnBurst(wx, 0.55f, wz, 1.0f, 0.84f, 0.22f, 38);
            shockwaves.add(new Shockwave(wx, wz, 1.0f, 0.85f, 0.25f, 4.5f, 0.72f));
            triggerBurstLight(wx, 0.9f, wz, 1.0f, 0.85f, 0.28f, 5.5f);
            sound.playBonus();
        }
    }

    private void triggerGameOver() {
        state = GameState.GAME_OVER;
        moveProgress = 1.0f;
        cameraShake = 0.75f;
        Vector2i head = segments.get(0);
        float wx = gridToWorldX(head.x);
        float wz = gridToWorldZ(head.y);
        spawnBurst(wx, 0.5f, wz, 1.0f, 0.22f, 0.16f, 44);
        shockwaves.add(new Shockwave(wx, wz, 1.0f, 0.20f, 0.16f, 5.0f, 0.85f));
        triggerBurstLight(wx, 0.9f, wz, 1.0f, 0.22f, 0.16f, 6.0f);
        sound.playGameOver();
    }

    private float computeTickDuration() {
        float speedFactor = Math.min(1.0f, score / 450.0f);
        return 0.145f - speedFactor * (0.145f - 0.072f);
    }

    private void spawnFood() {
        List<Vector2i> free = collectFreeCells();
        if (!free.isEmpty()) {
            food.set(free.get(rng.nextInt(free.size())));
        }
    }

    private void spawnBonusCrystal() {
        List<Vector2i> free = collectFreeCells();
        if (!free.isEmpty()) {
            bonusFood.set(free.get(rng.nextInt(free.size())));
            bonusActive = true;
            bonusTimer = GOLDEN_DURATION;
        }
    }

    private List<Vector2i> collectFreeCells() {
        List<Vector2i> free = new ArrayList<>(GRID_SIZE * GRID_SIZE);
        for (int x = 0; x < GRID_SIZE; x++) {
            for (int z = 0; z < GRID_SIZE; z++) {
                boolean occupied = (x == food.x && z == food.y)
                        || (bonusActive && x == bonusFood.x && z == bonusFood.y)
                        || isObstacle(x, z);
                if (!occupied) {
                    for (Vector2i seg : segments) {
                        if (seg.x == x && seg.y == z) {
                            occupied = true;
                            break;
                        }
                    }
                }
                if (!occupied) {
                    free.add(new Vector2i(x, z));
                }
            }
        }
        return free;
    }

    private void spawnBurst(float x, float y, float z, float r, float g, float b, int count) {
        for (int i = 0; i < count; i++) {
            double angle = rng.nextDouble() * Math.PI * 2.0;
            double speed = 1.8 + rng.nextDouble() * 4.6;
            float vx = (float) (Math.cos(angle) * speed);
            float vz = (float) (Math.sin(angle) * speed);
            float vy = 2.6f + rng.nextFloat() * 4.4f;
            float cr = Math.min(1.0f, Math.max(0.0f, r + (rng.nextFloat() - 0.5f) * 0.16f));
            float cg = Math.min(1.0f, Math.max(0.0f, g + (rng.nextFloat() - 0.5f) * 0.16f));
            float cb = Math.min(1.0f, Math.max(0.0f, b + (rng.nextFloat() - 0.5f) * 0.16f));
            float size = 0.08f + rng.nextFloat() * 0.09f;
            float life = 0.55f + rng.nextFloat() * 0.55f;
            float rotSpeed = (rng.nextFloat() - 0.5f) * 10.0f;
            particles.add(new Particle(x, y, z, vx, vy, vz, cr, cg, cb, size, life, rotSpeed, false));
        }
    }

    private void triggerBurstLight(float x, float y, float z, float r, float g, float b, float intensity) {
        burstLightPos.set(x, y, z);
        burstLightColor.set(r, g, b);
        burstLightIntensity = intensity;
    }

    private void seedAmbientParticles() {
        int current = countAmbientParticles();
        while (current < MAX_AMBIENT_PARTICLES) {
            spawnAmbientParticle();
            current++;
        }
    }

    private int countAmbientParticles() {
        int c = 0;
        for (Particle p : particles) {
            if (p.ambient) {
                c++;
            }
        }
        return c;
    }

    private void spawnAmbientParticle() {
        double angle = rng.nextDouble() * Math.PI * 2.0;
        double dist = 10.6 + rng.nextDouble() * 4.5;
        float x = (float) (Math.cos(angle) * dist);
        float z = (float) (Math.sin(angle) * dist);
        float y = 0.4f + rng.nextFloat() * 3.0f;
        float vx = (rng.nextFloat() - 0.5f) * 0.35f;
        float vy = currentMap == MapTheme.WINTER
                ? (-0.18f - rng.nextFloat() * 0.25f)
                : (0.12f + rng.nextFloat() * 0.25f);
        if (currentMap == MapTheme.WINTER) {
            y = 2.6f + rng.nextFloat() * 1.6f;
        }
        float vz = (rng.nextFloat() - 0.5f) * 0.35f;
        Vector3f c = rng.nextBoolean() ? currentMap.ambientParticleColorA : currentMap.ambientParticleColorB;
        float size = 0.055f + rng.nextFloat() * 0.045f;
        float life = 3.5f + rng.nextFloat() * 3.5f;
        particles.add(new Particle(x, y, z, vx, vy, vz, c.x, c.y, c.z, size, life, 1.5f, true));
    }

    private void updateParticlesAndShockwaves(float dt) {
        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            if (!it.next().update(dt)) {
                it.remove();
            }
        }
        seedAmbientParticles();

        Iterator<Shockwave> sit = shockwaves.iterator();
        while (sit.hasNext()) {
            if (!sit.next().update(dt)) {
                sit.remove();
            }
        }
    }

    /**
     * Returns smoothly interpolated XZ world position for segment {@code index}.
     * Avoids streaking across the arena when a segment wraps across an edge.
     */
    public void getInterpolatedSegment(int index, Vector3f out) {
        Vector2i cur = segments.get(index);
        if (index >= prevSegments.size() || state != GameState.PLAYING) {
            out.set(gridToWorldX(cur.x), 0.0f, gridToWorldZ(cur.y));
            return;
        }
        Vector2i prev = prevSegments.get(index);
        int dx = cur.x - prev.x;
        int dz = cur.y - prev.y;
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1) {
            out.set(gridToWorldX(cur.x), 0.0f, gridToWorldZ(cur.y));
            return;
        }
        float gx = prev.x + dx * moveProgress;
        float gz = prev.y + dz * moveProgress;
        out.set(gx - (GRID_SIZE - 1) * 0.5f, 0.0f, gz - (GRID_SIZE - 1) * 0.5f);
    }

    private void updateHighScore() {
        if (score > highScore) {
            highScore = score;
            newRecord = true;
            saveHighScore(highScore);
        }
    }

    private int loadHighScore() {
        try {
            Path path = getHighScorePath();
            if (Files.exists(path)) {
                String text = Files.readString(path, StandardCharsets.UTF_8).trim();
                return Math.max(0, Integer.parseInt(text));
            }
        } catch (IOException | NumberFormatException ignored) {
        }
        return 0;
    }

    private void saveHighScore(int value) {
        try {
            Path path = getHighScorePath();
            Files.createDirectories(path.getParent());
            Files.writeString(path, Integer.toString(value), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    private Path getHighScorePath() {
        return Paths.get(System.getProperty("user.home", "."), ".config", "snake3d", "highscore.txt");
    }

    private Path getPrefsPath() {
        return Paths.get(System.getProperty("user.home", "."), ".config", "snake3d", "prefs.txt");
    }

    private void loadPrefs() {
        try {
            Path path = getPrefsPath();
            if (!Files.exists(path)) {
                return;
            }
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                String trimmed = line.trim();
                if (trimmed.startsWith("map=")) {
                    currentMap = MapTheme.valueOf(trimmed.substring(4).trim());
                } else if (trimmed.startsWith("skin=")) {
                    currentSkin = SnakeSkin.valueOf(trimmed.substring(5).trim());
                }
            }
        } catch (IllegalArgumentException | IOException ignored) {
        }
    }

    private void savePrefs() {
        try {
            Path path = getPrefsPath();
            Files.createDirectories(path.getParent());
            String content = "map=" + currentMap.name() + "\nskin=" + currentSkin.name() + "\n";
            Files.writeString(path, content, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    // --- Accessors for Renderer & HUD ---

    public GameState getState() {
        return state;
    }

    public boolean isWrapWalls() {
        return wrapWalls;
    }

    public boolean isCameraAngled() {
        return cameraAngled;
    }

    public float getCameraBlend() {
        return cameraBlend;
    }

    public int getSegmentCount() {
        return segments.size();
    }

    public Direction getDirection() {
        return direction;
    }

    public float getElapsedTime() {
        return elapsedTime;
    }

    public Vector2i getFood() {
        return food;
    }

    public boolean isBonusActive() {
        return bonusActive;
    }

    public Vector2i getBonusFood() {
        return bonusFood;
    }

    public float getBonusProgress() {
        return bonusActive ? Math.max(0.0f, Math.min(1.0f, bonusTimer / GOLDEN_DURATION)) : 0.0f;
    }

    public int getScore() {
        return score;
    }

    public int getHighScore() {
        return highScore;
    }

    public boolean isNewRecord() {
        return newRecord;
    }

    public int getCombo() {
        return combo;
    }

    public float getComboProgress() {
        return combo > 1 ? Math.max(0.0f, Math.min(1.0f, comboTimer / COMBO_WINDOW)) : 0.0f;
    }

    public List<Float> getDigestPulses() {
        return digestPulses;
    }

    public List<Particle> getParticles() {
        return particles;
    }

    public List<Shockwave> getShockwaves() {
        return shockwaves;
    }

    public float getCameraShake() {
        return cameraShake;
    }

    public Vector3f getBurstLightPos() {
        return burstLightPos;
    }

    public Vector3f getBurstLightColor() {
        return burstLightColor;
    }

    public float getBurstLightIntensity() {
        return burstLightIntensity;
    }

    public boolean isMuted() {
        return sound.isMuted();
    }

    public void toggleMute() {
        sound.toggleMute();
    }
}
