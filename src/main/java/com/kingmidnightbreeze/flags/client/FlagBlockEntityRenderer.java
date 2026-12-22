package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.FlagBlock;
import com.kingmidnightbreeze.flags.FlagBlockEntity;
import com.kingmidnightbreeze.flags.FlagSize;
import com.kingmidnightbreeze.flags.KmbFlagsMod;
import com.kingmidnightbreeze.flags.WallFlagBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class FlagBlockEntityRenderer implements BlockEntityRenderer<FlagBlockEntity, FlagRenderState> {

    private static final Identifier STAND_WOOD_TEX = KmbFlagsMod.id("textures/block/stand_wood.png");
    private static final Identifier STAND_BRASS_TEX = KmbFlagsMod.id("textures/block/stand_brass.png");

    public FlagBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public FlagRenderState createRenderState() {
        return new FlagRenderState();
    }

    @Override
    public void extractRenderState(
            FlagBlockEntity be,
            FlagRenderState state,
            float partialTick,
            Vec3 cameraPos,
            @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        BlockEntityRenderState.extractBase(be, state, crumblingOverlay);
        state.flagId = be.getFlagId();
        state.flagSize = be.getFlagSize();
        state.hangOffset = be.getHangOffset();
        BlockState blockState = be.getBlockState();
        state.isWallFlag = blockState.getBlock() instanceof WallFlagBlock;
        if (state.isWallFlag && blockState.hasProperty(WallFlagBlock.FACING)) {
            state.facing = blockState.getValue(WallFlagBlock.FACING);
        } else {
            if (blockState.hasProperty(FlagBlock.FACING)) {
                state.facing = blockState.getValue(FlagBlock.FACING);
            }
            if (blockState.hasProperty(FlagBlock.MODE)) {
                state.mode = blockState.getValue(FlagBlock.MODE);
            }
        }
        Level level = be.getLevel();
        long gameTime = level != null ? level.getGameTime() : 0L;
        state.time = (gameTime % 24000L) + partialTick;
        state.posPhase = (be.getBlockPos().asLong() & 0xFFL) * 0.17f;
    }

    @Override
    public void submit(
            FlagRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraRenderState
    ) {
        Identifier texture = ClientFlagTextures.resolveTexture(state.flagId);
        RenderType renderType = RenderTypes.entityCutoutCull(texture);

        final FlagSize size = state.flagSize != null ? state.flagSize : FlagSize.SMALL;
        final int light = state.lightCoords;
        final int overlay = OverlayTexture.NO_OVERLAY;

        if (state.isWallFlag) {
            submitWallFlag(state, size, renderType, poseStack, collector, light, overlay);
            return;
        }

        switch (state.mode) {
            case HANGING -> submitHangingFlag(state, size, renderType, poseStack, collector, light, overlay);
            case STAND -> submitStandFlag(state, renderType, poseStack, collector, light, overlay);
            case POLE -> submitPoleFlag(state, size, renderType, poseStack, collector, light, overlay);
        }
    }

    /**
     * Renders a slanted 45-degree residential wall-mounted flag:
     * angled mahogany wooden staff + gold ball finial (auto-scaled to 3 sizes) +
     * blocky 3D flag hanging DOWNWARD under gravity from the angled pole and waving slowly.
     */
    private void submitWallFlag(
            FlagRenderState state,
            FlagSize size,
            RenderType flagRenderType,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int light,
            int overlay
    ) {
        // 3 residential sizes: Small, Medium, Large
        final float flagLength;
        final float flagHeight;
        final int gridRes;
        final float halfThick;
        final float waveAmp;
        final float waveSpeed;
        final float poleLen;

        if (size == FlagSize.SMALL) {
            flagLength = 1.0f;
            flagHeight = 0.67f;
            gridRes = 5;
            halfThick = 0.042f;
            waveAmp = 0.075f;
            waveSpeed = 0.045f;
            poleLen = 1.10f;
        } else if (size == FlagSize.LARGE_6X10 || size == FlagSize.HUGE_9X15 || size == FlagSize.COLOSSAL_12X20) {
            flagLength = 2.25f;
            flagHeight = 1.50f;
            gridRes = 9;
            halfThick = 0.068f;
            waveAmp = 0.145f;
            waveSpeed = 0.025f;
            poleLen = 2.05f;
        } else {
            // Medium (default residential size)
            flagLength = 1.50f;
            flagHeight = 1.00f;
            gridRes = 7;
            halfThick = 0.054f;
            waveAmp = 0.11f;
            waveSpeed = 0.034f;
            poleLen = 1.50f;
        }

        final float time = state.time;
        final float posPhase = state.posPhase;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);

        // Rotate so local +X points outward from the wall (state.facing), wall is at x = -0.5, +Y is UP
        float yRot = switch (state.facing) {
            case NORTH -> 90.0f;
            case WEST -> 180.0f;
            case SOUTH -> -90.0f;
            case EAST -> 0.0f;
            default -> 0.0f;
        };
        poseStack.rotateDegrees(Axis.YP, yRot);

        final float px0 = -0.42f;
        final float py0 = -0.02f;

        // 1 & 2. Angled mahogany wooden staff + gold ball finial tilted 45 deg outward & upward
        poseStack.translate(px0, py0, 0.0f);
        poseStack.rotateDegrees(Axis.ZP, -45.0f);

        final float poleHalf = 0.048f;
        collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(STAND_WOOD_TEX), (pose, consumer) ->
                emitCuboidStrip(pose, consumer,
                        -poleHalf, 0.0f, -poleHalf,
                        poleHalf, poleLen, poleHalf,
                        0.05f, 0.05f, 0.95f, 0.95f, light, overlay)
        );

        final float finHalf = 0.082f;
        collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(STAND_BRASS_TEX), (pose, consumer) ->
                emitCuboidStrip(pose, consumer,
                        -finHalf, poleLen, -finHalf,
                        finHalf, poleLen + 0.16f, finHalf,
                        0.05f, 0.05f, 0.95f, 0.95f, light, overlay)
        );

        // 3. Clean unbroken blocky strips (5 / 7 / 9) attached along the 45-deg pole that respond
        // dynamically to wind speed: drape deeper in low wind, lift & flap more in rain/storms!
        final float wind = ClientWindState.getSmoothedSpeed(); // 0.0 (calm) .. 1.0 (gale)
        final float windTime = ClientWindState.getWindTime();
        final float startX = poleHalf;
        final float topY = poleLen - 0.02f;
        // Low wind: only tucks in slightly while drooping more & settling into soft left-right folds;
        // High wind (80-90%+): lifts outward & flaps more!
        final float effectiveOut = flagLength * (0.62f + 0.24f * wind);
        final float gravityDroop = flagLength * (0.78f - 0.48f * wind);
        final float dynAmp = waveAmp * (0.22f + 1.50f * wind);
        final float calm = Math.max(0.0f, 1.0f - wind * 1.8f);

        collector.submitCustomGeometry(poseStack, flagRenderType, (pose, consumer) -> {
            float stripW = effectiveOut / gridRes;
            float xOverlap = 0.003f;
            float maxStepZ = halfThick * 1.40f;

            float prevZ = 0.0f;
            for (int i = 0; i < gridRes; i++) {
                float t = gridRes > 1 ? (float) i / (gridRes - 1) : 0.0f;
                float phase = windTime * waveSpeed - i * 0.55f + posPhase;

                // Natural relaxed left-right S-folds when sitting still in calm air
                float calmFold = (float) Math.sin(t * Math.PI * 2.2f + posPhase * 0.5f)
                        * (waveAmp * 0.90f) * calm * (0.25f + 0.75f * t);
                float dynamicWave = (float) (Math.sin(phase) * dynAmp
                        + Math.sin(phase * 1.6f) * (dynAmp * 0.18f)) * t;
                float rawZ = calmFold + dynamicWave;

                float zOff;
                if (i == 0) {
                    zOff = 0.0f;
                } else {
                    float dz = rawZ - prevZ;
                    zOff = prevZ + Math.max(-maxStepZ, Math.min(maxStepZ, dz));
                }
                prevZ = zOff;

                // Gravity pulls each strip downward in world -Y (which is -Y in the 45-deg pole frame)
                float yDroop = -gravityDroop * (float) Math.pow(t, 1.15);
                float yRipple = (float) Math.cos(phase) * (0.022f * flagHeight * (0.4f + 0.8f * wind)) * t;

                float x0 = startX + i * stripW - (i > 0 ? xOverlap : 0.0f);
                float x1 = startX + (i + 1) * stripW + (i < gridRes - 1 ? xOverlap : 0.0f);
                float y1 = topY + yDroop + yRipple;
                float y0 = y1 - flagHeight;
                float z0 = zOff - halfThick;
                float z1 = zOff + halfThick;

                float u0 = (float) i / gridRes;
                float u1 = (float) (i + 1) / gridRes;

                emitCuboidStrip(pose, consumer, x0, y0, z0, x1, y1, z1, u0, 0.0f, u1, 1.0f, light, overlay);
            }
        });

        poseStack.popPose();
    }

    /**
     * Renders a blocky ceremonial indoor flag gathered under the gold eagle, bowing out
     * on one side and sweeping gracefully across the front of the mahogany staff to the
     * opposite side, tapering to a point just above the brass pedestal.
     */
    private void submitStandFlag(
            FlagRenderState state,
            RenderType renderType,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int light,
            int overlay
    ) {
        final float halfThick = 0.036f;
        final float time = state.time;
        final float posPhase = state.posPhase;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);

        // Front of the draped stand faces state.facing
        float yRot = switch (state.facing) {
            case SOUTH -> 0.0f;
            case EAST -> 90.0f;
            case NORTH -> 180.0f;
            case WEST -> -90.0f;
            default -> 0.0f;
        };
        poseStack.rotateDegrees(Axis.YP, yRot);

        final float topY = 0.6875f; // right below the gold eagle collar
        final float tinySway = (float) Math.sin(time * 0.025f + posPhase) * 0.008f;

        // 6 clean unbroken blocky strips with clean Z-separation between back fold (0-2)
        // and front sweeping fold (3-5) so they never clip into each other.
        // Each entry: { centerX, centerZ, yTopOffset, stripHeight, widthX }
        final float[][] profile = {
            { 0.07f,  0.04f,  0.00f, 0.86f, 0.15f}, // Strip 0: gathered tight at top-right under eagle
            { 0.18f,  0.07f, -0.12f, 0.98f, 0.17f}, // Strip 1: bows outward right-back
            { 0.26f,  0.12f, -0.26f, 1.08f, 0.16f}, // Strip 2: outer right fold turn
            { 0.14f,  0.18f, -0.42f, 1.18f, 0.19f}, // Strip 3: front sweep (cleanly in front of Strip 1!)
            {-0.04f,  0.15f, -0.54f, 1.14f, 0.20f}, // Strip 4: front sweep across pole (cleanly in front of Strip 0!)
            {-0.20f,  0.09f, -0.64f, 1.02f, 0.18f}  // Strip 5: lower-left tail dipping down near brass base
        };

        collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            int strips = profile.length;
            for (int i = 0; i < strips; i++) {
                float t = (float) i / (strips - 1);
                float cx = profile[i][0];
                float cz = profile[i][1] + tinySway * t;
                float y1 = topY + profile[i][2];
                float y0 = y1 - profile[i][3];
                float hw = profile[i][4] * 0.5f;

                float x0 = cx - hw;
                float x1 = cx + hw;
                float z0 = cz - halfThick;
                float z1 = cz + halfThick;

                float u0 = (float) i / strips;
                float u1 = (float) (i + 1) / strips;

                emitCuboidStrip(pose, consumer, x0, y0, z0, x1, y1, z1, u0, 0.0f, u1, 1.0f, light, overlay);
            }
        });

        poseStack.popPose();
    }

    private void submitHangingFlag(
            FlagRenderState state,
            FlagSize size,
            RenderType renderType,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int light,
            int overlay
    ) {
        final int strips = size.strips;
        // Rotated vertically: width = flagHeight, hanging drop length = flagLength
        final float bannerWidth = size.height;
        final float bannerDrop = size.length;
        final float halfThick = size.halfThickness * 0.85f;
        final float time = state.time;
        final float posPhase = state.posPhase;

        poseStack.pushPose();
        // Center on odd or even horizontal pole-set
        if (state.facing == Direction.NORTH || state.facing == Direction.SOUTH) {
            poseStack.translate(0.5f + state.hangOffset, 0.5f, 0.5f);
        } else {
            poseStack.translate(0.5f, 0.5f, 0.5f + state.hangOffset);
        }

        // Orient so local +Z faces state.facing (toward viewer) and local X runs along the horizontal crossbar
        float yRot = switch (state.facing) {
            case SOUTH -> 0.0f;
            case EAST -> 90.0f;
            case NORTH -> 180.0f;
            case WEST -> -90.0f;
            default -> 0.0f;
        };
        poseStack.rotateDegrees(Axis.YP, yRot);

        // Top of hanging flag touches the bottom of the horizontal crossbar in the block above
        final float topY = 0.875f;
        final float x0 = -bannerWidth * 0.5f;
        final float x1 = bannerWidth * 0.5f;

        // Mostly static indoor feel: very slight, slow gentle air draft sway
        final float indoorAmp = size.waveAmplitude * 0.12f;
        final float indoorSpeed = size.waveSpeed * 0.40f;

        collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            float stripH = bannerDrop / strips;
            float yOverlap = 0.002f;
            float maxStepZ = halfThick * 1.25f;

            float prevZ = 0.0f;
            for (int i = 0; i < strips; i++) {
                float t = strips > 1 ? (float) i / (strips - 1) : 0.0f;
                float phase = time * indoorSpeed - i * 0.35f + posPhase;
                float rawZ = (float) Math.sin(phase) * indoorAmp * t;

                float zOff;
                if (i == 0) {
                    zOff = 0.0f;
                } else {
                    float dz = rawZ - prevZ;
                    zOff = prevZ + Math.max(-maxStepZ, Math.min(maxStepZ, dz));
                }
                prevZ = zOff;

                float y1 = topY - i * stripH + (i > 0 ? yOverlap : 0.0f);
                float y0 = topY - (i + 1) * stripH - (i < strips - 1 ? yOverlap : 0.0f);
                float z0 = zOff - halfThick;
                float z1 = zOff + halfThick;

                // Flag Code: hoist (u=0) at TOP, fly (u=1) at BOTTOM;
                // top-left (u=0, v=0) stays in the viewer's TOP-LEFT honor spot on BOTH front & back!
                float uTop = (float) i / strips;
                float uBot = (float) (i + 1) / strips;

                emitHangingCuboidStrip(pose, consumer, x0, y0, z0, x1, y1, z1, uTop, uBot, 0.004f, 0.996f, light, overlay);
            }
        });

        poseStack.popPose();
    }

    private void submitPoleFlag(
            FlagRenderState state,
            FlagSize size,
            RenderType renderType,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int light,
            int overlay
    ) {
        final int strips = size.strips;
        final float flagLength = size.length;
        final float flagHeight = size.height;
        final float halfThick = size.halfThickness;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.5f, 0.5f);

        // Weathervane freely with the global server wind direction
        poseStack.rotateDegrees(Axis.YP, ClientWindState.getSmoothedYaw());

        final float startX = 0.125f;
        final float topY = 0.5f;
        final float wind = ClientWindState.getSmoothedSpeed(); // 0.0 (calm) .. 1.0 (storm gale)
        final float windTime = ClientWindState.getWindTime();
        final float posPhase = state.posPhase;

        // Wind speed physics:
        // Low wind -> only shrinks slightly (~12%), droops heavily & settles into natural left-right S-folds;
        // High wind (rain/thunder 80-90%) -> lifts taut & flaps vigorously!
        final float effectiveLength = flagLength * (0.88f + 0.14f * wind);
        final float windDroopScale = 1.75f - 1.45f * wind; // 1.75x droop in calm air -> 0.30x in storm!
        final float windAmpScale = 0.22f + 1.55f * wind;
        final float calm = Math.max(0.0f, 1.0f - wind * 1.8f);

        // Organic, non-repeating wind lull/gust factor so heavy flags randomly droop deeper & lift back up
        final float gustTime = windTime * (size.waveSpeed * 0.42f) + posPhase * 1.37f;
        final float lull = 0.5f
                + 0.25f * (float) Math.sin(gustTime * 0.71f)
                + 0.15f * (float) Math.sin(gustTime * 1.29f + 2.1f)
                + 0.10f * (float) Math.sin(gustTime * 2.17f + 4.3f);
        final float dynamicDroop = size.droop * windDroopScale * (0.85f + 0.60f * lull);
        final float dynWaveAmp = size.waveAmplitude * windAmpScale;

        collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
            float stripW = effectiveLength / strips;
            float xOverlap = 0.002f;
            float maxStepZ = halfThick * 1.48f;

            float prevZ = 0.0f;
            for (int i = 0; i < strips; i++) {
                float t = strips > 1 ? (float) i / (strips - 1) : 0.0f;
                float phase = windTime * size.waveSpeed - i * size.phaseStep + posPhase;

                // Relaxed left-right S-curve folds when sitting still in low/zero wind
                float calmFold = (float) Math.sin(t * Math.PI * 2.45f + posPhase * 0.5f)
                        * (size.waveAmplitude * 0.95f) * calm * (0.25f + 0.75f * t);
                float dynamicWave = (float) (Math.sin(phase) * dynWaveAmp
                        + Math.sin(phase * 1.7f) * (dynWaveAmp * 0.22f)) * t;
                float rawZ = calmFold + dynamicWave;

                float zOff;
                if (i == 0) {
                    zOff = 0.0f;
                } else {
                    float dz = rawZ - prevZ;
                    zOff = prevZ + Math.max(-maxStepZ, Math.min(maxStepZ, dz));
                }
                prevZ = zOff;

                float stripSagVariation = (float) (Math.sin(gustTime * 1.63f - i * 0.47f)
                        + 0.5f * Math.sin(gustTime * 2.41f - i * 0.83f)) * (size.droop * windDroopScale * 0.10f) * t * t;
                float gravityDroop = -(dynamicDroop * t * t) + stripSagVariation;
                float verticalRipple = (float) Math.cos(phase) * (0.03f * flagHeight * (0.4f + 0.9f * wind)) * t;
                float yOff = gravityDroop + verticalRipple;

                float x0 = startX + i * stripW - (i > 0 ? xOverlap : 0.0f);
                float x1 = startX + (i + 1) * stripW + (i < strips - 1 ? xOverlap : 0.0f);
                float y1 = topY + yOff;
                float y0 = y1 - flagHeight;
                float z0 = zOff - halfThick;
                float z1 = zOff + halfThick;

                float u0 = (float) i / strips;
                float u1 = (float) (i + 1) / strips;
                float v0 = 0.0f;
                float v1 = 1.0f;

                emitCuboidStrip(pose, consumer, x0, y0, z0, x1, y1, z1, u0, v0, u1, v1, light, overlay);
            }
        });

        poseStack.popPose();
    }

    private static void emitHangingCuboidStrip(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float uTop, float uBot,
            float vLeft, float vRight,
            int light, int overlay
    ) {
        // Inset UVs slightly away from 0.0 / 1.0 to prevent GL_REPEAT wrap bleeding on edges
        float uT = Math.max(0.004f, Math.min(0.996f, uTop));
        float uB = Math.max(0.004f, Math.min(0.996f, uBot));
        float vL = Math.max(0.004f, Math.min(0.996f, vLeft));
        float vR = Math.max(0.004f, Math.min(0.996f, vRight));

        // Front (+Z): viewer's top-left is (x0, y1) -> (uT, vL) [Honor Spot!]
        quad(pose, consumer,
                x0, y1, z1, uT, vL,
                x0, y0, z1, uB, vL,
                x1, y0, z1, uB, vR,
                x1, y1, z1, uT, vR,
                0f, 0f, 1f, light, overlay);

        // Back (-Z): back viewer's top-left is (x1, y1) -> (uT, vL) [Honor Spot on both sides!]
        quad(pose, consumer,
                x1, y1, z0, uT, vL,
                x1, y0, z0, uB, vL,
                x0, y0, z0, uB, vR,
                x0, y1, z0, uT, vR,
                0f, 0f, -1f, light, overlay);

        // Top (+Y)
        quad(pose, consumer,
                x0, y1, z0, uT, vL,
                x0, y1, z1, uT, vL,
                x1, y1, z1, uT, vR,
                x1, y1, z0, uT, vR,
                0f, 1f, 0f, light, overlay);

        // Bottom (-Y)
        quad(pose, consumer,
                x0, y0, z1, uB, vL,
                x0, y0, z0, uB, vL,
                x1, y0, z0, uB, vR,
                x1, y0, z1, uB, vR,
                0f, -1f, 0f, light, overlay);

        // Left edge (-X)
        quad(pose, consumer,
                x0, y1, z0, uT, vL,
                x0, y0, z0, uB, vL,
                x0, y0, z1, uB, vL,
                x0, y1, z1, uT, vL,
                -1f, 0f, 0f, light, overlay);

        // Right edge (+X)
        quad(pose, consumer,
                x1, y1, z1, uT, vR,
                x1, y0, z1, uB, vR,
                x1, y0, z0, uB, vR,
                x1, y1, z0, uT, vR,
                1f, 0f, 0f, light, overlay);
    }

    private static void emitCuboidStrip(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float u0, float v0, float u1, float v1,
            int light, int overlay
    ) {
        // Inset UVs slightly away from 0.0 / 1.0 to prevent GL_REPEAT wrap bleeding on edges
        float cu0 = Math.max(0.004f, Math.min(0.996f, u0));
        float cu1 = Math.max(0.004f, Math.min(0.996f, u1));
        float cv0 = Math.max(0.004f, Math.min(0.996f, v0));
        float cv1 = Math.max(0.004f, Math.min(0.996f, v1));

        // Front (+Z)
        quad(pose, consumer,
                x0, y1, z1, cu0, cv0,
                x0, y0, z1, cu0, cv1,
                x1, y0, z1, cu1, cv1,
                x1, y1, z1, cu1, cv0,
                0f, 0f, 1f, light, overlay);

        // Back (-Z) — hoist stays at pole on both sides
        quad(pose, consumer,
                x1, y1, z0, cu1, cv0,
                x1, y0, z0, cu1, cv1,
                x0, y0, z0, cu0, cv1,
                x0, y1, z0, cu0, cv0,
                0f, 0f, -1f, light, overlay);

        // Top (+Y)
        quad(pose, consumer,
                x0, y1, z0, cu0, cv0,
                x0, y1, z1, cu0, cv0,
                x1, y1, z1, cu1, cv0,
                x1, y1, z0, cu1, cv0,
                0f, 1f, 0f, light, overlay);

        // Bottom (-Y)
        quad(pose, consumer,
                x0, y0, z1, cu0, cv1,
                x0, y0, z0, cu0, cv1,
                x1, y0, z0, cu1, cv1,
                x1, y0, z1, cu1, cv1,
                0f, -1f, 0f, light, overlay);

        // Hoist side (-X)
        quad(pose, consumer,
                x0, y1, z0, cu0, cv0,
                x0, y0, z0, cu0, cv1,
                x0, y0, z1, cu0, cv1,
                x0, y1, z1, cu0, cv0,
                -1f, 0f, 0f, light, overlay);

        // Fly side (+X)
        quad(pose, consumer,
                x1, y1, z1, cu1, cv0,
                x1, y0, z1, cu1, cv1,
                x1, y0, z0, cu1, cv1,
                x1, y1, z0, cu1, cv0,
                1f, 0f, 0f, light, overlay);
    }

    private static void quad(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0, float u0, float v0,
            float x1, float y1, float z1, float u1, float v1,
            float x2, float y2, float z2, float u2, float v2,
            float x3, float y3, float z3, float u3, float v3,
            float nx, float ny, float nz,
            int light, int overlay
    ) {
        vertex(pose, consumer, x0, y0, z0, u0, v0, nx, ny, nz, light, overlay);
        vertex(pose, consumer, x1, y1, z1, u1, v1, nx, ny, nz, light, overlay);
        vertex(pose, consumer, x2, y2, z2, u2, v2, nx, ny, nz, light, overlay);
        vertex(pose, consumer, x3, y3, z3, u3, v3, nx, ny, nz, light, overlay);
    }

    private static void vertex(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x, float y, float z,
            float u, float v,
            float nx, float ny, float nz,
            int light, int overlay
    ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    @Override
    public boolean shouldRender(FlagBlockEntity be, Vec3 cameraPos) {
        BlockState state = be.getBlockState();
        FlagSize size = be.getFlagSize();
        double maxDist;
        if (state.getBlock() instanceof WallFlagBlock) {
            maxDist = (size == FlagSize.LARGE_6X10 || size == FlagSize.HUGE_9X15 || size == FlagSize.COLOSSAL_12X20)
                    ? 128.0 : 64.0;
        } else if (state.hasProperty(FlagBlock.MODE) && state.getValue(FlagBlock.MODE) == FlagBlock.FlagMode.STAND) {
            maxDist = 64.0;
        } else if (size == FlagSize.SMALL || size == FlagSize.MEDIUM_3X5) {
            maxDist = 128.0;
        } else {
            // Giant 6x10, 9x15, and 12x20 flags stay visible from afar
            maxDist = 256.0;
        }
        return Vec3.atCenterOf(be.getBlockPos()).closerThan(cameraPos, maxDist);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
