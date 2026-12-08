package snake3d.game;

import org.joml.Vector2i;
import org.joml.Vector3f;

import java.awt.Color;
import java.util.List;

/**
 * Biome themes defining lighting, arena materials, surrounding 3D scenery, ambient particles, and interior obstacles.
 */
public enum MapTheme {
    NEON(
            "Неоновая арена",
            new Vector3f(0.018f, 0.028f, 0.048f),
            new Vector3f(2.75f, 2.68f, 2.55f),
            new Vector3f(0.11f, 0.16f, 0.25f),
            new Vector3f(0.04f, 0.09f, 0.11f),
            new Vector3f(0.10f, 0.26f, 0.34f),
            new Vector3f(0.042f, 0.062f, 0.094f),
            new Vector3f(0.060f, 0.088f, 0.132f),
            0.34f, 0.26f,
            new Vector3f(0.04f, 0.16f, 0.22f), 0.45f,
            new Vector3f(0.10f, 0.13f, 0.19f),
            new Vector3f(0.12f, 0.95f, 0.76f),
            new Vector3f(0.045f, 0.062f, 0.095f),
            new Vector3f(0.20f, 0.90f, 0.95f),
            new Vector3f(0.30f, 0.95f, 0.65f),
            new Color(60, 235, 195),
            List.of()
    ),
    DESERT(
            "Пустыня",
            new Vector3f(0.105f, 0.068f, 0.042f),
            new Vector3f(3.25f, 2.75f, 2.05f),
            new Vector3f(0.24f, 0.18f, 0.12f),
            new Vector3f(0.14f, 0.08f, 0.04f),
            new Vector3f(0.36f, 0.24f, 0.12f),
            new Vector3f(0.38f, 0.26f, 0.14f),
            new Vector3f(0.45f, 0.32f, 0.17f),
            0.68f, 0.60f,
            new Vector3f(0.22f, 0.14f, 0.04f), 0.28f,
            new Vector3f(0.32f, 0.22f, 0.13f),
            new Vector3f(1.00f, 0.66f, 0.18f),
            new Vector3f(0.22f, 0.14f, 0.08f),
            new Vector3f(1.00f, 0.78f, 0.35f),
            new Vector3f(0.95f, 0.58f, 0.22f),
            new Color(255, 195, 92),
            List.of(new Vector2i(4, 4), new Vector2i(15, 4), new Vector2i(4, 15), new Vector2i(15, 15))
    ),
    FOREST(
            "Лес",
            new Vector3f(0.022f, 0.048f, 0.036f),
            new Vector3f(2.70f, 2.80f, 2.25f),
            new Vector3f(0.12f, 0.20f, 0.14f),
            new Vector3f(0.05f, 0.11f, 0.06f),
            new Vector3f(0.14f, 0.32f, 0.18f),
            new Vector3f(0.068f, 0.165f, 0.082f),
            new Vector3f(0.095f, 0.215f, 0.105f),
            0.58f, 0.50f,
            new Vector3f(0.10f, 0.24f, 0.08f), 0.30f,
            new Vector3f(0.14f, 0.10f, 0.07f),
            new Vector3f(0.42f, 0.92f, 0.35f),
            new Vector3f(0.07f, 0.10f, 0.06f),
            new Vector3f(0.75f, 0.96f, 0.28f),
            new Vector3f(0.32f, 0.94f, 0.45f),
            new Color(128, 232, 118),
            List.of(new Vector2i(5, 5), new Vector2i(14, 5), new Vector2i(5, 15), new Vector2i(14, 15))
    ),
    CITY(
            "Мегаполис",
            new Vector3f(0.028f, 0.022f, 0.055f),
            new Vector3f(2.45f, 2.40f, 2.70f),
            new Vector3f(0.11f, 0.12f, 0.24f),
            new Vector3f(0.07f, 0.04f, 0.12f),
            new Vector3f(0.28f, 0.14f, 0.42f),
            new Vector3f(0.048f, 0.052f, 0.068f),
            new Vector3f(0.066f, 0.072f, 0.092f),
            0.32f, 0.24f,
            new Vector3f(0.18f, 0.08f, 0.26f), 0.48f,
            new Vector3f(0.11f, 0.12f, 0.16f),
            new Vector3f(0.95f, 0.22f, 0.85f),
            new Vector3f(0.05f, 0.05f, 0.08f),
            new Vector3f(0.22f, 0.90f, 1.00f),
            new Vector3f(1.00f, 0.28f, 0.82f),
            new Color(235, 118, 255),
            List.of(new Vector2i(4, 6), new Vector2i(15, 6), new Vector2i(4, 13), new Vector2i(15, 13))
    ),
    WINTER(
            "Ледяной пик",
            new Vector3f(0.055f, 0.095f, 0.145f),
            new Vector3f(2.90f, 3.00f, 3.15f),
            new Vector3f(0.18f, 0.26f, 0.36f),
            new Vector3f(0.10f, 0.18f, 0.25f),
            new Vector3f(0.22f, 0.42f, 0.55f),
            new Vector3f(0.28f, 0.42f, 0.56f),
            new Vector3f(0.42f, 0.54f, 0.66f),
            0.16f, 0.22f,
            new Vector3f(0.12f, 0.34f, 0.48f), 0.42f,
            new Vector3f(0.22f, 0.30f, 0.40f),
            new Vector3f(0.32f, 0.90f, 1.00f),
            new Vector3f(0.14f, 0.21f, 0.30f),
            new Vector3f(0.85f, 0.96f, 1.00f),
            new Vector3f(0.45f, 0.88f, 1.00f),
            new Color(125, 226, 255),
            List.of(new Vector2i(6, 4), new Vector2i(13, 4), new Vector2i(6, 15), new Vector2i(13, 15))
    );

    public final String displayName;
    public final Vector3f clearColor;
    public final Vector3f lightColor;
    public final Vector3f ambientSky;
    public final Vector3f ambientGround;
    public final Vector3f rimColor;
    public final Vector3f tileColorA;
    public final Vector3f tileColorB;
    public final float tileRoughnessA;
    public final float tileRoughnessB;
    public final Vector3f tileTrimColor;
    public final float tileTrimStrength;
    public final Vector3f wallColor;
    public final Vector3f wallTrimColor;
    public final Vector3f pedestalColor;
    public final Vector3f ambientParticleColorA;
    public final Vector3f ambientParticleColorB;
    public final Color uiAccent;
    private final List<Vector2i> obstacles;

    MapTheme(
            String displayName,
            Vector3f clearColor,
            Vector3f lightColor,
            Vector3f ambientSky,
            Vector3f ambientGround,
            Vector3f rimColor,
            Vector3f tileColorA,
            Vector3f tileColorB,
            float tileRoughnessA,
            float tileRoughnessB,
            Vector3f tileTrimColor,
            float tileTrimStrength,
            Vector3f wallColor,
            Vector3f wallTrimColor,
            Vector3f pedestalColor,
            Vector3f ambientParticleColorA,
            Vector3f ambientParticleColorB,
            Color uiAccent,
            List<Vector2i> obstacles) {
        this.displayName = displayName;
        this.clearColor = clearColor;
        this.lightColor = lightColor;
        this.ambientSky = ambientSky;
        this.ambientGround = ambientGround;
        this.rimColor = rimColor;
        this.tileColorA = tileColorA;
        this.tileColorB = tileColorB;
        this.tileRoughnessA = tileRoughnessA;
        this.tileRoughnessB = tileRoughnessB;
        this.tileTrimColor = tileTrimColor;
        this.tileTrimStrength = tileTrimStrength;
        this.wallColor = wallColor;
        this.wallTrimColor = wallTrimColor;
        this.pedestalColor = pedestalColor;
        this.ambientParticleColorA = ambientParticleColorA;
        this.ambientParticleColorB = ambientParticleColorB;
        this.uiAccent = uiAccent;
        this.obstacles = obstacles;
    }

    public List<Vector2i> getObstacles() {
        return obstacles;
    }

    public MapTheme next() {
        MapTheme[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public MapTheme prev() {
        MapTheme[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }
}
