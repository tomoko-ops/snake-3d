package snake3d.game;

import org.joml.Vector3f;

/**
 * Expanding glowing shockwave ring on the arena floor.
 */
public class Shockwave {
    public final Vector3f pos = new Vector3f();
    public final Vector3f color = new Vector3f();
    public float radius;
    public float maxRadius;
    public float life;
    public float maxLife;

    public Shockwave(float x, float z, float r, float g, float b, float maxRadius, float maxLife) {
        this.pos.set(x, 0.07f, z);
        this.color.set(r, g, b);
        this.radius = 0.25f;
        this.maxRadius = maxRadius;
        this.life = maxLife;
        this.maxLife = maxLife;
    }

    public boolean update(float dt) {
        life -= dt;
        if (life <= 0.0f) {
            return false;
        }
        float progress = 1.0f - (life / maxLife);
        // Ease-out expansion
        float eased = 1.0f - (1.0f - progress) * (1.0f - progress);
        radius = 0.25f + (maxRadius - 0.25f) * eased;
        return true;
    }

    public float alpha() {
        return Math.max(0.0f, life / maxLife);
    }
}
