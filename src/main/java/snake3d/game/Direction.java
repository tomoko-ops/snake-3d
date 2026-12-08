package snake3d.game;

/**
 * Cardinal movement directions on the XZ game grid.
 */
public enum Direction {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    public final int dx;
    public final int dz;

    Direction(int dx, int dz) {
        this.dx = dx;
        this.dz = dz;
    }

    public boolean isOpposite(Direction other) {
        return other != null && this.dx + other.dx == 0 && this.dz + other.dz == 0;
    }

    /**
     * Yaw angle (radians around +Y) matching a forward direction starting from +Z.
     */
    public float yawRadians() {
        return switch (this) {
            case DOWN -> 0.0f;
            case RIGHT -> (float) (Math.PI * 0.5);
            case UP -> (float) Math.PI;
            case LEFT -> (float) (-Math.PI * 0.5);
        };
    }
}
