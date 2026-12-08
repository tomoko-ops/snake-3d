package snake3d.game;

import org.joml.Vector3f;

/**
 * 3D physical particle with gravity, floor bounce, rotation, and emissive glow.
 */
public class Particle {
    public final Vector3f pos = new Vector3f();
    public final Vector3f vel = new Vector3f();
    public final Vector3f color = new Vector3f();
    public float size;
    public float life;
    public float maxLife;
    public float rot;
    public float rotSpeed;
    public boolean ambient;

    public Particle(
            float x, float y, float z,
            float vx, float vy, float vz,
            float r, float g, float b,
            float size, float maxLife, float rotSpeed, boolean ambient) {
        this.pos.set(x, y, z);
        this.vel.set(vx, vy, vz);
        this.color.set(r, g, b);
        this.size = size;
        this.life = maxLife;
        this.maxLife = maxLife;
        this.rot = (float) (Math.random() * Math.PI * 2.0);
        this.rotSpeed = rotSpeed;
        this.ambient = ambient;
    }

    public boolean update(float dt) {
        life -= dt;
        if (life <= 0.0f) {
            return false;
        }
        if (!ambient) {
            vel.y -= 14.5f * dt;
        }
        pos.fma(dt, vel);
        rot += rotSpeed * dt;

        if (!ambient) {
            float floorY = size * 0.5f + 0.02f;
            if (pos.y < floorY) {
                pos.y = floorY;
                vel.y = Math.abs(vel.y) * 0.48f;
                vel.x *= 0.80f;
                vel.z *= 0.80f;
            }
        }
        return true;
    }

    public float alpha() {
        float t = Math.max(0.0f, Math.min(1.0f, life / maxLife));
        if (ambient) {
            // Smooth fade-in and fade-out for ambient motes
            return (float) Math.sin(t * Math.PI);
        }
        return t;
    }
}
