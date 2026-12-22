package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.DeskFlagUpdatePayload;
import com.kingmidnightbreeze.flags.FlagImageManager;
import com.kingmidnightbreeze.flags.FlagItem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class DeskFlagScreen extends Screen {
    private final BlockPos pos;
    private final boolean isDouble;
    private String leftFlagId;
    private String rightFlagId;
    private int activeSlot = 0; // 0 = left/single, 1 = right

    private List<String> availableFlags = new ArrayList<>();
    private int page = 0;
    private static final int PER_PAGE = 8;

    private Button slotLeftBtn;
    private Button slotRightBtn;
    private final List<Button> flagButtons = new ArrayList<>();
    private Button prevPageBtn;
    private Button nextPageBtn;

    public DeskFlagScreen(BlockPos pos, boolean isDouble, String leftFlagId, String rightFlagId) {
        super(Component.literal(isDouble ? "Double Desk Flag Holder" : "Desk Flag Holder"));
        this.pos = pos;
        this.isDouble = isDouble;
        this.leftFlagId = leftFlagId == null ? "" : leftFlagId;
        this.rightFlagId = rightFlagId == null ? "" : rightFlagId;
    }

    @Override
    protected void init() {
        this.availableFlags = collectAvailableFlags();
        this.flagButtons.clear();

        int cx = this.width / 2;
        int topY = this.height / 2 - 86;

        // Holder slot selector(s)
        if (isDouble) {
            this.slotLeftBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                activeSlot = 0;
                refreshLabels();
            }).bounds(cx - 122, topY + 22, 118, 20).build());

            this.slotRightBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                activeSlot = 1;
                refreshLabels();
            }).bounds(cx + 4, topY + 22, 118, 20).build());
        } else {
            this.slotLeftBtn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                activeSlot = 0;
                refreshLabels();
            }).bounds(cx - 90, topY + 22, 180, 20).build());
            this.slotRightBtn = null;
        }

        // 2x4 grid of available flags to place into the active holder slot
        int gridTop = topY + 58;
        for (int i = 0; i < PER_PAGE; i++) {
            final int slotIdx = i;
            int col = i % 2;
            int row = i / 2;
            int bx = cx - 122 + col * 126;
            int by = gridTop + row * 22;
            Button btn = this.addRenderableWidget(Button.builder(Component.empty(), b -> {
                int listIdx = page * PER_PAGE + slotIdx;
                if (listIdx >= 0 && listIdx < availableFlags.size()) {
                    setActiveSlotFlag(availableFlags.get(listIdx));
                }
            }).bounds(bx, by, 120, 18).build());
            this.flagButtons.add(btn);
        }

        // Bottom controls: Prev / Next / Remove / Done
        int botY = gridTop + 4 * 22 + 8;
        this.prevPageBtn = this.addRenderableWidget(Button.builder(Component.literal("< Prev"), b -> {
            if (page > 0) {
                page--;
                refreshLabels();
            }
        }).bounds(cx - 122, botY, 52, 20).build());

        this.nextPageBtn = this.addRenderableWidget(Button.builder(Component.literal("Next >"), b -> {
            if ((page + 1) * PER_PAGE < availableFlags.size()) {
                page++;
                refreshLabels();
            }
        }).bounds(cx - 66, botY, 52, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Remove"), b -> setActiveSlotFlag(""))
                .bounds(cx - 6, botY, 62, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> saveAndClose())
                .bounds(cx + 60, botY, 62, 20)
                .build());

        refreshLabels();
    }

    private List<String> collectAvailableFlags() {
        Set<String> set = new LinkedHashSet<>();
        // Include flags from player's inventory first so their carried flags appear at the top!
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            Inventory inv = mc.player.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack st = inv.getItem(i);
                if (st.getItem() instanceof FlagItem fi) {
                    String id = fi.getFlagId(st);
                    if (!id.isEmpty()) {
                        set.add(id);
                    }
                }
            }
        }
        // Plus all synced client textures & built-in flags
        set.addAll(ClientFlagTextures.getLoadedFlagIds());
        set.addAll(FlagImageManager.getAllFlagIds());
        return new ArrayList<>(set);
    }

    private void setActiveSlotFlag(String flagId) {
        if (activeSlot == 0) {
            leftFlagId = flagId;
        } else {
            rightFlagId = flagId;
        }
        // Immediately sync live preview to the desk stand!
        ClientPlayNetworking.send(new DeskFlagUpdatePayload(pos, leftFlagId, isDouble ? rightFlagId : ""));
        refreshLabels();
    }

    private void saveAndClose() {
        ClientPlayNetworking.send(new DeskFlagUpdatePayload(pos, leftFlagId, isDouble ? rightFlagId : ""));
        onClose();
    }

    private void refreshLabels() {
        String leftLabel = leftFlagId.isEmpty() ? "(Empty)" : leftFlagId;
        String rightLabel = rightFlagId.isEmpty() ? "(Empty)" : rightFlagId;

        if (isDouble) {
            slotLeftBtn.setMessage(Component.literal((activeSlot == 0 ? "[L] " : "L: ") + leftLabel));
            if (slotRightBtn != null) {
                slotRightBtn.setMessage(Component.literal((activeSlot == 1 ? "[R] " : "R: ") + rightLabel));
            }
        } else {
            slotLeftBtn.setMessage(Component.literal("Holder: " + leftLabel));
        }

        String currentSelected = (activeSlot == 0) ? leftFlagId : rightFlagId;
        for (int i = 0; i < flagButtons.size(); i++) {
            int listIdx = page * PER_PAGE + i;
            Button btn = flagButtons.get(i);
            if (listIdx < availableFlags.size()) {
                String id = availableFlags.get(listIdx);
                btn.active = true;
                btn.setMessage(Component.literal(id.equals(currentSelected) ? "> " + id + " <" : id));
            } else {
                btn.active = false;
                btn.setMessage(Component.literal(""));
            }
        }

        if (prevPageBtn != null) prevPageBtn.active = page > 0;
        if (nextPageBtn != null) nextPageBtn.active = (page + 1) * PER_PAGE < availableFlags.size();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int cx = this.width / 2;
        int topY = this.height / 2 - 86;
        graphics.fill(cx - 134, topY - 4, cx + 134, topY + 186, 0xCC18181E);
        graphics.centeredText(this.font, this.title, cx, topY + 5, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.literal("Select a flag to place in holder:"), cx, topY + 46, 0xFFBBBBCC);
        super.extractRenderState(graphics);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
