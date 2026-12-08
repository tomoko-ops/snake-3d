package snake3d.graphics;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2i;
import org.joml.Vector3f;
import snake3d.game.GameEngine;
import snake3d.game.GameState;
import snake3d.game.MapTheme;
import snake3d.game.Particle;
import snake3d.game.Shockwave;
import snake3d.game.SnakeSkin;

import java.nio.ByteBuffer;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_COMPONENT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_NONE;
import static org.lwjgl.opengl.GL11.GL_ONE;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_BORDER_COLOR;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glClearColor;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glDepthMask;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glDrawBuffer;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glGetInteger;
import static org.lwjgl.opengl.GL11.glReadBuffer;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameterfv;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL13.GL_CLAMP_TO_BORDER;
import static org.lwjgl.opengl.GL13.GL_MULTISAMPLE;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.GL_TEXTURE1;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL14.GL_DEPTH_COMPONENT24;
import static org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0;
import static org.lwjgl.opengl.GL30.GL_DEPTH_ATTACHMENT;
import static org.lwjgl.opengl.GL30.GL_DEPTH_STENCIL_ATTACHMENT;
import static org.lwjgl.opengl.GL30.GL_DEPTH24_STENCIL8;
import static org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_COMPLETE;
import static org.lwjgl.opengl.GL30.GL_MAX_SAMPLES;
import static org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_RENDERBUFFER;
import static org.lwjgl.opengl.GL30.GL_RGBA16F;
import static org.lwjgl.opengl.GL30.glBindFramebuffer;
import static org.lwjgl.opengl.GL30.glBindRenderbuffer;
import static org.lwjgl.opengl.GL30.glBlitFramebuffer;
import static org.lwjgl.opengl.GL30.glCheckFramebufferStatus;
import static org.lwjgl.opengl.GL30.glDeleteFramebuffers;
import static org.lwjgl.opengl.GL30.glDeleteRenderbuffers;
import static org.lwjgl.opengl.GL30.glFramebufferRenderbuffer;
import static org.lwjgl.opengl.GL30.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL30.glGenFramebuffers;
import static org.lwjgl.opengl.GL30.glGenRenderbuffers;
import static org.lwjgl.opengl.GL30.glRenderbufferStorageMultisample;

/**
 * High-quality 3D OpenGL 3.3 Core renderer with 2048x2048 PCF shadow mapping,
 * Cook-Torrance PBR lighting, 4 dynamic point lights, MSAA HDR FBO, and separable Gaussian bloom.
 */
public class Renderer implements AutoCloseable {
    private static final int SHADOW_SIZE = 2048;
    private static final Vector3f LIGHT_DIR = new Vector3f(0.45f, 1.0f, 0.38f).normalize();

    private int width;
    private int height;

    // Shaders
    private final ShaderProgram shadowShader;
    private final ShaderProgram sceneShader;
    private final ShaderProgram brightShader;
    private final ShaderProgram blurShader;
    private final ShaderProgram compositeShader;
    private final ShaderProgram hudShader;

    // Procedural meshes
    private final Mesh tileMesh;
    private final Mesh pedestalMesh;
    private final Mesh wallHMesh;
    private final Mesh wallVMesh;
    private final Mesh trimHMesh;
    private final Mesh trimVMesh;
    private final Mesh pylonMesh;
    private final Mesh sphereMesh;
    private final Mesh cylinderMesh;
    private final Mesh snakeHeadMesh;
    private final Mesh crystalMesh;
    private final Mesh torusMesh;
    private final Mesh shockwaveRingMesh;
    private final Mesh coneMesh;
    private final Mesh pyramidMesh;
    private final Mesh unitBoxMesh;
    private final Mesh quadMesh;

    // Shadow map FBO
    private int shadowFbo;
    private int shadowDepthTex;

    // MSAA HDR FBO & resolved texture FBO
    private int msaaSamples;
    private int msaaFbo;
    private int msaaColorRbo;
    private int msaaDepthRbo;
    private int hdrFbo;
    private int hdrColorTex;

    // Bloom FBOs (half-res)
    private int bloomBrightFbo;
    private int bloomBrightTex;
    private final int[] pingPongFbo = new int[2];
    private final int[] pingPongTex = new int[2];

    // HUD renderer
    private final HudRenderer hudRenderer;

    // Reusable matrices and vectors (avoid per-frame allocation)
    private final Matrix4f lightProj = new Matrix4f();
    private final Matrix4f lightView = new Matrix4f();
    private final Matrix4f lightSpaceMatrix = new Matrix4f();
    private final Matrix4f projMatrix = new Matrix4f();
    private final Matrix4f viewMatrix = new Matrix4f();
    private final Matrix4f viewProjMatrix = new Matrix4f();
    private final Matrix4f modelMatrix = new Matrix4f();
    private final Quaternionf tempQuat = new Quaternionf();

    private final Vector3f camPos = new Vector3f();
    private final Vector3f camTarget = new Vector3f();
    private final Vector3f[] segPosCache = new Vector3f[GameEngine.GRID_SIZE * GameEngine.GRID_SIZE + 8];
    private float visualHeadYaw = (float) (Math.PI * 0.5);

    private final Vector3f[] pointPos = new Vector3f[4];
    private final Vector3f[] pointColor = new Vector3f[4];
    private final float[] pointIntensity = new float[4];

    public Renderer(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);

        for (int i = 0; i < segPosCache.length; i++) {
            segPosCache[i] = new Vector3f();
        }
        for (int i = 0; i < 4; i++) {
            pointPos[i] = new Vector3f();
            pointColor[i] = new Vector3f();
        }

        // Compile shaders
        shadowShader = new ShaderProgram(Shaders.SHADOW_VERT, Shaders.SHADOW_FRAG);
        sceneShader = new ShaderProgram(Shaders.SCENE_VERT, Shaders.SCENE_FRAG);
        brightShader = new ShaderProgram(Shaders.QUAD_VERT, Shaders.BRIGHT_PASS_FRAG);
        blurShader = new ShaderProgram(Shaders.QUAD_VERT, Shaders.BLUR_FRAG);
        compositeShader = new ShaderProgram(Shaders.QUAD_VERT, Shaders.COMPOSITE_FRAG);
        hudShader = new ShaderProgram(Shaders.HUD_VERT, Shaders.HUD_FRAG);

        // Build procedural meshes
        tileMesh = MeshBuilder.createBeveledBox(0.955f, 0.24f, 0.955f, 0.045f);
        pedestalMesh = MeshBuilder.createBeveledBox(22.2f, 0.72f, 22.2f, 0.16f);
        wallHMesh = MeshBuilder.createBeveledBox(20.9f, 0.62f, 0.52f, 0.09f);
        wallVMesh = MeshBuilder.createBeveledBox(0.52f, 0.62f, 20.9f, 0.09f);
        trimHMesh = MeshBuilder.createBeveledBox(19.6f, 0.09f, 0.14f, 0.025f);
        trimVMesh = MeshBuilder.createBeveledBox(0.14f, 0.09f, 19.6f, 0.025f);
        pylonMesh = MeshBuilder.createBeveledBox(0.88f, 0.96f, 0.88f, 0.12f);
        sphereMesh = MeshBuilder.createSphere(20, 28);
        cylinderMesh = MeshBuilder.createCylinder(24);
        snakeHeadMesh = MeshBuilder.createSnakeHead();
        crystalMesh = MeshBuilder.createFacetedCrystal();
        torusMesh = MeshBuilder.createTorus(1.0f, 0.055f, 40, 14);
        shockwaveRingMesh = MeshBuilder.createTorus(1.0f, 0.022f, 48, 12);
        coneMesh = MeshBuilder.createCone(20);
        pyramidMesh = MeshBuilder.createPyramid();
        unitBoxMesh = MeshBuilder.createBeveledBox(1.0f, 1.0f, 1.0f, 0.06f);
        quadMesh = MeshBuilder.createFullscreenQuad();

        hudRenderer = new HudRenderer();

        createShadowMapFbo();
        createRenderFbos();
    }

    private void createShadowMapFbo() {
        shadowFbo = glGenFramebuffers();
        shadowDepthTex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, shadowDepthTex);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, SHADOW_SIZE, SHADOW_SIZE, 0,
                GL_DEPTH_COMPONENT, GL_FLOAT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_BORDER);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_BORDER);
        glTexParameterfv(GL_TEXTURE_2D, GL_TEXTURE_BORDER_COLOR, new float[]{1.0f, 1.0f, 1.0f, 1.0f});

        glBindFramebuffer(GL_FRAMEBUFFER, shadowFbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, shadowDepthTex, 0);
        glDrawBuffer(GL_NONE);
        glReadBuffer(GL_NONE);
        verifyFramebuffer("Shadow FBO");
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    private void createRenderFbos() {
        int maxSamples = glGetInteger(GL_MAX_SAMPLES);
        msaaSamples = Math.min(4, Math.max(1, maxSamples));

        // 1. MSAA HDR FBO
        msaaFbo = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, msaaFbo);

        msaaColorRbo = glGenRenderbuffers();
        glBindRenderbuffer(GL_RENDERBUFFER, msaaColorRbo);
        glRenderbufferStorageMultisample(GL_RENDERBUFFER, msaaSamples, GL_RGBA16F, width, height);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_RENDERBUFFER, msaaColorRbo);

        msaaDepthRbo = glGenRenderbuffers();
        glBindRenderbuffer(GL_RENDERBUFFER, msaaDepthRbo);
        glRenderbufferStorageMultisample(GL_RENDERBUFFER, msaaSamples, GL_DEPTH24_STENCIL8, width, height);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, msaaDepthRbo);
        verifyFramebuffer("MSAA HDR FBO");

        // 2. Resolved HDR texture FBO
        hdrFbo = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, hdrFbo);
        hdrColorTex = createHdrTexture(width, height);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, hdrColorTex, 0);
        verifyFramebuffer("Resolved HDR FBO");

        // 3. Half-res Bloom FBOs
        int bw = Math.max(1, width / 2);
        int bh = Math.max(1, height / 2);

        bloomBrightFbo = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, bloomBrightFbo);
        bloomBrightTex = createHdrTexture(bw, bh);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, bloomBrightTex, 0);
        verifyFramebuffer("Bloom Bright FBO");

        for (int i = 0; i < 2; i++) {
            pingPongFbo[i] = glGenFramebuffers();
            glBindFramebuffer(GL_FRAMEBUFFER, pingPongFbo[i]);
            pingPongTex[i] = createHdrTexture(bw, bh);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, pingPongTex[i], 0);
            verifyFramebuffer("Bloom PingPong FBO " + i);
        }

        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    private int createHdrTexture(int w, int h) {
        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, w, h, 0, GL_RGBA, GL_FLOAT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        return tex;
    }

    private void verifyFramebuffer(String name) {
        int status = glCheckFramebufferStatus(GL_FRAMEBUFFER);
        if (status != GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException(name + " incomplete, status=0x" + Integer.toHexString(status));
        }
    }

    public void resize(int newWidth, int newHeight) {
        if (newWidth <= 0 || newHeight <= 0 || (newWidth == width && newHeight == height)) {
            return;
        }
        width = newWidth;
        height = newHeight;
        deleteRenderFbos();
        createRenderFbos();
    }

    private void deleteRenderFbos() {
        glDeleteFramebuffers(msaaFbo);
        glDeleteRenderbuffers(msaaColorRbo);
        glDeleteRenderbuffers(msaaDepthRbo);
        glDeleteFramebuffers(hdrFbo);
        glDeleteTextures(hdrColorTex);
        glDeleteFramebuffers(bloomBrightFbo);
        glDeleteTextures(bloomBrightTex);
        for (int i = 0; i < 2; i++) {
            glDeleteFramebuffers(pingPongFbo[i]);
            glDeleteTextures(pingPongTex[i]);
        }
    }

    public void render(GameEngine game, float dt) {
        float time = game.getElapsedTime();

        // Cache interpolated segment positions for this frame
        int segCount = game.getSegmentCount();
        for (int i = 0; i < segCount; i++) {
            game.getInterpolatedSegment(i, segPosCache[i]);
        }

        // Smooth visual head yaw toward logical direction
        float targetYaw = game.getDirection().yawRadians();
        if (game.getState() == GameState.MENU) {
            visualHeadYaw = targetYaw;
        } else {
            float diff = wrapAngle(targetYaw - visualHeadYaw);
            visualHeadYaw = wrapAngle(visualHeadYaw + diff * Math.min(1.0f, dt * 18.0f));
        }

        updateCamera(game, time);
        updatePointLights(game, time);
        updateLightSpaceMatrix();

        // 1. Shadow Pass
        glEnable(GL_DEPTH_TEST);
        glEnable(GL_CULL_FACE);
        glDisable(GL_BLEND);

        glViewport(0, 0, SHADOW_SIZE, SHADOW_SIZE);
        glBindFramebuffer(GL_FRAMEBUFFER, shadowFbo);
        glClear(GL_DEPTH_BUFFER_BIT);
        renderShadowGeometry(game, segCount, time);

        // 2. Main Scene Pass into MSAA HDR FBO
        MapTheme map = game.getMapTheme();
        glViewport(0, 0, width, height);
        glBindFramebuffer(GL_FRAMEBUFFER, msaaFbo);
        glEnable(GL_MULTISAMPLE);
        glClearColor(map.clearColor.x, map.clearColor.y, map.clearColor.z, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        renderSceneGeometry(game, segCount, time);

        // 3. Resolve MSAA -> HDR texture
        glBindFramebuffer(GL_READ_FRAMEBUFFER, msaaFbo);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER, hdrFbo);
        glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL_COLOR_BUFFER_BIT, GL_NEAREST);

        // 4. Bloom Bright-Pass + Separable Gaussian Blur
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);
        int bw = Math.max(1, width / 2);
        int bh = Math.max(1, height / 2);
        glViewport(0, 0, bw, bh);

        glBindFramebuffer(GL_FRAMEBUFFER, bloomBrightFbo);
        brightShader.bind();
        brightShader.setInt("uSceneTex", 0);
        brightShader.setFloat("uThreshold", 1.05f);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, hdrColorTex);
        quadMesh.render();

        blurShader.bind();
        blurShader.setInt("uImage", 0);
        boolean horizontal = true;
        int srcTex = bloomBrightTex;
        for (int pass = 0; pass < 6; pass++) {
            int targetIdx = horizontal ? 0 : 1;
            glBindFramebuffer(GL_FRAMEBUFFER, pingPongFbo[targetIdx]);
            blurShader.setInt("uHorizontal", horizontal ? 1 : 0);
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D, srcTex);
            quadMesh.render();
            srcTex = pingPongTex[targetIdx];
            horizontal = !horizontal;
        }

        // 5. Final Tone-Mapped Composite Pass to Screen
        glViewport(0, 0, width, height);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glClear(GL_COLOR_BUFFER_BIT);

        compositeShader.bind();
        compositeShader.setInt("uSceneTex", 0);
        compositeShader.setInt("uBloomTex", 1);
        compositeShader.setFloat("uBloomStrength", 0.52f);
        compositeShader.setFloat("uExposure", 1.08f);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, hdrColorTex);
        glActiveTexture(GL_TEXTURE1);
        glBindTexture(GL_TEXTURE_2D, srcTex);
        quadMesh.render();

        // 6. Russian Glassmorphic HUD Overlay
        hudRenderer.render(game, width, height, hudShader, quadMesh);

        Mesh.unbind();
        ShaderProgram.unbind();
    }

    private void updateCamera(GameEngine game, float time) {
        float blend = game.getCameraBlend();

        // High Top-Down default -> Angled 3D Top-Down (entire 20x20 arena + pylons cleanly framed between HUD bars)
        float posY = 35.6f + (26.5f - 35.6f) * blend;
        float posZ = 10.8f + (18.8f - 10.8f) * blend;
        float tgtY = -0.3f + (-0.4f - (-0.3f)) * blend;
        float tgtZ = 0.35f + (0.5f - 0.35f) * blend;

        float biasX = 0.0f;
        float biasZ = 0.0f;
        if (game.getState() == GameState.MENU) {
            biasX = (float) Math.sin(time * 0.45) * 0.55f;
            biasZ = (float) Math.cos(time * 0.35) * 0.35f;
        } else if (game.getSegmentCount() > 0) {
            Vector3f head = segPosCache[0];
            biasX = head.x * 0.058f;
            biasZ = head.z * 0.058f;
        }

        float shake = game.getCameraShake();
        float sx = shake > 0.0f ? (float) Math.sin(time * 62.0) * shake * 0.36f : 0.0f;
        float sy = shake > 0.0f ? (float) Math.cos(time * 54.0) * shake * 0.25f : 0.0f;

        camPos.set(biasX + sx, posY + sy, posZ + biasZ * 0.45f);
        camTarget.set(biasX * 0.7f, tgtY, tgtZ + biasZ * 0.7f);

        float aspect = (float) width / (float) height;
        projMatrix.setPerspective((float) Math.toRadians(38.0), aspect, 0.5f, 120.0f);
        viewMatrix.setLookAt(camPos, camTarget, new Vector3f(0.0f, 1.0f, 0.0f));
        viewProjMatrix.set(projMatrix).mul(viewMatrix);
    }

    private void updatePointLights(GameEngine game, float time) {
        // Light 0: Ruby Energy Apple
        Vector2i food = game.getFood();
        float fx = GameEngine.gridToWorldX(food.x);
        float fz = GameEngine.gridToWorldZ(food.y);
        float bob = (float) Math.sin(time * 3.4) * 0.08f;
        pointPos[0].set(fx, 0.65f + bob, fz);
        pointColor[0].set(1.0f, 0.25f, 0.20f);
        pointIntensity[0] = 3.2f;

        // Light 1: Golden Bonus Crystal
        if (game.isBonusActive()) {
            Vector2i bonus = game.getBonusFood();
            pointPos[1].set(GameEngine.gridToWorldX(bonus.x), 0.78f, GameEngine.gridToWorldZ(bonus.y));
            pointColor[1].set(1.0f, 0.80f, 0.24f);
            pointIntensity[1] = 4.4f;
        } else {
            pointIntensity[1] = 0.0f;
        }

        // Light 2: Snake head bioluminescent aura matching active skin
        if (game.getSegmentCount() > 0) {
            Vector3f head = segPosCache[0];
            pointPos[2].set(head.x, 0.68f, head.z);
            pointColor[2].set(game.getSnakeSkin().headGlowColor);
            pointIntensity[2] = 1.65f;
        } else {
            pointIntensity[2] = 0.0f;
        }

        // Light 3: Transient pickup/collision burst light
        pointPos[3].set(game.getBurstLightPos());
        pointColor[3].set(game.getBurstLightColor());
        pointIntensity[3] = game.getBurstLightIntensity();
    }

    private void updateLightSpaceMatrix() {
        lightProj.setOrtho(-15.5f, 15.5f, -15.5f, 15.5f, 1.0f, 45.0f);
        Vector3f lightEye = new Vector3f(LIGHT_DIR).mul(22.0f);
        lightView.setLookAt(lightEye, new Vector3f(0.0f, 0.0f, 0.0f), new Vector3f(0.0f, 1.0f, 0.0f));
        lightSpaceMatrix.set(lightProj).mul(lightView);
    }

    private void renderShadowGeometry(GameEngine game, int segCount, float time) {
        shadowShader.bind();
        shadowShader.setMat4("uLightSpaceMatrix", lightSpaceMatrix);

        // Perimeter walls & corner pylons cast shadows onto the board
        drawWallTransforms(true, game, time);

        // Interior biome obstacles & exterior diorama scenery
        drawBiomeObstacles(game, time, true);
        drawBiomeScenery(game.getMapTheme(), time, true);

        // Snake segments & head
        drawSnakeGeometry(game, segCount, time, true);

        // Foods
        drawFoodGeometry(game, time, true);
    }

    private void renderSceneGeometry(GameEngine game, int segCount, float time) {
        MapTheme map = game.getMapTheme();

        sceneShader.bind();
        sceneShader.setMat4("uViewProj", viewProjMatrix);
        sceneShader.setMat4("uLightSpaceMatrix", lightSpaceMatrix);
        sceneShader.setVec3("uCamPos", camPos);
        sceneShader.setVec3("uLightDir", LIGHT_DIR);
        sceneShader.setVec3("uLightColor", map.lightColor);
        sceneShader.setVec3("uAmbientSky", map.ambientSky);
        sceneShader.setVec3("uAmbientGround", map.ambientGround);
        sceneShader.setVec3("uRimColor", map.rimColor);
        sceneShader.setVec3("uTileTrimColor", map.tileTrimColor);
        sceneShader.setFloat("uTileTrimStrength", map.tileTrimStrength);

        for (int i = 0; i < 4; i++) {
            sceneShader.setVec3("uPointPos[" + i + "]", pointPos[i]);
            sceneShader.setVec3("uPointColor[" + i + "]", pointColor[i]);
            sceneShader.setFloat("uPointIntensity[" + i + "]", pointIntensity[i]);
        }

        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, shadowDepthTex);
        sceneShader.setInt("uShadowMap", 0);

        // Arena pedestal & 20x20 beveled tiles
        drawArena(game, time);

        // Perimeter walls & corner pylons
        drawWallTransforms(false, game, time);

        // Surrounding biome 3D diorama & interior biome obstacles
        drawBiomeScenery(map, time, false);
        drawBiomeObstacles(game, time, false);

        // Snake
        drawSnakeGeometry(game, segCount, time, false);

        // Food & Golden Bonus Crystal
        drawFoodGeometry(game, time, false);

        // Transparent/additive shockwaves & 3D particles
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE);
        glDepthMask(false);
        drawShockwaves(game.getShockwaves());
        drawParticles(game.getParticles());
        glDepthMask(true);
        glDisable(GL_BLEND);
    }

    private void drawArena(GameEngine game, float time) {
        MapTheme map = game.getMapTheme();
        boolean wrap = game.isWrapWalls();

        // Floating biome pedestal beneath the board
        modelMatrix.identity().translate(0.0f, -0.46f, 0.0f);
        setMaterial(map.pedestalColor.x, map.pedestalColor.y, map.pedestalColor.z, 0.52f, 0.22f,
                0, 0, 0, 0.0f, 1.0f, 0);
        sceneShader.setMat4("uModel", modelMatrix);
        pedestalMesh.render();

        // Subtle outer glowing rim accent beneath pedestal
        float rimR = wrap ? 0.68f : map.wallTrimColor.x;
        float rimG = wrap ? 0.25f : map.wallTrimColor.y;
        float rimB = wrap ? 0.95f : map.wallTrimColor.z;
        modelMatrix.identity().translate(0.0f, -0.82f, 0.0f).scale(1.015f, 0.16f, 1.015f);
        setMaterial(0.05f, 0.08f, 0.12f, 0.4f, 0.2f, rimR, rimG, rimB, 0.72f, 1.0f, 0);
        sceneShader.setMat4("uModel", modelMatrix);
        pedestalMesh.render();

        // 20x20 beveled alternating themed tiles
        for (int gx = 0; gx < GameEngine.GRID_SIZE; gx++) {
            for (int gz = 0; gz < GameEngine.GRID_SIZE; gz++) {
                float wx = GameEngine.gridToWorldX(gx);
                float wz = GameEngine.gridToWorldZ(gz);
                boolean alt = ((gx + gz) & 1) == 0;
                Vector3f tc = alt ? map.tileColorA : map.tileColorB;
                float rough = alt ? map.tileRoughnessA : map.tileRoughnessB;

                modelMatrix.identity().translate(wx, -0.11f, wz);
                setMaterial(tc.x, tc.y, tc.z, rough, 0.14f, 0, 0, 0, 0.0f, 1.0f, 1);
                sceneShader.setMat4("uModel", modelMatrix);
                tileMesh.render();
            }
        }
    }

    private void drawWallTransforms(boolean shadowOnly, GameEngine game, float time) {
        MapTheme map = game.getMapTheme();
        boolean wrapWalls = game.isWrapWalls();
        float trimR = wrapWalls ? 0.76f : map.wallTrimColor.x;
        float trimG = wrapWalls ? 0.30f : map.wallTrimColor.y;
        float trimB = wrapWalls ? 1.00f : map.wallTrimColor.z;
        float trimPulse = 1.25f + 0.22f * (float) Math.sin(time * 2.4);

        // North & South walls
        float[] zSides = {-10.35f, 10.35f};
        for (float z : zSides) {
            modelMatrix.identity().translate(0.0f, 0.24f, z);
            submitModel(shadowOnly, map.wallColor.x, map.wallColor.y, map.wallColor.z, 0.38f, 0.40f,
                    0, 0, 0, 0.0f);
            wallHMesh.render();

            if (!shadowOnly) {
                modelMatrix.identity().translate(0.0f, 0.56f, z);
                submitModel(false, trimR * 0.35f, trimG * 0.35f, trimB * 0.35f, 0.2f, 0.2f,
                        trimR, trimG, trimB, trimPulse);
                trimHMesh.render();
            }
        }

        // West & East walls
        float[] xSides = {-10.35f, 10.35f};
        for (float x : xSides) {
            modelMatrix.identity().translate(x, 0.24f, 0.0f);
            submitModel(shadowOnly, map.wallColor.x, map.wallColor.y, map.wallColor.z, 0.38f, 0.40f,
                    0, 0, 0, 0.0f);
            wallVMesh.render();

            if (!shadowOnly) {
                modelMatrix.identity().translate(x, 0.56f, 0.0f);
                submitModel(false, trimR * 0.35f, trimG * 0.35f, trimB * 0.35f, 0.2f, 0.2f,
                        trimR, trimG, trimB, trimPulse);
                trimVMesh.render();
            }
        }

        // 4 biome-themed corner pylons
        for (float x : xSides) {
            for (float z : zSides) {
                modelMatrix.identity().translate(x, 0.42f, z);
                submitModel(shadowOnly, map.wallColor.x * 1.1f, map.wallColor.y * 1.1f, map.wallColor.z * 1.1f,
                        0.32f, 0.48f, 0, 0, 0, 0.0f);
                pylonMesh.render();

                switch (map) {
                    case NEON -> {
                        if (!shadowOnly) {
                            modelMatrix.identity().translate(x, 1.06f, z).rotateY(time * 0.9f).scale(0.24f, 0.24f, 0.24f);
                            submitModel(false, trimR, trimG, trimB, 0.15f, 0.2f, trimR, trimG, trimB, 1.8f);
                            crystalMesh.render();
                        }
                    }
                    case DESERT -> {
                        modelMatrix.identity().translate(x, 1.15f, z).scale(0.82f, 0.55f, 0.82f);
                        submitModel(shadowOnly, 0.62f, 0.44f, 0.22f, 0.55f, 0.15f, 0.95f, 0.62f, 0.16f, 0.35f);
                        pyramidMesh.render();
                    }
                    case FOREST -> {
                        modelMatrix.identity().translate(x, 1.04f, z).scale(0.20f, 0.32f, 0.20f);
                        submitModel(shadowOnly, 0.26f, 0.16f, 0.10f, 0.72f, 0.05f, 0, 0, 0, 0.0f);
                        cylinderMesh.render();
                        if (!shadowOnly) {
                            modelMatrix.identity().translate(x, 1.30f, z).scale(0.22f, 0.22f, 0.22f);
                            submitModel(false, 0.95f, 0.88f, 0.32f, 0.15f, 0.0f, 0.85f, 0.95f, 0.30f, 1.65f);
                            sphereMesh.render();
                        }
                    }
                    case CITY -> {
                        modelMatrix.identity().translate(x, 1.18f, z).scale(0.10f, 0.64f, 0.10f);
                        submitModel(shadowOnly, 0.16f, 0.18f, 0.24f, 0.28f, 0.75f, 0, 0, 0, 0.0f);
                        cylinderMesh.render();
                        if (!shadowOnly) {
                            float blink = 0.9f + 0.9f * (float) Math.max(0.0, Math.sin(time * 3.5 + x));
                            modelMatrix.identity().translate(x, 1.54f, z).scale(0.13f, 0.13f, 0.13f);
                            submitModel(false, 0.95f, 0.20f, 0.85f, 0.12f, 0.0f, 1.0f, 0.22f, 0.82f, blink);
                            sphereMesh.render();
                        }
                    }
                    case WINTER -> {
                        modelMatrix.identity().translate(x, 1.18f, z).rotateY(time * 0.4f).scale(0.32f, 0.42f, 0.32f);
                        submitModel(shadowOnly, 0.42f, 0.86f, 1.0f, 0.12f, 0.35f, 0.28f, 0.84f, 1.0f, 1.2f);
                        crystalMesh.render();
                    }
                }
            }
        }
    }

    private void drawBiomeScenery(MapTheme map, float time, boolean shadowOnly) {
        switch (map) {
            case NEON -> {
                if (shadowOnly) return;
                // Floating neon outer side accent bars
                float[] sides = {-12.6f, 12.6f};
                for (float sx : sides) {
                    for (int k = -1; k <= 1; k++) {
                        float hover = (float) Math.sin(time * 1.4 + k + sx) * 0.12f;
                        modelMatrix.identity().translate(sx, -0.25f + hover, k * 5.8f).scale(0.24f, 0.22f, 3.4f);
                        submitModel(false, 0.08f, 0.14f, 0.22f, 0.25f, 0.4f, 0.10f, 0.85f, 0.92f, 0.85f);
                        unitBoxMesh.render();
                    }
                }
            }
            case DESERT -> {
                // Surrounding desert sand floor & dunes
                if (!shadowOnly) {
                    modelMatrix.identity().translate(0.0f, -1.05f, 0.0f).scale(72.0f, 0.4f, 58.0f);
                    submitModel(false, 0.42f, 0.28f, 0.14f, 0.88f, 0.0f, 0, 0, 0, 0.0f);
                    unitBoxMesh.render();
                }

                // Pyramids framing left and right
                float[][] pyramids = {
                        {-14.8f, -6.4f, 4.2f, 3.2f},
                        {14.9f, -5.8f, 4.5f, 3.5f},
                        {-14.6f, 5.6f, 3.4f, 2.5f},
                        {14.6f, 6.2f, 3.8f, 2.8f}
                };
                for (float[] pyr : pyramids) {
                    modelMatrix.identity().translate(pyr[0], pyr[3] * 0.5f - 0.85f, pyr[1]).scale(pyr[2], pyr[3], pyr[2]);
                    submitModel(shadowOnly, 0.62f, 0.44f, 0.20f, 0.72f, 0.05f, 0, 0, 0, 0.0f);
                    pyramidMesh.render();
                }

                // 3D Cacti with arms
                float[][] cacti = {
                        {-12.7f, -2.0f, 1.0f},
                        {-13.4f, 1.8f, 0.85f},
                        {-12.6f, 8.6f, 0.9f},
                        {12.8f, -1.2f, 1.05f},
                        {13.5f, 2.6f, 0.82f},
                        {12.6f, -8.8f, 0.95f}
                };
                for (float[] c : cacti) {
                    drawCactus(c[0], -0.85f, c[1], c[2], shadowOnly);
                }
            }
            case FOREST -> {
                if (!shadowOnly) {
                    modelMatrix.identity().translate(0.0f, -1.05f, 0.0f).scale(72.0f, 0.4f, 58.0f);
                    submitModel(false, 0.045f, 0.11f, 0.055f, 0.85f, 0.0f, 0, 0, 0, 0.0f);
                    unitBoxMesh.render();
                }

                float[][] trees = {
                        {-12.8f, -8.2f, 1.15f}, {-14.6f, -5.2f, 1.35f}, {-12.5f, -1.8f, 0.95f},
                        {-14.2f, 2.2f, 1.25f}, {-12.7f, 6.0f, 1.05f}, {-14.5f, 8.8f, 1.20f},
                        {12.8f, -8.0f, 1.10f}, {14.5f, -4.6f, 1.32f}, {12.6f, -0.8f, 1.00f},
                        {14.4f, 3.0f, 1.28f}, {12.8f, 6.5f, 1.08f}, {14.6f, 9.0f, 1.18f}
                };
                for (float[] t : trees) {
                    drawPineTree(t[0], -0.85f, t[1], t[2], false, shadowOnly);
                }

                // Glowing woodland mushrooms near forest floor
                if (!shadowOnly) {
                    float[][] shrooms = {{-12.2f, 0.5f}, {-13.2f, 4.2f}, {12.2f, -2.8f}, {13.1f, 4.5f}};
                    for (float[] sh : shrooms) {
                        modelMatrix.identity().translate(sh[0], -0.45f, sh[1]).scale(0.24f, 0.14f, 0.24f);
                        submitModel(false, 0.35f, 0.95f, 0.55f, 0.25f, 0.0f, 0.35f, 0.95f, 0.55f, 1.1f);
                        sphereMesh.render();
                    }
                }
            }
            case CITY -> {
                if (!shadowOnly) {
                    modelMatrix.identity().translate(0.0f, -1.05f, 0.0f).scale(72.0f, 0.4f, 58.0f);
                    submitModel(false, 0.03f, 0.032f, 0.05f, 0.55f, 0.2f, 0, 0, 0, 0.0f);
                    unitBoxMesh.render();
                }

                // Skyscrapers flanking left & right
                float[][] buildings = {
                        {-13.4f, -8.0f, 2.2f, 3.6f, 2.2f, 0.0f},
                        {-13.8f, -4.4f, 2.6f, 5.2f, 2.4f, 1.0f},
                        {-13.1f, -0.6f, 2.0f, 3.0f, 2.2f, 2.0f},
                        {-13.9f, 3.2f, 2.5f, 4.6f, 2.5f, 0.0f},
                        {-13.2f, 7.2f, 2.2f, 3.8f, 2.2f, 1.0f},
                        {13.4f, -7.8f, 2.2f, 4.0f, 2.2f, 1.0f},
                        {13.9f, -4.0f, 2.5f, 5.0f, 2.4f, 2.0f},
                        {13.2f, 0.0f, 2.1f, 3.3f, 2.2f, 0.0f},
                        {13.8f, 3.8f, 2.4f, 4.8f, 2.4f, 1.0f},
                        {13.3f, 7.6f, 2.2f, 3.5f, 2.2f, 2.0f}
                };
                for (float[] b : buildings) {
                    drawSkyscraper(b[0], -0.85f, b[1], b[2], b[3], b[4], (int) b[5], shadowOnly);
                }
            }
            case WINTER -> {
                if (!shadowOnly) {
                    modelMatrix.identity().translate(0.0f, -1.05f, 0.0f).scale(72.0f, 0.4f, 58.0f);
                    submitModel(false, 0.26f, 0.36f, 0.48f, 0.45f, 0.05f, 0, 0, 0, 0.0f);
                    unitBoxMesh.render();
                }

                float[][] snowyPines = {
                        {-12.8f, -8.0f, 1.1f}, {-14.5f, -4.4f, 1.3f}, {-12.7f, 0.4f, 1.0f},
                        {-14.3f, 4.8f, 1.25f}, {-12.9f, 8.4f, 1.05f},
                        {12.9f, -8.2f, 1.12f}, {14.4f, -4.0f, 1.34f}, {12.8f, 0.6f, 0.98f},
                        {14.5f, 5.0f, 1.22f}, {12.9f, 8.6f, 1.08f}
                };
                for (float[] t : snowyPines) {
                    drawPineTree(t[0], -0.85f, t[1], t[2], true, shadowOnly);
                }

                // Glacier crystal formations
                float[][] glaciers = {
                        {-14.4f, -1.8f, 0.95f}, {-13.6f, 2.5f, 0.85f},
                        {14.2f, -1.6f, 0.92f}, {13.7f, 2.8f, 0.88f}
                };
                for (float[] gl : glaciers) {
                    modelMatrix.identity().translate(gl[0], -0.10f, gl[1]).rotateY(gl[0]).scale(gl[2], gl[2] * 1.4f, gl[2]);
                    submitModel(shadowOnly, 0.45f, 0.86f, 1.0f, 0.14f, 0.3f, 0.24f, 0.80f, 1.0f, 0.72f);
                    crystalMesh.render();
                }
            }
        }
    }

    private void drawCactus(float x, float baseY, float z, float s, boolean shadowOnly) {
        // Main trunk
        modelMatrix.identity().translate(x, baseY + 0.95f * s, z).scale(0.24f * s, 1.9f * s, 0.24f * s);
        submitModel(shadowOnly, 0.14f, 0.48f, 0.20f, 0.62f, 0.02f, 0, 0, 0, 0.0f);
        cylinderMesh.render();
        // Rounded top cap
        modelMatrix.identity().translate(x, baseY + 1.90f * s, z).scale(0.24f * s, 0.24f * s, 0.24f * s);
        submitModel(shadowOnly, 0.14f, 0.48f, 0.20f, 0.62f, 0.02f, 0, 0, 0, 0.0f);
        sphereMesh.render();
        // Side arms
        for (float side : new float[]{-1.0f, 1.0f}) {
            float armY = baseY + (side < 0 ? 1.05f : 1.25f) * s;
            modelMatrix.identity().translate(x + side * 0.26f * s, armY, z)
                    .rotateZ((float) (Math.PI * 0.5))
                    .scale(0.15f * s, 0.46f * s, 0.15f * s);
            submitModel(shadowOnly, 0.14f, 0.48f, 0.20f, 0.62f, 0.02f, 0, 0, 0, 0.0f);
            cylinderMesh.render();

            modelMatrix.identity().translate(x + side * 0.48f * s, armY + 0.28f * s, z)
                    .scale(0.15f * s, 0.56f * s, 0.15f * s);
            submitModel(shadowOnly, 0.14f, 0.48f, 0.20f, 0.62f, 0.02f, 0, 0, 0, 0.0f);
            cylinderMesh.render();
        }
    }

    private void drawPineTree(float x, float baseY, float z, float s, boolean snowy, boolean shadowOnly) {
        // Trunk
        modelMatrix.identity().translate(x, baseY + 0.45f * s, z).scale(0.18f * s, 0.90f * s, 0.18f * s);
        submitModel(shadowOnly, 0.28f, 0.17f, 0.10f, 0.78f, 0.02f, 0, 0, 0, 0.0f);
        cylinderMesh.render();

        // 3 stacked evergreen / snow-covered cones
        float r = snowy ? 0.62f : 0.08f;
        float g = snowy ? 0.78f : 0.34f;
        float b = snowy ? 0.90f : 0.14f;
        float rough = snowy ? 0.36f : 0.66f;
        for (int tier = 0; tier < 3; tier++) {
            float tierY = baseY + (1.05f + tier * 0.52f) * s;
            float tierR = (0.86f - tier * 0.18f) * s;
            float tierH = (0.95f - tier * 0.12f) * s;
            modelMatrix.identity().translate(x, tierY, z).scale(tierR, tierH, tierR);
            submitModel(shadowOnly, r + tier * 0.06f, g + tier * 0.06f, b + tier * 0.05f, rough, 0.02f,
                    0, 0, 0, 0.0f);
            coneMesh.render();
        }
    }

    private void drawSkyscraper(float x, float baseY, float z, float w, float h, float d, int accentType, boolean shadowOnly) {
        modelMatrix.identity().translate(x, baseY + h * 0.5f, z).scale(w, h, d);
        submitModel(shadowOnly, 0.08f, 0.09f, 0.14f, 0.28f, 0.65f, 0, 0, 0, 0.0f);
        unitBoxMesh.render();

        if (!shadowOnly) {
            float ar = accentType == 0 ? 0.14f : (accentType == 1 ? 1.00f : 1.00f);
            float ag = accentType == 0 ? 0.90f : (accentType == 1 ? 0.20f : 0.72f);
            float ab = accentType == 0 ? 1.00f : (accentType == 1 ? 0.85f : 0.22f);

            // Subtle rooftop penthouse & illuminated edge trim
            modelMatrix.identity().translate(x, baseY + h + 0.04f, z).scale(w * 0.96f, 0.06f, d * 0.96f);
            submitModel(false, 0.14f, 0.16f, 0.24f, 0.2f, 0.4f, ar, ag, ab, 0.55f);
            unitBoxMesh.render();

            modelMatrix.identity().translate(x, baseY + h + 0.16f, z).scale(w * 0.50f, 0.22f, d * 0.50f);
            submitModel(false, 0.06f, 0.07f, 0.11f, 0.3f, 0.6f, 0, 0, 0, 0.0f);
            unitBoxMesh.render();

            int bands = Math.max(2, (int) (h / 1.2f));
            for (int i = 1; i <= bands; i++) {
                float by = baseY + (h * i) / (bands + 1);
                modelMatrix.identity().translate(x, by, z).scale(w * 1.02f, 0.08f, d * 1.02f);
                submitModel(false, ar * 0.5f, ag * 0.5f, ab * 0.5f, 0.2f, 0.1f, ar, ag, ab, 0.95f);
                unitBoxMesh.render();
            }
        }
    }

    private void drawBiomeObstacles(GameEngine game, float time, boolean shadowOnly) {
        MapTheme map = game.getMapTheme();
        List<Vector2i> obstacles = game.getObstacles();
        if (obstacles.isEmpty()) {
            return;
        }
        for (Vector2i ob : obstacles) {
            float wx = GameEngine.gridToWorldX(ob.x);
            float wz = GameEngine.gridToWorldZ(ob.y);
            switch (map) {
                case NEON -> {
                }
                case DESERT -> {
                    // Sandstone obelisk base + glowing golden pyramid cap
                    modelMatrix.identity().translate(wx, 0.28f, wz).scale(0.68f, 0.52f, 0.68f);
                    submitModel(shadowOnly, 0.55f, 0.36f, 0.16f, 0.62f, 0.08f, 0, 0, 0, 0.0f);
                    unitBoxMesh.render();

                    modelMatrix.identity().translate(wx, 0.72f, wz).scale(0.56f, 0.42f, 0.56f);
                    submitModel(shadowOnly, 0.85f, 0.58f, 0.18f, 0.32f, 0.45f, 0.95f, 0.62f, 0.15f, 0.45f);
                    pyramidMesh.render();
                }
                case FOREST -> {
                    // Mossy forest boulder + wooden stump
                    modelMatrix.identity().translate(wx, 0.26f, wz).scale(0.36f, 0.52f, 0.36f);
                    submitModel(shadowOnly, 0.26f, 0.15f, 0.08f, 0.82f, 0.02f, 0, 0, 0, 0.0f);
                    cylinderMesh.render();

                    modelMatrix.identity().translate(wx + 0.08f, 0.24f, wz + 0.06f).scale(0.36f, 0.28f, 0.34f);
                    submitModel(shadowOnly, 0.18f, 0.42f, 0.18f, 0.72f, 0.02f, 0, 0, 0, 0.0f);
                    sphereMesh.render();

                    if (!shadowOnly) {
                        modelMatrix.identity().translate(wx - 0.14f, 0.56f, wz - 0.10f).scale(0.11f, 0.08f, 0.11f);
                        submitModel(false, 0.55f, 0.95f, 0.38f, 0.2f, 0.0f, 0.55f, 0.95f, 0.38f, 1.25f);
                        sphereMesh.render();
                    }
                }
                case CITY -> {
                    // Dark steel cyber-block + neon warning strip
                    modelMatrix.identity().translate(wx, 0.34f, wz).scale(0.76f, 0.66f, 0.76f);
                    submitModel(shadowOnly, 0.12f, 0.14f, 0.20f, 0.28f, 0.72f, 0, 0, 0, 0.0f);
                    unitBoxMesh.render();

                    if (!shadowOnly) {
                        modelMatrix.identity().translate(wx, 0.68f, wz).scale(0.54f, 0.06f, 0.54f);
                        submitModel(false, 1.0f, 0.24f, 0.82f, 0.15f, 0.2f, 1.0f, 0.22f, 0.80f, 1.45f);
                        unitBoxMesh.render();
                    }
                }
                case WINTER -> {
                    // Snow/ice rock base + bold multi-crystal glacier cluster
                    modelMatrix.identity().translate(wx, 0.12f, wz).scale(0.70f, 0.22f, 0.70f);
                    submitModel(shadowOnly, 0.55f, 0.74f, 0.88f, 0.35f, 0.10f, 0, 0, 0, 0.0f);
                    unitBoxMesh.render();

                    modelMatrix.identity().translate(wx, 0.52f, wz).rotateY(ob.x * 0.7f).scale(0.46f, 0.64f, 0.46f);
                    submitModel(shadowOnly, 0.22f, 0.72f, 0.96f, 0.12f, 0.35f, 0.18f, 0.76f, 1.0f, 0.65f);
                    crystalMesh.render();

                    modelMatrix.identity().translate(wx + 0.20f, 0.36f, wz - 0.16f).rotateZ(-0.28f).scale(0.30f, 0.44f, 0.30f);
                    submitModel(shadowOnly, 0.42f, 0.86f, 1.0f, 0.14f, 0.3f, 0.24f, 0.82f, 1.0f, 0.55f);
                    crystalMesh.render();
                }
            }
        }
    }

    private void drawSnakeGeometry(GameEngine game, int segCount, float time, boolean shadowOnly) {
        if (segCount <= 0) {
            return;
        }
        SnakeSkin skin = game.getSnakeSkin();
        List<Float> pulses = game.getDigestPulses();
        Vector3f dir = new Vector3f();
        Vector3f mid = new Vector3f();
        Vector3f up = new Vector3f(0.0f, 1.0f, 0.0f);
        Vector3f segColor = new Vector3f();
        Vector3f segEmissive = new Vector3f();

        // Compute segment radii and skin pattern colors along body (0 = head, segCount-1 = tail tip)
        for (int i = 0; i < segCount; i++) {
            float t = segCount > 1 ? (float) i / (float) (segCount - 1) : 0.0f;
            float baseR = 0.42f * (1.0f - 0.54f * (float) Math.pow(t, 1.65));

            // Digestion pulse swell & emissive shimmer
            float pulseBoost = 0.0f;
            for (float p : pulses) {
                float d = Math.abs(t - p);
                if (d < 0.16f) {
                    float w = 0.5f * (1.0f + (float) Math.cos((d / 0.16f) * Math.PI));
                    pulseBoost = Math.max(pulseBoost, w);
                }
            }
            float radius = baseR * (1.0f + 0.18f * pulseBoost);
            float centerY = Math.max(0.22f, radius * 0.92f) + 0.02f;
            Vector3f p = segPosCache[i];

            float emStrength = skin.computeSegmentStyle(i, segCount, pulseBoost, segColor, segEmissive);

            if (i == 0) {
                // Sculpted 3D Snake Head
                float headScale = 0.56f * (1.0f + 0.08f * pulseBoost);
                modelMatrix.identity()
                        .translate(p.x, 0.38f, p.z)
                        .rotateY(visualHeadYaw)
                        .scale(headScale, headScale, headScale);
                submitModel(shadowOnly,
                        skin.headColor.x, skin.headColor.y, skin.headColor.z,
                        skin.roughness, skin.metallic,
                        skin.headGlowColor.x, skin.headGlowColor.y, skin.headGlowColor.z,
                        skin.baseEmissive + 0.08f);
                snakeHeadMesh.render();

                if (!shadowOnly) {
                    drawSnakeHeadDetails(game, p, time);
                }
            } else {
                // Smooth spherical joint
                modelMatrix.identity()
                        .translate(p.x, centerY, p.z)
                        .scale(radius, radius * 0.92f, radius);
                submitModel(shadowOnly,
                        segColor.x, segColor.y, segColor.z,
                        skin.roughness, skin.metallic,
                        segEmissive.x, segEmissive.y, segEmissive.z,
                        emStrength);
                sphereMesh.render();

                // Dorsal scale ridge / dragon crystal spine on top of segment
                if (!shadowOnly && i < segCount - 1) {
                    if (skin.crest == SnakeSkin.Crest.CRYSTAL) {
                        modelMatrix.identity()
                                .translate(p.x, centerY + radius * 0.86f, p.z)
                                .scale(radius * 0.34f, radius * 0.42f, radius * 0.34f);
                        submitModel(false,
                                skin.dorsalColor.x, skin.dorsalColor.y, skin.dorsalColor.z,
                                0.12f, 0.45f,
                                skin.dorsalColor.x, skin.dorsalColor.y, skin.dorsalColor.z,
                                0.45f + 0.45f * pulseBoost);
                        crystalMesh.render();
                    } else {
                        modelMatrix.identity()
                                .translate(p.x, centerY + radius * 0.74f, p.z)
                                .scale(radius * 0.42f, radius * 0.22f, radius * 0.42f);
                        submitModel(false,
                                skin.dorsalColor.x, skin.dorsalColor.y, skin.dorsalColor.z,
                                0.12f, 0.48f,
                                skin.dorsalColor.x, skin.dorsalColor.y, skin.dorsalColor.z,
                                0.22f + 0.45f * pulseBoost);
                        sphereMesh.render();
                    }
                }
            }

            // Connect segment i-1 and segment i with a smooth cylinder so corners are seamless
            if (i > 0) {
                Vector3f prev = segPosCache[i - 1];
                dir.set(p).sub(prev);
                dir.y = 0.0f;
                float dist = dir.length();
                if (dist > 0.001f && dist < 2.2f) {
                    float prevT = segCount > 1 ? (float) (i - 1) / (float) (segCount - 1) : 0.0f;
                    float prevR = 0.42f * (1.0f - 0.54f * (float) Math.pow(prevT, 1.65));
                    float prevY = (i - 1 == 0) ? 0.37f : (Math.max(0.22f, prevR * 0.92f) + 0.02f);
                    float linkR = Math.min(prevR, radius) * 0.96f;

                    mid.set(prev.x + p.x, prevY + centerY, prev.z + p.z).mul(0.5f);
                    Vector3f span = new Vector3f(p.x - prev.x, centerY - prevY, p.z - prev.z);
                    float spanLen = span.length();
                    span.normalize();
                    tempQuat.rotationTo(up, span);

                    modelMatrix.identity()
                            .translate(mid)
                            .rotate(tempQuat)
                            .scale(linkR, spanLen, linkR);
                    submitModel(shadowOnly,
                            segColor.x, segColor.y, segColor.z,
                            skin.roughness, skin.metallic,
                            segEmissive.x, segEmissive.y, segEmissive.z,
                            emStrength);
                    cylinderMesh.render();
                }
            }
        }
    }

    private void drawSnakeHeadDetails(GameEngine game, Vector3f headPos, float time) {
        SnakeSkin skin = game.getSnakeSkin();

        // Left & Right glowing eyes + dark pupils clearly mounted on the brow ridges
        float[] sideSigns = {-1.0f, 1.0f};
        for (float s : sideSigns) {
            modelMatrix.identity()
                    .translate(headPos.x, 0.38f, headPos.z)
                    .rotateY(visualHeadYaw)
                    .translate(s * 0.245f, 0.205f, 0.15f)
                    .scale(0.105f, 0.095f, 0.105f);
            submitModel(false,
                    skin.eyeColor.x, skin.eyeColor.y, skin.eyeColor.z,
                    0.10f, 0.1f,
                    skin.eyeColor.x, skin.eyeColor.y, skin.eyeColor.z, 1.35f);
            sphereMesh.render();

            modelMatrix.identity()
                    .translate(headPos.x, 0.38f, headPos.z)
                    .rotateY(visualHeadYaw)
                    .translate(s * 0.265f, 0.240f, 0.195f)
                    .scale(0.056f, 0.056f, 0.056f);
            submitModel(false, 0.02f, 0.02f, 0.03f, 0.08f, 0.1f, 0, 0, 0, 0.0f);
            sphereMesh.render();
        }

        // Animated flicking forked tongue
        float flickCycle = (time * 1.9f) % 2.4f;
        float ext = flickCycle < 0.55f ? (float) Math.sin((flickCycle / 0.55f) * Math.PI) : 0.0f;
        if (ext > 0.04f && game.getState() != GameState.GAME_OVER) {
            float tongueLen = 0.26f * ext;
            float wiggle = (float) Math.sin(time * 28.0f) * 0.04f * ext;

            modelMatrix.identity()
                    .translate(headPos.x, 0.31f, headPos.z)
                    .rotateY(visualHeadYaw)
                    .translate(wiggle, 0.0f, 0.44f + tongueLen * 0.5f)
                    .rotateX((float) (Math.PI * 0.5))
                    .scale(0.022f, tongueLen, 0.022f);
            submitModel(false,
                    skin.tongueColor.x, skin.tongueColor.y, skin.tongueColor.z,
                    0.25f, 0.0f,
                    skin.tongueColor.x, skin.tongueColor.y, skin.tongueColor.z, 1.20f);
            cylinderMesh.render();

            for (float forkSide : sideSigns) {
                modelMatrix.identity()
                        .translate(headPos.x, 0.31f, headPos.z)
                        .rotateY(visualHeadYaw)
                        .translate(wiggle + forkSide * 0.038f, 0.0f, 0.45f + tongueLen + 0.045f)
                        .rotateY(forkSide * 0.45f)
                        .rotateX((float) (Math.PI * 0.5))
                        .scale(0.015f, 0.10f * ext, 0.015f);
                submitModel(false,
                        skin.tongueColor.x, skin.tongueColor.y, skin.tongueColor.z,
                        0.25f, 0.0f,
                        skin.tongueColor.x, skin.tongueColor.y, skin.tongueColor.z, 1.30f);
                cylinderMesh.render();
            }
        }
    }

    private void drawFoodGeometry(GameEngine game, float time, boolean shadowOnly) {
        // 1. Regular Ruby Energy Apple
        Vector2i food = game.getFood();
        float fx = GameEngine.gridToWorldX(food.x);
        float fz = GameEngine.gridToWorldZ(food.y);
        float bob = (float) Math.sin(time * 3.4) * 0.09f;
        float appleY = 0.46f + bob;
        float pulse = 1.0f + 0.045f * (float) Math.sin(time * 5.2);

        modelMatrix.identity()
                .translate(fx, appleY, fz)
                .scale(0.38f * pulse, 0.35f * pulse, 0.38f * pulse);
        submitModel(shadowOnly, 0.92f, 0.06f, 0.12f, 0.12f, 0.20f, 0.95f, 0.08f, 0.10f, 0.85f);
        sphereMesh.render();

        if (!shadowOnly) {
            // Subtle emerald leaf & stem accent on top
            modelMatrix.identity()
                    .translate(fx + 0.06f, appleY + 0.35f, fz)
                    .rotateZ(-0.45f)
                    .rotateY(time * 1.4f)
                    .scale(0.12f, 0.045f, 0.065f);
            submitModel(false, 0.15f, 0.90f, 0.32f, 0.22f, 0.1f, 0.16f, 0.90f, 0.35f, 0.55f);
            sphereMesh.render();

            // Orbiting warm-orange halo ring
            modelMatrix.identity()
                    .translate(fx, appleY, fz)
                    .rotateY(time * 1.8f)
                    .rotateX(0.55f)
                    .scale(0.54f, 0.54f, 0.54f);
            submitModel(false, 1.0f, 0.38f, 0.12f, 0.2f, 0.1f, 1.0f, 0.36f, 0.10f, 1.35f);
            torusMesh.render();
        }

        // 2. Golden Bonus Crystal
        if (game.isBonusActive()) {
            Vector2i bonus = game.getBonusFood();
            float bx = GameEngine.gridToWorldX(bonus.x);
            float bz = GameEngine.gridToWorldZ(bonus.y);
            float bBob = (float) Math.sin(time * 4.2 + 1.2) * 0.11f;
            float by = 0.62f + bBob;

            modelMatrix.identity()
                    .translate(bx, by, bz)
                    .rotateY(time * 2.1f)
                    .scale(0.46f, 0.50f, 0.46f);
            submitModel(shadowOnly, 1.0f, 0.72f, 0.12f, 0.12f, 0.85f, 1.0f, 0.68f, 0.10f, 0.95f);
            crystalMesh.render();

            if (!shadowOnly) {
                // Dual counter-rotating golden rings
                modelMatrix.identity()
                        .translate(bx, by, bz)
                        .rotateY(time * 2.6f)
                        .rotateX(0.65f)
                        .scale(0.58f, 0.58f, 0.58f);
                submitModel(false, 1.0f, 0.82f, 0.22f, 0.15f, 0.2f, 1.0f, 0.78f, 0.16f, 1.35f);
                torusMesh.render();

                modelMatrix.identity()
                        .translate(bx, by, bz)
                        .rotateY(-time * 2.2f)
                        .rotateZ(0.75f)
                        .scale(0.66f, 0.66f, 0.66f);
                submitModel(false, 1.0f, 0.86f, 0.32f, 0.15f, 0.2f, 1.0f, 0.82f, 0.22f, 1.15f);
                torusMesh.render();

                // Floor timer halo ring showing remaining bonus duration
                float rem = game.getBonusProgress();
                float floorR = 0.42f + 0.30f * rem;
                modelMatrix.identity()
                        .translate(bx, 0.04f, bz)
                        .scale(floorR, 0.4f, floorR);
                submitModel(false, 1.0f, 0.78f, 0.18f, 0.2f, 0.0f, 1.0f, 0.76f, 0.15f, 1.25f * rem + 0.35f);
                shockwaveRingMesh.render();
            }
        }
    }

    private void drawShockwaves(List<Shockwave> shockwaves) {
        for (Shockwave sw : shockwaves) {
            float a = sw.alpha();
            modelMatrix.identity()
                    .translate(sw.pos.x, sw.pos.y, sw.pos.z)
                    .scale(sw.radius, 0.45f, sw.radius);
            setMaterial(sw.color.x, sw.color.y, sw.color.z, 0.2f, 0.0f,
                    sw.color.x, sw.color.y, sw.color.z, 1.8f * a, a * 0.42f, 0);
            sceneShader.setMat4("uModel", modelMatrix);
            shockwaveRingMesh.render();
        }
    }

    private void drawParticles(List<Particle> particles) {
        for (Particle p : particles) {
            float a = p.alpha();
            float scale = p.size * (p.ambient ? (0.7f + 0.3f * a) : (0.35f + 0.65f * a));
            modelMatrix.identity()
                    .translate(p.pos.x, p.pos.y, p.pos.z)
                    .rotateY(p.rot)
                    .rotateX(p.rot * 0.7f)
                    .scale(scale, scale, scale);
            float em = (p.ambient ? 2.1f : 3.2f) * a;
            setMaterial(p.color.x, p.color.y, p.color.z, 0.15f, 0.0f,
                    p.color.x, p.color.y, p.color.z, em, a * 0.90f, 0);
            sceneShader.setMat4("uModel", modelMatrix);
            if (p.ambient) {
                sphereMesh.render();
            } else {
                crystalMesh.render();
            }
        }
    }

    private void submitModel(
            boolean shadowOnly,
            float r, float g, float b, float rough, float metal,
            float er, float eg, float eb, float eStrength) {
        if (shadowOnly) {
            shadowShader.setMat4("uModel", modelMatrix);
        } else {
            setMaterial(r, g, b, rough, metal, er, eg, eb, eStrength, 1.0f, 0);
            sceneShader.setMat4("uModel", modelMatrix);
        }
    }

    private void setMaterial(
            float r, float g, float b, float rough, float metal,
            float er, float eg, float eb, float eStrength, float alpha, int tileMode) {
        sceneShader.setVec3("uBaseColor", r, g, b);
        sceneShader.setFloat("uRoughness", rough);
        sceneShader.setFloat("uMetallic", metal);
        sceneShader.setVec3("uEmissiveColor", er, eg, eb);
        sceneShader.setFloat("uEmissiveStrength", eStrength);
        sceneShader.setFloat("uAlpha", alpha);
        sceneShader.setInt("uTileMode", tileMode);
    }

    private static float wrapAngle(float a) {
        while (a > Math.PI) a -= (float) (Math.PI * 2.0);
        while (a < -Math.PI) a += (float) (Math.PI * 2.0);
        return a;
    }

    public void handleClick(GameEngine game, double mouseX, double mouseY, int winWidth, int winHeight) {
        hudRenderer.handleMenuClick(game, mouseX, mouseY, winWidth, winHeight, width, height);
    }

    @Override
    public void close() {
        hudRenderer.close();

        shadowShader.close();
        sceneShader.close();
        brightShader.close();
        blurShader.close();
        compositeShader.close();
        hudShader.close();

        tileMesh.close();
        pedestalMesh.close();
        wallHMesh.close();
        wallVMesh.close();
        trimHMesh.close();
        trimVMesh.close();
        pylonMesh.close();
        sphereMesh.close();
        cylinderMesh.close();
        snakeHeadMesh.close();
        crystalMesh.close();
        torusMesh.close();
        shockwaveRingMesh.close();
        coneMesh.close();
        pyramidMesh.close();
        unitBoxMesh.close();
        quadMesh.close();

        glDeleteFramebuffers(shadowFbo);
        glDeleteTextures(shadowDepthTex);
        deleteRenderFbos();
    }
}
