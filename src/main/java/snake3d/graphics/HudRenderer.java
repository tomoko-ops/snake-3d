package snake3d.graphics;

import org.lwjgl.system.MemoryUtil;
import snake3d.game.GameEngine;
import snake3d.game.GameState;
import snake3d.game.MapTheme;
import snake3d.game.SnakeSkin;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_RGBA8;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glTexSubImage2D;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;

/**
 * Renders crisp Russian glassmorphic HUD pills, timers, and modal overlays via Java2D -> OpenGL texture.
 * Redraws and uploads only when visible HUD state changes.
 */
public class HudRenderer implements AutoCloseable {
    private final String fontFamily;
    private int textureId;
    private int texWidth = -1;
    private int texHeight = -1;
    private BufferedImage image;
    private int[] argbBuffer;
    private ByteBuffer rgbaByteBuffer;
    private String lastStateKey = "";

    private final Rectangle mapPrevRect = new Rectangle();
    private final Rectangle mapNextRect = new Rectangle();
    private final Rectangle skinPrevRect = new Rectangle();
    private final Rectangle skinNextRect = new Rectangle();
    private final Rectangle wallsRect = new Rectangle();
    private final Rectangle actionBtnRect = new Rectangle();

    public HudRenderer() {
        this.fontFamily = pickCyrillicFont();
        this.textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private static String pickCyrillicFont() {
        try {
            String[] families = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
            Set<String> available = new HashSet<>(Arrays.asList(families));
            for (String candidate : new String[]{"Adwaita Sans", "Cantarell", "DejaVu Sans", "Liberation Sans", "Noto Sans"}) {
                if (available.contains(candidate)) {
                    return candidate;
                }
            }
        } catch (Throwable ignored) {
        }
        return Font.SANS_SERIF;
    }

    public void render(GameEngine game, int width, int height, ShaderProgram hudShader, Mesh quadMesh) {
        if (width <= 0 || height <= 0) {
            return;
        }

        int bonusPct = Math.round(game.getBonusProgress() * 100.0f);
        int comboPct = Math.round(game.getComboProgress() * 100.0f);
        String key = game.getState() + "|" + game.getMapTheme() + "|" + game.getSnakeSkin() + "|"
                + game.getScore() + "|" + game.getHighScore() + "|"
                + game.getCombo() + "|" + comboPct + "|" + game.isBonusActive() + "|" + bonusPct + "|"
                + game.isWrapWalls() + "|" + game.isCameraAngled() + "|" + game.isMuted() + "|"
                + game.isNewRecord() + "|" + game.getSegmentCount() + "|" + width + "x" + height;

        if (!Objects.equals(key, lastStateKey)) {
            redrawHud(game, width, height);
            lastStateKey = key;
        }

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_DEPTH_TEST);

        hudShader.bind();
        hudShader.setInt("uHudTex", 0);
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, textureId);
        quadMesh.render();

        glDisable(GL_BLEND);
    }

    private void redrawHud(GameEngine game, int w, int h) {
        boolean resized = (w != texWidth || h != texHeight);
        if (resized) {
            texWidth = w;
            texHeight = h;
            image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            argbBuffer = new int[w * h];
            if (rgbaByteBuffer != null) {
                MemoryUtil.memFree(rgbaByteBuffer);
            }
            rgbaByteBuffer = MemoryUtil.memAlloc(w * h * 4);
        }

        Graphics2D g = image.createGraphics();
        g.setComposite(java.awt.AlphaComposite.Clear);
        g.fillRect(0, 0, w, h);
        g.setComposite(java.awt.AlphaComposite.SrcOver);

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        drawTopBar(g, game, w);
        drawBottomLegend(g, game, w, h);

        if (game.getState() == GameState.MENU) {
            drawMenuCard(g, game, w, h);
        } else if (game.getState() == GameState.PAUSED) {
            drawPausedCard(g, game, w, h);
        } else if (game.getState() == GameState.GAME_OVER) {
            drawGameOverCard(g, game, w, h);
        }

        g.dispose();

        // Pack ARGB -> RGBA bytes cleanly
        image.getRGB(0, 0, w, h, argbBuffer, 0, w);
        rgbaByteBuffer.clear();
        for (int argb : argbBuffer) {
            rgbaByteBuffer.put((byte) ((argb >> 16) & 0xFF)); // R
            rgbaByteBuffer.put((byte) ((argb >> 8) & 0xFF));  // G
            rgbaByteBuffer.put((byte) (argb & 0xFF));         // B
            rgbaByteBuffer.put((byte) ((argb >> 24) & 0xFF)); // A
        }
        rgbaByteBuffer.flip();

        glBindTexture(GL_TEXTURE_2D, textureId);
        if (resized) {
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgbaByteBuffer);
        } else {
            glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, rgbaByteBuffer);
        }
    }

    private void drawTopBar(Graphics2D g, GameEngine game, int w) {
        int pad = 18;
        int pillH = 50;
        int y = 14;

        // Left pill: СЧЁТ + КОМБО
        int leftW = game.getCombo() > 1 ? 250 : 148;
        drawGlassPill(g, pad, y, leftW, pillH, new Color(18, 224, 155, 110));

        g.setFont(new Font(fontFamily, Font.BOLD, 11));
        g.setColor(new Color(148, 210, 195));
        g.drawString("СЧЁТ", pad + 16, y + 18);

        g.setFont(new Font(fontFamily, Font.BOLD, 22));
        g.setColor(new Color(242, 250, 255));
        g.drawString(Integer.toString(game.getScore()), pad + 16, y + 41);

        if (game.getCombo() > 1) {
            int cx = pad + 124;
            g.setFont(new Font(fontFamily, Font.BOLD, 11));
            g.setColor(new Color(255, 205, 110));
            g.drawString("КОМБО", cx, y + 18);

            g.setFont(new Font(fontFamily, Font.BOLD, 20));
            g.setColor(new Color(255, 218, 85));
            g.drawString("x" + game.getCombo(), cx, y + 40);

            // Mini combo timer bar
            int barX = cx + 44;
            int barW = 62;
            g.setColor(new Color(255, 255, 255, 34));
            g.fillRoundRect(barX, y + 29, barW, 6, 6, 6);
            g.setColor(new Color(255, 204, 70));
            g.fillRoundRect(barX, y + 29, Math.max(4, Math.round(barW * game.getComboProgress())), 6, 6, 6);
        }

        // Center pill: Golden Bonus timer (when active)
        if (game.isBonusActive()) {
            int bw = 230;
            int bx = (w - bw) / 2;
            drawGlassPill(g, bx, y, bw, pillH, new Color(255, 206, 68, 155));

            g.setFont(new Font(fontFamily, Font.BOLD, 12));
            g.setColor(new Color(255, 226, 120));
            drawCenteredString(g, "ЗОЛОТОЙ КРИСТАЛЛ", bx + bw / 2, y + 20);

            int barX = bx + 20;
            int barW = bw - 40;
            g.setColor(new Color(255, 255, 255, 35));
            g.fillRoundRect(barX, y + 30, barW, 8, 8, 8);
            g.setColor(new Color(255, 208, 60));
            g.fillRoundRect(barX, y + 30, Math.max(6, Math.round(barW * game.getBonusProgress())), 8, 8, 8);
        }

        // Right pill: РЕКОРД + map/skin/status badges
        int rightW = 296;
        int rx = w - pad - rightW;
        drawGlassPill(g, rx, y, rightW, pillH, new Color(80, 175, 255, 95));

        g.setFont(new Font(fontFamily, Font.BOLD, 11));
        g.setColor(new Color(155, 195, 235));
        g.drawString("РЕКОРД", rx + 16, y + 18);

        g.setFont(new Font(fontFamily, Font.BOLD, 22));
        g.setColor(new Color(242, 248, 255));
        g.drawString(Integer.toString(game.getHighScore()), rx + 16, y + 41);

        // Map, skin & mode tags on right side of right pill
        g.setFont(new Font(fontFamily, Font.BOLD, 11));
        String mapText = game.getMapTheme().displayName.toUpperCase();
        String wallText = game.isWrapWalls() ? "ПОРТАЛЫ" : "СТЕНЫ";
        String camText = game.isCameraAngled() ? "3D" : "СВЕРХУ";
        String soundText = game.isMuted() ? "ТИХО" : "ЗВУК";

        g.setColor(game.getMapTheme().uiAccent);
        drawRightString(g, mapText + "  •  " + game.getSnakeSkin().displayName, rx + rightW - 14, y + 20);
        g.setColor(game.isMuted() ? new Color(255, 150, 150) : new Color(175, 212, 234));
        drawRightString(g, camText + "  •  " + wallText + "  •  " + soundText, rx + rightW - 14, y + 39);
    }

    private void drawBottomLegend(Graphics2D g, GameEngine game, int w, int h) {
        String text = "WASD / Стрелки — движение   •   T — карта   •   K — скин   •   C — камера   •   P — пауза   •   M — звук   •   R — рестарт";
        g.setFont(new Font(fontFamily, Font.PLAIN, 12));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        int pillW = tw + 36;
        int pillH = 28;
        int px = (w - pillW) / 2;
        int py = h - pillH - 12;

        drawGlassPill(g, px, py, pillW, pillH, new Color(120, 180, 220, 60));
        g.setColor(new Color(205, 224, 240, 225));
        drawCenteredString(g, text, w / 2, py + 18);
    }

    private void drawMenuCard(Graphics2D g, GameEngine game, int w, int h) {
        int cardW = 510;
        int cardH = 358;
        int x = (w - cardW) / 2;
        int y = (h - cardH) / 2;
        MapTheme map = game.getMapTheme();
        SnakeSkin skin = game.getSnakeSkin();

        drawGlassCard(g, x, y, cardW, cardH, new Color(map.uiAccent.getRed(), map.uiAccent.getGreen(), map.uiAccent.getBlue(), 165));

        g.setFont(new Font(fontFamily, Font.BOLD, 36));
        g.setColor(new Color(244, 252, 255));
        drawCenteredString(g, "3D ЗМЕЙКА", w / 2, y + 54);

        g.setFont(new Font(fontFamily, Font.PLAIN, 14));
        g.setColor(new Color(175, 214, 225));
        drawCenteredString(g, "Выбор карты и скина  •  Вид сверху", w / 2, y + 80);

        // Row 1: Map selector
        int rowX = x + 36;
        int rowW = cardW - 72;
        int rowH = 44;
        int mapY = y + 102;
        drawSelectorRow(g, rowX, mapY, rowW, rowH, "КАРТА (T)", map.displayName, map.uiAccent,
                null, mapPrevRect, mapNextRect);

        // Row 2: Skin selector with 3 color swatches
        int skinY = y + 158;
        drawSelectorRow(g, rowX, skinY, rowW, rowH, "СКИН (K)", skin.displayName, new Color(235, 245, 255),
                skin, skinPrevRect, skinNextRect);

        // Row 3: Walls mode toggle
        int wallsY = y + 214;
        wallsRect.setBounds(rowX, wallsY, rowW, 38);
        g.setColor(new Color(255, 255, 255, 18));
        g.fillRoundRect(rowX, wallsY, rowW, 38, 12, 12);
        g.setColor(new Color(150, 215, 225, 70));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(rowX, wallsY, rowW, 38, 12, 12);

        String modeLabel = game.isWrapWalls()
                ? "Границы (G): Порталы сквозь стены"
                : "Границы (G): Классические стены";
        g.setFont(new Font(fontFamily, Font.BOLD, 14));
        g.setColor(game.isWrapWalls() ? new Color(215, 165, 255) : new Color(130, 242, 205));
        drawCenteredString(g, modeLabel, w / 2, wallsY + 24);

        // Start button pill
        int btnW = 320;
        int btnH = 46;
        int bx = (w - btnW) / 2;
        int by = y + 272;
        actionBtnRect.setBounds(bx, by, btnW, btnH);
        g.setPaint(new GradientPaint(bx, by, new Color(20, 195, 140, 225), bx + btnW, by + btnH, new Color(18, 152, 205, 225)));
        g.fillRoundRect(bx, by, btnW, btnH, 16, 16);
        g.setColor(new Color(195, 255, 235, 190));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(bx, by, btnW, btnH, 16, 16);

        g.setFont(new Font(fontFamily, Font.BOLD, 16));
        g.setColor(Color.WHITE);
        drawCenteredString(g, "Нажмите ПРОБЕЛ, чтобы начать", w / 2, by + 29);

        g.setFont(new Font(fontFamily, Font.PLAIN, 12));
        g.setColor(new Color(175, 198, 218));
        drawCenteredString(g, "Клавиши 1–5 — быстрый выбор карты  •  C — камера  •  Esc — выход", w / 2, y + 340);
    }

    private void drawSelectorRow(
            Graphics2D g, int x, int y, int w, int h,
            String label, String value, Color valueColor, SnakeSkin skin,
            Rectangle prevRect, Rectangle nextRect) {
        g.setColor(new Color(255, 255, 255, 18));
        g.fillRoundRect(x, y, w, h, 14, 14);
        g.setColor(new Color(170, 215, 245, 70));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(x, y, w, h, 14, 14);

        g.setFont(new Font(fontFamily, Font.BOLD, 11));
        g.setColor(new Color(158, 192, 218));
        g.drawString(label, x + 16, y + 26);

        int btnSize = 30;
        int prevX = x + 148;
        int nextX = x + w - btnSize - 10;
        int btnY = y + (h - btnSize) / 2;

        prevRect.setBounds(prevX, btnY, btnSize, btnSize);
        nextRect.setBounds(nextX, btnY, btnSize, btnSize);

        drawArrowButton(g, prevRect, true);
        drawArrowButton(g, nextRect, false);

        int centerX = (prevX + btnSize + nextX) / 2;
        if (skin != null) {
            g.setFont(new Font(fontFamily, Font.BOLD, 15));
            int tw = g.getFontMetrics().stringWidth(value);
            int swatchesW = 42;
            int totalW = swatchesW + 10 + tw;
            int startX = centerX - totalW / 2;
            Color[] sw = {skin.swatch1, skin.swatch2, skin.swatch3};
            for (int i = 0; i < 3; i++) {
                int sx = startX + i * 14;
                int sy = y + h / 2 - 5;
                g.setColor(sw[i]);
                g.fillOval(sx, sy, 10, 10);
                g.setColor(new Color(255, 255, 255, 140));
                g.drawOval(sx, sy, 10, 10);
            }
            g.setColor(valueColor);
            g.drawString(value, startX + swatchesW + 8, y + 28);
        } else {
            g.setFont(new Font(fontFamily, Font.BOLD, 15));
            g.setColor(valueColor);
            drawCenteredString(g, value, centerX, y + 28);
        }
    }

    private void drawArrowButton(Graphics2D g, Rectangle r, boolean left) {
        g.setColor(new Color(255, 255, 255, 26));
        g.fillRoundRect(r.x, r.y, r.width, r.height, 9, 9);
        g.setColor(new Color(190, 225, 245, 95));
        g.setStroke(new BasicStroke(1.1f));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 9, 9);

        int cx = r.x + r.width / 2;
        int cy = r.y + r.height / 2;
        int[] xs = left ? new int[]{cx + 3, cx - 4, cx + 3} : new int[]{cx - 3, cx + 4, cx - 3};
        int[] ys = new int[]{cy - 5, cy, cy + 5};
        g.setColor(new Color(235, 248, 255));
        g.fillPolygon(xs, ys, 3);
    }

    public void handleMenuClick(
            GameEngine game, double mouseX, double mouseY,
            int winWidth, int winHeight, int fbWidth, int fbHeight) {
        if (winWidth <= 0 || winHeight <= 0 || fbWidth <= 0 || fbHeight <= 0) {
            return;
        }
        int px = (int) Math.round(mouseX * ((double) fbWidth / winWidth));
        int py = (int) Math.round(mouseY * ((double) fbHeight / winHeight));

        if (game.getState() == GameState.MENU) {
            if (mapPrevRect.contains(px, py)) {
                game.prevMap();
            } else if (mapNextRect.contains(px, py)) {
                game.nextMap();
            } else if (skinPrevRect.contains(px, py)) {
                game.prevSkin();
            } else if (skinNextRect.contains(px, py)) {
                game.nextSkin();
            } else if (wallsRect.contains(px, py)) {
                game.toggleWrapWalls();
            } else if (actionBtnRect.contains(px, py)) {
                game.startGame();
            }
        } else if (game.getState() == GameState.GAME_OVER) {
            if (actionBtnRect.contains(px, py)) {
                game.startGame();
            }
        }
    }

    private void drawPausedCard(Graphics2D g, GameEngine game, int w, int h) {
        int cardW = 390;
        int cardH = 210;
        int x = (w - cardW) / 2;
        int y = (h - cardH) / 2;
        drawGlassCard(g, x, y, cardW, cardH, new Color(100, 195, 255, 150));

        g.setFont(new Font(fontFamily, Font.BOLD, 34));
        g.setColor(new Color(242, 250, 255));
        drawCenteredString(g, "ПАУЗА", w / 2, y + 66);

        g.setFont(new Font(fontFamily, Font.PLAIN, 15));
        g.setColor(new Color(190, 222, 240));
        drawCenteredString(g, "P или ПРОБЕЛ — продолжить игру", w / 2, y + 114);
        drawCenteredString(g, "R — начать заново   •   C — камера", w / 2, y + 142);

        String modeLabel = game.isWrapWalls() ? "G — Границы: Порталы" : "G — Границы: Стены";
        g.setColor(new Color(145, 235, 210));
        drawCenteredString(g, modeLabel, w / 2, y + 174);
    }

    private void drawGameOverCard(Graphics2D g, GameEngine game, int w, int h) {
        int cardW = 430;
        int cardH = 264;
        int x = (w - cardW) / 2;
        int y = (h - cardH) / 2;
        drawGlassCard(g, x, y, cardW, cardH, new Color(255, 95, 110, 165));

        g.setFont(new Font(fontFamily, Font.BOLD, 32));
        g.setColor(new Color(255, 145, 155));
        drawCenteredString(g, "ИГРА ОКОНЧЕНА", w / 2, y + 60);

        if (game.isNewRecord()) {
            g.setFont(new Font(fontFamily, Font.BOLD, 14));
            g.setColor(new Color(255, 218, 85));
            drawCenteredString(g, "★  НОВЫЙ РЕКОРД!  ★", w / 2, y + 88);
        }

        g.setFont(new Font(fontFamily, Font.BOLD, 22));
        g.setColor(new Color(245, 250, 255));
        drawCenteredString(g, "Счёт: " + game.getScore() + "   •   Рекорд: " + game.getHighScore(), w / 2, y + 132);

        g.setFont(new Font(fontFamily, Font.PLAIN, 15));
        g.setColor(new Color(195, 215, 235));
        drawCenteredString(g, "Длина змейки: " + game.getSegmentCount(), w / 2, y + 164);

        int btnW = 280;
        int btnH = 42;
        int bx = (w - btnW) / 2;
        int by = y + 190;
        actionBtnRect.setBounds(bx, by, btnW, btnH);
        g.setPaint(new GradientPaint(bx, by, new Color(220, 75, 95, 220), bx + btnW, by + btnH, new Color(240, 120, 70, 220)));
        g.fillRoundRect(bx, by, btnW, btnH, 16, 16);
        g.setColor(new Color(255, 200, 195, 180));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(bx, by, btnW, btnH, 16, 16);

        g.setFont(new Font(fontFamily, Font.BOLD, 15));
        g.setColor(Color.WHITE);
        drawCenteredString(g, "ПРОБЕЛ / R — играть снова", w / 2, by + 27);
    }

    private void drawGlassPill(Graphics2D g, int x, int y, int w, int h, Color border) {
        RoundRectangle2D rr = new RoundRectangle2D.Float(x, y, w, h, 16, 16);
        g.setPaint(new GradientPaint(x, y, new Color(14, 22, 36, 200), x, y + h, new Color(10, 16, 28, 185)));
        g.fill(rr);
        g.setColor(border);
        g.setStroke(new BasicStroke(1.3f));
        g.draw(rr);
    }

    private void drawGlassCard(Graphics2D g, int x, int y, int w, int h, Color border) {
        RoundRectangle2D rr = new RoundRectangle2D.Float(x, y, w, h, 24, 24);
        g.setPaint(new GradientPaint(x, y, new Color(12, 20, 34, 228), x, y + h, new Color(8, 14, 24, 222)));
        g.fill(rr);
        g.setColor(border);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(rr);
    }

    private void drawCenteredString(Graphics2D g, String text, int centerX, int y) {
        int sw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, centerX - sw / 2, y);
    }

    private void drawRightString(Graphics2D g, String text, int rightX, int y) {
        int sw = g.getFontMetrics().stringWidth(text);
        g.drawString(text, rightX - sw, y);
    }

    @Override
    public void close() {
        glDeleteTextures(textureId);
        if (rgbaByteBuffer != null) {
            MemoryUtil.memFree(rgbaByteBuffer);
            rgbaByteBuffer = null;
        }
    }
}
