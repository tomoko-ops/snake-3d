package snake3d.game;

import org.joml.Vector3f;

import java.awt.Color;

/**
 * Distinct 3D snake skins with custom color patterns, metallic/roughness properties, and dorsal crest geometry.
 */
public enum SnakeSkin {
    EMERALD(
            "Изумрудная",
            Pattern.GRADIENT,
            Crest.SPHERE,
            new Vector3f(0.06f, 0.85f, 0.42f),
            new Vector3f(0.10f, 0.82f, 0.44f),
            new Vector3f(0.05f, 0.56f, 0.82f),
            new Vector3f(0.18f, 0.95f, 0.65f),
            new Vector3f(0.18f, 0.95f, 0.65f),
            new Vector3f(1.00f, 0.80f, 0.18f),
            new Vector3f(0.95f, 0.10f, 0.20f),
            new Vector3f(0.18f, 0.95f, 0.72f),
            0.18f, 0.24f, 0.08f,
            new Color(26, 224, 128), new Color(20, 175, 195), new Color(255, 204, 55)
    ),
    LAVA(
            "Магма",
            Pattern.MAGMA,
            Crest.CRYSTAL,
            new Vector3f(0.05f, 0.04f, 0.05f),
            new Vector3f(0.04f, 0.03f, 0.04f),
            new Vector3f(0.92f, 0.16f, 0.02f),
            new Vector3f(1.00f, 0.42f, 0.05f),
            new Vector3f(1.00f, 0.28f, 0.02f),
            new Vector3f(1.00f, 0.86f, 0.16f),
            new Vector3f(1.00f, 0.46f, 0.06f),
            new Vector3f(1.00f, 0.30f, 0.05f),
            0.32f, 0.24f, 0.10f,
            new Color(32, 24, 26), new Color(245, 58, 12), new Color(255, 145, 25)
    ),
    CYBER(
            "Кибер-неон",
            Pattern.STRIPED,
            Crest.CRYSTAL,
            new Vector3f(0.12f, 0.14f, 0.22f),
            new Vector3f(0.12f, 0.14f, 0.22f),
            new Vector3f(0.95f, 0.18f, 0.82f),
            new Vector3f(0.12f, 0.92f, 1.00f),
            new Vector3f(0.14f, 0.94f, 1.00f),
            new Vector3f(0.12f, 0.96f, 1.00f),
            new Vector3f(1.00f, 0.18f, 0.78f),
            new Vector3f(0.24f, 0.90f, 1.00f),
            0.14f, 0.72f, 0.16f,
            new Color(38, 44, 68), new Color(245, 55, 215), new Color(40, 235, 255)
    ),
    GOLD(
            "Золотой дракон",
            Pattern.GRADIENT,
            Crest.CRYSTAL,
            new Vector3f(1.00f, 0.76f, 0.18f),
            new Vector3f(0.98f, 0.74f, 0.18f),
            new Vector3f(0.84f, 0.44f, 0.08f),
            new Vector3f(0.95f, 0.12f, 0.18f),
            new Vector3f(0.92f, 0.10f, 0.18f),
            new Vector3f(0.18f, 0.96f, 0.56f),
            new Vector3f(1.00f, 0.65f, 0.12f),
            new Vector3f(1.00f, 0.78f, 0.24f),
            0.14f, 0.85f, 0.10f,
            new Color(255, 198, 52), new Color(215, 120, 25), new Color(240, 40, 56)
    ),
    FROST(
            "Ледяная",
            Pattern.GRADIENT,
            Crest.CRYSTAL,
            new Vector3f(0.08f, 0.56f, 0.96f),
            new Vector3f(0.10f, 0.54f, 0.96f),
            new Vector3f(0.38f, 0.84f, 1.00f),
            new Vector3f(0.65f, 0.96f, 1.00f),
            new Vector3f(0.75f, 0.96f, 1.00f),
            new Vector3f(0.15f, 0.98f, 1.00f),
            new Vector3f(0.28f, 0.84f, 1.00f),
            new Vector3f(0.24f, 0.78f, 1.00f),
            0.12f, 0.38f, 0.10f,
            new Color(28, 142, 245), new Color(98, 214, 255), new Color(210, 246, 255)
    ),
    CORAL(
            "Коралловый аспид",
            Pattern.RINGS,
            Crest.SPHERE,
            new Vector3f(0.92f, 0.12f, 0.14f),
            new Vector3f(0.92f, 0.12f, 0.14f),
            new Vector3f(0.05f, 0.05f, 0.07f),
            new Vector3f(1.00f, 0.84f, 0.12f),
            new Vector3f(1.00f, 0.84f, 0.14f),
            new Vector3f(1.00f, 0.82f, 0.18f),
            new Vector3f(0.85f, 0.08f, 0.14f),
            new Vector3f(1.00f, 0.42f, 0.20f),
            0.18f, 0.18f, 0.06f,
            new Color(235, 35, 42), new Color(24, 24, 30), new Color(255, 214, 35)
    );

    public enum Pattern {
        GRADIENT,
        STRIPED,
        RINGS,
        MAGMA
    }

    public enum Crest {
        SPHERE,
        CRYSTAL
    }

    public final String displayName;
    public final Pattern pattern;
    public final Crest crest;
    public final Vector3f headColor;
    public final Vector3f bodyColorA;
    public final Vector3f bodyColorB;
    public final Vector3f accentColor;
    public final Vector3f dorsalColor;
    public final Vector3f eyeColor;
    public final Vector3f tongueColor;
    public final Vector3f headGlowColor;
    public final float roughness;
    public final float metallic;
    public final float baseEmissive;
    public final Color swatch1;
    public final Color swatch2;
    public final Color swatch3;

    SnakeSkin(
            String displayName,
            Pattern pattern,
            Crest crest,
            Vector3f headColor,
            Vector3f bodyColorA,
            Vector3f bodyColorB,
            Vector3f accentColor,
            Vector3f dorsalColor,
            Vector3f eyeColor,
            Vector3f tongueColor,
            Vector3f headGlowColor,
            float roughness,
            float metallic,
            float baseEmissive,
            Color swatch1,
            Color swatch2,
            Color swatch3) {
        this.displayName = displayName;
        this.pattern = pattern;
        this.crest = crest;
        this.headColor = headColor;
        this.bodyColorA = bodyColorA;
        this.bodyColorB = bodyColorB;
        this.accentColor = accentColor;
        this.dorsalColor = dorsalColor;
        this.eyeColor = eyeColor;
        this.tongueColor = tongueColor;
        this.headGlowColor = headGlowColor;
        this.roughness = roughness;
        this.metallic = metallic;
        this.baseEmissive = baseEmissive;
        this.swatch1 = swatch1;
        this.swatch2 = swatch2;
        this.swatch3 = swatch3;
    }

    /**
     * Computes segment RGB color and emissive intensity based on skin pattern and digestion pulse.
     */
    public float computeSegmentStyle(int segIndex, int segCount, float pulseBoost, Vector3f outColor, Vector3f outEmissive) {
        float t = segCount > 1 ? (float) segIndex / (float) (segCount - 1) : 0.0f;
        float emissive = baseEmissive + 0.42f * pulseBoost;

        switch (pattern) {
            case GRADIENT -> {
                outColor.set(bodyColorA).lerp(bodyColorB, t);
                outEmissive.set(outColor).mul(0.85f);
            }
            case STRIPED -> {
                int mod = segIndex % 3;
                if (mod == 0) {
                    outColor.set(bodyColorA);
                    outEmissive.set(accentColor).mul(0.25f);
                } else if (mod == 1) {
                    outColor.set(bodyColorB);
                    outEmissive.set(bodyColorB);
                    emissive += 0.42f;
                } else {
                    outColor.set(accentColor);
                    outEmissive.set(accentColor);
                    emissive += 0.42f;
                }
            }
            case RINGS -> {
                // Coral snake pattern: red, yellow, black, yellow
                int mod = segIndex % 4;
                if (mod == 0) {
                    outColor.set(bodyColorA);
                } else if (mod == 2) {
                    outColor.set(bodyColorB);
                } else {
                    outColor.set(accentColor);
                }
                outEmissive.set(outColor).mul(0.55f);
            }
            case MAGMA -> {
                if (segIndex % 2 == 0) {
                    outColor.set(bodyColorA);
                    outEmissive.set(bodyColorB);
                    emissive = 0.04f + 0.45f * pulseBoost;
                } else {
                    outColor.set(bodyColorB);
                    outEmissive.set(bodyColorB);
                    emissive = 0.48f + 0.40f * pulseBoost;
                }
            }
        }

        if (pulseBoost > 0.01f) {
            outColor.lerp(accentColor, 0.35f * pulseBoost);
        }
        return emissive;
    }

    public SnakeSkin next() {
        SnakeSkin[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public SnakeSkin prev() {
        SnakeSkin[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }
}
