package snake3d;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import snake3d.audio.SoundEngine;
import snake3d.game.Direction;
import snake3d.game.GameEngine;
import snake3d.game.GameState;
import snake3d.game.MapTheme;
import snake3d.game.SnakeSkin;
import snake3d.graphics.Renderer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_1;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_2;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_3;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_4;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_5;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_C;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_G;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_K;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_M;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_P;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_R;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_S;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_T;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_UP;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;
import static org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_PLATFORM_WAYLAND;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_REPEAT;
import static org.lwjgl.glfw.GLFW.GLFW_RESIZABLE;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDefaultWindowHints;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwGetCursorPos;
import static org.lwjgl.glfw.GLFW.glfwGetFramebufferSize;
import static org.lwjgl.glfw.GLFW.glfwGetPlatform;
import static org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor;
import static org.lwjgl.glfw.GLFW.glfwGetTime;
import static org.lwjgl.glfw.GLFW.glfwGetVideoMode;
import static org.lwjgl.glfw.GLFW.glfwGetWindowSize;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwPollEvents;
import static org.lwjgl.glfw.GLFW.glfwSetErrorCallback;
import static org.lwjgl.glfw.GLFW.glfwSetFramebufferSizeCallback;
import static org.lwjgl.glfw.GLFW.glfwSetKeyCallback;
import static org.lwjgl.glfw.GLFW.glfwSetMouseButtonCallback;
import static org.lwjgl.glfw.GLFW.glfwSetWindowPos;
import static org.lwjgl.glfw.GLFW.glfwSetWindowShouldClose;
import static org.lwjgl.glfw.GLFW.glfwShowWindow;
import static org.lwjgl.glfw.GLFW.glfwSwapBuffers;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.glfw.GLFW.glfwWindowShouldClose;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glReadPixels;

/**
 * Application entry point managing GLFW window, OpenGL 3.3 Core context, input loop, and optional screenshot capture.
 */
public class Main {
    private static final int INITIAL_WIDTH = 1280;
    private static final int INITIAL_HEIGHT = 800;

    public static void main(String[] args) {
        String screenshotPath = null;
        MapTheme cliMap = null;
        SnakeSkin cliSkin = null;
        boolean cliMenu = false;
        for (int i = 0; i < args.length; i++) {
            if ("--screenshot".equals(args[i]) && i + 1 < args.length) {
                screenshotPath = args[++i];
            } else if ("--map".equals(args[i]) && i + 1 < args.length) {
                cliMap = MapTheme.valueOf(args[++i].toUpperCase(Locale.ROOT));
            } else if ("--skin".equals(args[i]) && i + 1 < args.length) {
                cliSkin = SnakeSkin.valueOf(args[++i].toUpperCase(Locale.ROOT));
            } else if ("--menu".equals(args[i])) {
                cliMenu = true;
            }
        }

        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) {
            throw new IllegalStateException("Failed to initialize GLFW");
        }

        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);

        long window = glfwCreateWindow(INITIAL_WIDTH, INITIAL_HEIGHT, "3D Змейка", MemoryUtil.NULL, MemoryUtil.NULL);
        if (window == MemoryUtil.NULL) {
            glfwTerminate();
            throw new IllegalStateException("Failed to create GLFW window (OpenGL 3.3 Core)");
        }

        // Center window on X11/Windows/macOS; Wayland forbids programmatic window positioning
        if (glfwGetPlatform() != GLFW_PLATFORM_WAYLAND) {
            GLFWVidMode vidMode = glfwGetVideoMode(glfwGetPrimaryMonitor());
            if (vidMode != null) {
                glfwSetWindowPos(
                        window,
                        (vidMode.width() - INITIAL_WIDTH) / 2,
                        (vidMode.height() - INITIAL_HEIGHT) / 2
                );
            }
        }

        glfwMakeContextCurrent(window);
        glfwSwapInterval(1);
        GL.createCapabilities();

        int fbWidth;
        int fbHeight;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer pw = stack.mallocInt(1);
            IntBuffer ph = stack.mallocInt(1);
            glfwGetFramebufferSize(window, pw, ph);
            fbWidth = Math.max(1, pw.get(0));
            fbHeight = Math.max(1, ph.get(0));
        }

        try (SoundEngine sound = new SoundEngine();
             Renderer renderer = new Renderer(fbWidth, fbHeight)) {

            GameEngine game = new GameEngine(sound);

            if (screenshotPath != null) {
                runScreenshotMode(window, game, renderer, fbWidth, fbHeight, screenshotPath, cliMap, cliSkin, cliMenu);
                return;
            }

            glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
                if (w > 0 && h > 0) {
                    renderer.resize(w, h);
                }
            });

            glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
                if (action != GLFW_PRESS && action != GLFW_REPEAT) {
                    return;
                }
                handleKey(win, game, key, action == GLFW_PRESS, mods);
            });

            glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
                if (button == GLFW_MOUSE_BUTTON_LEFT && action == GLFW_PRESS) {
                    try (MemoryStack stack = MemoryStack.stackPush()) {
                        DoubleBuffer mx = stack.mallocDouble(1);
                        DoubleBuffer my = stack.mallocDouble(1);
                        IntBuffer ww = stack.mallocInt(1);
                        IntBuffer wh = stack.mallocInt(1);
                        glfwGetCursorPos(win, mx, my);
                        glfwGetWindowSize(win, ww, wh);
                        renderer.handleClick(game, mx.get(0), my.get(0), ww.get(0), wh.get(0));
                    }
                }
            });

            glfwShowWindow(window);

            double lastTime = glfwGetTime();
            while (!glfwWindowShouldClose(window)) {
                double now = glfwGetTime();
                float dt = (float) (now - lastTime);
                lastTime = now;

                glfwPollEvents();
                game.update(dt);
                renderer.render(game, dt);
                glfwSwapBuffers(window);
            }
        } finally {
            glfwFreeCallbacks(window);
            glfwDestroyWindow(window);
            glfwTerminate();
            GLFWErrorCallback prev = glfwSetErrorCallback(null);
            if (prev != null) {
                prev.free();
            }
        }
    }

    private static void handleKey(long window, GameEngine game, int key, boolean freshPress, int mods) {
        if (key == GLFW_KEY_ESCAPE && freshPress) {
            if (game.getState() == GameState.PLAYING || game.getState() == GameState.PAUSED) {
                game.resetBoard(GameState.MENU);
            } else {
                glfwSetWindowShouldClose(window, true);
            }
            return;
        }

        boolean shift = (mods & GLFW_MOD_SHIFT) != 0;
        switch (key) {
            case GLFW_KEY_W, GLFW_KEY_UP -> game.queueDirection(Direction.UP);
            case GLFW_KEY_S, GLFW_KEY_DOWN -> game.queueDirection(Direction.DOWN);
            case GLFW_KEY_A, GLFW_KEY_LEFT -> game.queueDirection(Direction.LEFT);
            case GLFW_KEY_D, GLFW_KEY_RIGHT -> game.queueDirection(Direction.RIGHT);
            case GLFW_KEY_SPACE, GLFW_KEY_ENTER -> {
                if (freshPress) {
                    if (game.getState() == GameState.MENU || game.getState() == GameState.GAME_OVER) {
                        game.startGame();
                    } else if (game.getState() == GameState.PAUSED) {
                        game.togglePause();
                    }
                }
            }
            case GLFW_KEY_P -> {
                if (freshPress) game.togglePause();
            }
            case GLFW_KEY_C -> {
                if (freshPress) game.toggleCameraAngle();
            }
            case GLFW_KEY_G -> {
                if (freshPress) game.toggleWrapWalls();
            }
            case GLFW_KEY_T -> {
                if (freshPress) {
                    if (shift) game.prevMap();
                    else game.nextMap();
                }
            }
            case GLFW_KEY_K -> {
                if (freshPress) {
                    if (shift) game.prevSkin();
                    else game.nextSkin();
                }
            }
            case GLFW_KEY_1, GLFW_KEY_2, GLFW_KEY_3, GLFW_KEY_4, GLFW_KEY_5 -> {
                if (freshPress && (game.getState() == GameState.MENU || game.getState() == GameState.PAUSED)) {
                    int idx = key - GLFW_KEY_1;
                    MapTheme[] themes = MapTheme.values();
                    if (idx >= 0 && idx < themes.length) {
                        game.setMapTheme(themes[idx]);
                    }
                }
            }
            case GLFW_KEY_M -> {
                if (freshPress) {
                    game.toggleMute();
                }
            }
            case GLFW_KEY_R -> {
                if (freshPress && game.getState() != GameState.MENU) {
                    game.startGame();
                }
            }
            default -> {
            }
        }
    }

    private static void runScreenshotMode(
            long window, GameEngine game, Renderer renderer, int width, int height,
            String outputPath, MapTheme cliMap, SnakeSkin cliSkin, boolean cliMenu) {
        MapTheme map = cliMap != null ? cliMap : game.getMapTheme();
        SnakeSkin skin = cliSkin != null ? cliSkin : game.getSnakeSkin();
        if (cliMenu) {
            game.setMapTheme(map);
            game.setSnakeSkin(skin);
            game.resetBoard(GameState.MENU);
        } else {
            game.setupShowcaseState(map, skin);
        }
        float dt = 1.0f / 60.0f;
        // Step a short window (< 1 tick) so particles, tongue, and shockwave are active right before the apple
        for (int i = 0; i < 6; i++) {
            game.update(dt);
        }
        renderer.render(game, dt);
        glfwSwapBuffers(window);

        ByteBuffer pixels = MemoryUtil.memAlloc(width * height * 4);
        try {
            glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < height; y++) {
                int flippedY = height - 1 - y;
                for (int x = 0; x < width; x++) {
                    int idx = (y * width + x) * 4;
                    int r = pixels.get(idx) & 0xFF;
                    int g = pixels.get(idx + 1) & 0xFF;
                    int b = pixels.get(idx + 2) & 0xFF;
                    int a = pixels.get(idx + 3) & 0xFF;
                    int argb = (a << 24) | (r << 16) | (g << 8) | b;
                    img.setRGB(x, flippedY, argb);
                }
            }

            Path out = Paths.get(outputPath);
            if (out.getParent() != null) {
                Files.createDirectories(out.getParent());
            }
            ImageIO.write(img, "PNG", out.toFile());
            System.out.println("Saved screenshot to " + out.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException("Failed to write screenshot", e);
        } finally {
            MemoryUtil.memFree(pixels);
        }
    }
}
