package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.FlagImageManager;
import com.kingmidnightbreeze.flags.FlagUploadPayload;
import com.kingmidnightbreeze.flags.KmbFlagsMod;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

public class FlagDesignerScreen extends Screen {
    private static final int CANVAS_W = 24;
    private static final int CANVAS_H = 16;
    private static final int PIXEL_SIZE = 10; // 240 x 160 px on screen

    private static final int[] PALETTE = {
        0xFFFFFFFF, // White
        0xFFC8C8C8, // Light Gray
        0xFF606060, // Dark Gray
        0xFF1A1A1A, // Black
        0xFFB22234, // Crimson
        0xFFE53935, // Red
        0xFFF56E00, // Providence Orange
        0xFFFFD700, // Gold
        0xFFFFEB3B, // Yellow
        0xFF7CB342, // Lime
        0xFF1B5E20, // Forest Green
        0xFF00897B, // Teal
        0xFF29B6F6, // Sky Blue
        0xFF00238B, // Royal Blue
        0xFF0D1B4C, // Navy
        0xFF6A1B9A, // Purple
        0xFFD81B60, // Magenta
        0xFF6D4C41, // Brown
        0xFFD7B899, // Tan
        0xFFF48FB1  // Pink
    };

    private enum Tool {
        BRUSH, FILL, PICK
    }

    private final int[] pixels = new int[CANVAS_W * CANVAS_H];
    private final String initialName;
    private int selectedColor = 0xFF00238B;
    private Tool activeTool = Tool.BRUSH;
    private boolean showGrid = true;

    private int canvasX;
    private int canvasY;
    private int paletteX;
    private int paletteY;

    private EditBox nameBox;
    private Button brushBtn;
    private Button fillBtn;
    private Button pickBtn;
    private Button gridBtn;

    public FlagDesignerScreen(String initialName) {
        super(Component.literal("Flag Designer"));
        this.initialName = (initialName == null || initialName.isEmpty()) ? "my_flag" : initialName;
        Arrays.fill(pixels, 0xFFFFFFFF);
    }

    @Override
    protected void init() {
        int totalW = CANVAS_W * PIXEL_SIZE; // 240
        int totalH = CANVAS_H * PIXEL_SIZE; // 160
        this.canvasX = (this.width - totalW) / 2 - 42;
        this.canvasY = (this.height - totalH) / 2 - 14;
        this.paletteX = this.canvasX + totalW + 12;
        this.paletteY = this.canvasY;

        int topRowY = this.canvasY - 24;
        this.nameBox = new EditBox(this.font, this.canvasX, topRowY, 150, 18, Component.literal("Flag Name"));
        this.nameBox.setMaxLength(32);
        this.nameBox.setValue(this.initialName);
        this.addRenderableWidget(this.nameBox);

        this.addRenderableWidget(Button.builder(Component.literal("Save & Give"), b -> saveAndUpload())
                .bounds(this.canvasX + 156, topRowY - 1, 84, 20)
                .build());

        // Tool buttons below canvas
        int toolY = this.canvasY + totalH + 8;
        this.brushBtn = this.addRenderableWidget(Button.builder(Component.literal("[Brush]"), b -> setTool(Tool.BRUSH))
                .bounds(this.canvasX, toolY, 54, 18)
                .build());
        this.fillBtn = this.addRenderableWidget(Button.builder(Component.literal("Fill"), b -> setTool(Tool.FILL))
                .bounds(this.canvasX + 58, toolY, 44, 18)
                .build());
        this.pickBtn = this.addRenderableWidget(Button.builder(Component.literal("Pick"), b -> setTool(Tool.PICK))
                .bounds(this.canvasX + 106, toolY, 44, 18)
                .build());
        this.gridBtn = this.addRenderableWidget(Button.builder(Component.literal("Grid: On"), b -> {
                    showGrid = !showGrid;
                    gridBtn.setMessage(Component.literal(showGrid ? "Grid: On" : "Grid: Off"));
                })
                .bounds(this.canvasX + 154, toolY, 54, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("Clear"), b -> Arrays.fill(pixels, 0xFFFFFFFF))
                .bounds(this.canvasX + 212, toolY, 44, 18)
                .build());

        // Quick template row
        int tmplY = toolY + 22;
        this.addRenderableWidget(Button.builder(Component.literal("Tri-V"), b -> applyVerticalTricolor())
                .bounds(this.canvasX, tmplY, 46, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("Tri-H"), b -> applyHorizontalTricolor())
                .bounds(this.canvasX + 50, tmplY, 46, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("Cross"), b -> applyNordicCross())
                .bounds(this.canvasX + 100, tmplY, 48, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("Canton"), b -> applyCanton())
                .bounds(this.canvasX + 152, tmplY, 52, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(this.canvasX + 208, tmplY, 48, 18)
                .build());

        updateToolLabels();
    }

    private void setTool(Tool tool) {
        this.activeTool = tool;
        updateToolLabels();
    }

    private void updateToolLabels() {
        if (brushBtn != null) brushBtn.setMessage(Component.literal(activeTool == Tool.BRUSH ? "[Brush]" : "Brush"));
        if (fillBtn != null) fillBtn.setMessage(Component.literal(activeTool == Tool.FILL ? "[Fill]" : "Fill"));
        if (pickBtn != null) pickBtn.setMessage(Component.literal(activeTool == Tool.PICK ? "[Pick]" : "Pick"));
    }

    private void applyVerticalTricolor() {
        for (int y = 0; y < CANVAS_H; y++) {
            for (int x = 0; x < CANVAS_W; x++) {
                int c = (x < 8) ? selectedColor : (x < 16 ? 0xFFFFFFFF : 0xFFB22234);
                pixels[y * CANVAS_W + x] = c;
            }
        }
    }

    private void applyHorizontalTricolor() {
        for (int y = 0; y < CANVAS_H; y++) {
            int c = (y < 5) ? selectedColor : (y < 11 ? 0xFFFFFFFF : 0xFFB22234);
            for (int x = 0; x < CANVAS_W; x++) {
                pixels[y * CANVAS_W + x] = c;
            }
        }
    }

    private void applyNordicCross() {
        for (int y = 0; y < CANVAS_H; y++) {
            for (int x = 0; x < CANVAS_W; x++) {
                boolean cross = (x >= 7 && x <= 9) || (y >= 7 && y <= 8);
                pixels[y * CANVAS_W + x] = cross ? 0xFFFFFFFF : selectedColor;
            }
        }
    }

    private void applyCanton() {
        for (int y = 0; y < CANVAS_H; y++) {
            for (int x = 0; x < CANVAS_W; x++) {
                if (x < 10 && y < 8) {
                    pixels[y * CANVAS_W + x] = selectedColor;
                } else {
                    pixels[y * CANVAS_W + x] = ((y & 1) == 0) ? 0xFFB22234 : 0xFFFFFFFF;
                }
            }
        }
    }

    private void saveAndUpload() {
        String rawName = nameBox != null ? nameBox.getValue() : initialName;
        String flagId = FlagImageManager.sanitizeId(rawName);
        if (flagId.isEmpty()) {
            flagId = "custom_flag_" + (System.currentTimeMillis() % 10000);
        }

        // Upscale 8x nearest-neighbor (24x16 -> 192x128) for razor-sharp pixel art flag
        int scale = 8;
        BufferedImage img = new BufferedImage(CANVAS_W * scale, CANVAS_H * scale, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < CANVAS_H; y++) {
            for (int x = 0; x < CANVAS_W; x++) {
                int argb = pixels[y * CANVAS_W + x];
                for (int sy = 0; sy < scale; sy++) {
                    for (int sx = 0; sx < scale; sx++) {
                        img.setRGB(x * scale + sx, y * scale + sy, argb);
                    }
                }
            }
        }

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "PNG", baos);
            ClientPlayNetworking.send(new FlagUploadPayload(flagId, baos.toByteArray()));
            onClose();
        } catch (Exception e) {
            KmbFlagsMod.LOGGER.error("Failed to encode drawn flag '{}'", flagId, e);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        // Dark translucent backdrop panel
        int panelX0 = canvasX - 10;
        int panelY0 = canvasY - 40;
        int panelX1 = paletteX + 86;
        int panelY1 = canvasY + CANVAS_H * PIXEL_SIZE + 56;
        graphics.fill(panelX0, panelY0, panelX1, panelY1, 0xCC18181E);

        graphics.centeredText(this.font, Component.literal("KMB Flag Designer"),
                (panelX0 + panelX1) / 2, panelY0 + 5, 0xFFFFFFFF);

        // Canvas border
        int totalW = CANVAS_W * PIXEL_SIZE;
        int totalH = CANVAS_H * PIXEL_SIZE;
        graphics.fill(canvasX - 2, canvasY - 2, canvasX + totalW + 2, canvasY + totalH + 2, 0xFFAAAAAA);

        // Draw 24x16 canvas pixels
        for (int y = 0; y < CANVAS_H; y++) {
            int py = canvasY + y * PIXEL_SIZE;
            for (int x = 0; x < CANVAS_W; x++) {
                int px = canvasX + x * PIXEL_SIZE;
                graphics.fill(px, py, px + PIXEL_SIZE, py + PIXEL_SIZE, pixels[y * CANVAS_W + x]);
            }
        }

        // Optional subtle grid
        if (showGrid) {
            for (int x = 1; x < CANVAS_W; x++) {
                int gx = canvasX + x * PIXEL_SIZE;
                graphics.fill(gx, canvasY, gx + 1, canvasY + totalH, 0x26000000);
            }
            for (int y = 1; y < CANVAS_H; y++) {
                int gy = canvasY + y * PIXEL_SIZE;
                graphics.fill(canvasX, gy, canvasX + totalW, gy + 1, 0x26000000);
            }
        }

        // Draw 4x5 color palette on the right
        int swatchSize = 18;
        int gap = 2;
        for (int i = 0; i < PALETTE.length; i++) {
            int col = i % 4;
            int row = i / 4;
            int sx = paletteX + col * (swatchSize + gap);
            int sy = paletteY + row * (swatchSize + gap);
            boolean isSelected = (PALETTE[i] == selectedColor);
            graphics.fill(sx - 1, sy - 1, sx + swatchSize + 1, sy + swatchSize + 1,
                    isSelected ? 0xFFFFFFFF : 0xFF3A3A44);
            graphics.fill(sx, sy, sx + swatchSize, sy + swatchSize, PALETTE[i]);
        }

        // Active color preview below palette
        int prevY = paletteY + 5 * (swatchSize + gap) + 6;
        graphics.text(this.font, "Active:", paletteX, prevY, 0xFFCCCCCC);
        graphics.fill(paletteX, prevY + 12, paletteX + 78, prevY + 30, 0xFFFFFFFF);
        graphics.fill(paletteX + 1, prevY + 13, paletteX + 77, prevY + 29, selectedColor);

        super.extractRenderState(graphics);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (handlePaletteClick(event.x(), event.y())) {
            return true;
        }
        if (handleCanvasInteraction(event.x(), event.y(), event.isRightMouse(), true)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (activeTool == Tool.BRUSH && handleCanvasInteraction(event.x(), event.y(), event.isRightMouse(), false)) {
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    private boolean handlePaletteClick(double mx, double my) {
        int swatchSize = 18;
        int gap = 2;
        for (int i = 0; i < PALETTE.length; i++) {
            int col = i % 4;
            int row = i / 4;
            int sx = paletteX + col * (swatchSize + gap);
            int sy = paletteY + row * (swatchSize + gap);
            if (mx >= sx && mx < sx + swatchSize && my >= sy && my < sy + swatchSize) {
                selectedColor = PALETTE[i];
                if (activeTool == Tool.PICK) {
                    setTool(Tool.BRUSH);
                }
                return true;
            }
        }
        return false;
    }

    private boolean handleCanvasInteraction(double mx, double my, boolean isRightClick, boolean isClick) {
        int gx = (int) Math.floor((mx - canvasX) / PIXEL_SIZE);
        int gy = (int) Math.floor((my - canvasY) / PIXEL_SIZE);
        if (gx < 0 || gx >= CANVAS_W || gy < 0 || gy >= CANVAS_H) {
            return false;
        }

        if (isRightClick) {
            pixels[gy * CANVAS_W + gx] = 0xFFFFFFFF;
            return true;
        }

        if (activeTool == Tool.PICK && isClick) {
            selectedColor = pixels[gy * CANVAS_W + gx];
            setTool(Tool.BRUSH);
            return true;
        }

        if (activeTool == Tool.FILL && isClick) {
            floodFill(gx, gy, selectedColor);
            return true;
        }

        pixels[gy * CANVAS_W + gx] = selectedColor;
        return true;
    }

    private void floodFill(int startX, int startY, int newColor) {
        int target = pixels[startY * CANVAS_W + startX];
        if (target == newColor) {
            return;
        }
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{startX, startY});
        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            int x = cur[0];
            int y = cur[1];
            if (x < 0 || x >= CANVAS_W || y < 0 || y >= CANVAS_H) continue;
            int idx = y * CANVAS_W + x;
            if (pixels[idx] != target) continue;
            pixels[idx] = newColor;
            queue.add(new int[]{x + 1, y});
            queue.add(new int[]{x - 1, y});
            queue.add(new int[]{x, y + 1});
            queue.add(new int[]{x, y - 1});
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
