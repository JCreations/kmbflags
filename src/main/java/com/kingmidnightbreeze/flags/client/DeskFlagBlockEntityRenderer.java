package com.kingmidnightbreeze.flags.client;

import com.kingmidnightbreeze.flags.DeskFlagBlock;
import com.kingmidnightbreeze.flags.DeskFlagBlockEntity;
import com.kingmidnightbreeze.flags.KmbFlagsMod;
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
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class DeskFlagBlockEntityRenderer implements BlockEntityRenderer<DeskFlagBlockEntity, DeskFlagRenderState> {
    private static final Identifier STAND_WOOD_TEX = KmbFlagsMod.id("textures/block/stand_wood.png");
    private static final Identifier STAND_BRASS_TEX = KmbFlagsMod.id("textures/block/stand_brass.png");

    public DeskFlagBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public DeskFlagRenderState createRenderState() {
        return new DeskFlagRenderState();
    }

    @Override
    public void extractRenderState(
            DeskFlagBlockEntity be,
            DeskFlagRenderState state,
            float partialTick,
            Vec3 cameraPos,
            @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        BlockEntityRenderState.extractBase(be, state, crumblingOverlay);
        state.leftFlagId = be.getLeftFlagId();
        state.rightFlagId = be.getRightFlagId();
        BlockState bs = be.getBlockState();
        if (bs.getBlock() instanceof DeskFlagBlock dfb) {
            state.isDouble = dfb.isDouble();
        }
        if (bs.hasProperty(DeskFlagBlock.FACING)) {
            state.facing = bs.getValue(DeskFlagBlock.FACING);
        }
        Level level = be.getLevel();
        long gameTime = level != null ? level.getGameTime() : 0L;
        state.time = (gameTime % 24000L) + partialTick;
        state.posPhase = (be.getBlockPos().asLong() & 0xFFL) * 0.23f;
    }

    @Override
    public void submit(
            DeskFlagRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraRenderState
    ) {
        final int light = state.lightCoords;
        final int overlay = OverlayTexture.NO_OVERLAY;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.0f, 0.5f);

        float yRot = switch (state.facing) {
            case SOUTH -> 0.0f;
            case EAST -> 90.0f;
            case NORTH -> 180.0f;
            case WEST -> -90.0f;
            default -> 0.0f;
        };
        poseStack.rotateDegrees(Axis.YP, yRot);

        if (!state.isDouble) {
            // Single desk flag: upright/slightly tilted rod at center
            renderMiniStaffAndFlag(poseStack, collector, 0.0f, 0.09f, 0.0f, -10.0f, 1.0f,
                    state.leftFlagId, state.time, state.posPhase, light, overlay);
        } else {
            // Double desk flag: two crossed diplomatic mini-rods leaning symmetrically left & right!
            renderMiniStaffAndFlag(poseStack, collector, 0.04f, 0.09f, -0.015f, 22.0f, -1.0f,
                    state.leftFlagId, state.time, state.posPhase, light, overlay);
            renderMiniStaffAndFlag(poseStack, collector, -0.04f, 0.09f, 0.015f, -22.0f, 1.0f,
                    state.rightFlagId, state.time, state.posPhase + 1.1f, light, overlay);
        }

        poseStack.popPose();
    }

    private void renderMiniStaffAndFlag(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            float baseX,
            float baseY,
            float baseZ,
            float tiltDegZ,
            float flagDirX, // +1 extends right, -1 extends left
            String flagId,
            float time,
            float posPhase,
            int light,
            int overlay
    ) {
        final float rodHalf = 0.018f;
        final float rodLen = 0.62f;
        final float finHalf = 0.032f;

        poseStack.pushPose();
        poseStack.translate(baseX, baseY, baseZ);
        poseStack.rotateDegrees(Axis.ZP, tiltDegZ);

        // Miniature wooden staff
        collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(STAND_WOOD_TEX), (pose, consumer) ->
                emitBox(pose, consumer, -rodHalf, 0.0f, -rodHalf, rodHalf, rodLen, rodHalf,
                        0.05f, 0.05f, 0.95f, 0.95f, light, overlay)
        );

        // Miniature gold finial orb
        collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(STAND_BRASS_TEX), (pose, consumer) ->
                emitBox(pose, consumer, -finHalf, rodLen, -finHalf, finHalf, rodLen + 0.065f, finHalf,
                        0.05f, 0.05f, 0.95f, 0.95f, light, overlay)
        );

        // Miniature blocky draped desk flag (only if a flag is placed in this holder slot!)
        if (flagId != null && !flagId.isEmpty()) {
            Identifier tex = ClientFlagTextures.resolveTexture(flagId);
            RenderType rt = RenderTypes.entityCutoutCull(tex);

            final int strips = 4;
            final float flagLen = 0.38f;
            final float flagH = 0.25f;
            final float halfThick = 0.016f;
            final float topY = rodLen - 0.01f;

            collector.submitCustomGeometry(poseStack, rt, (pose, consumer) -> {
                float stripW = flagLen / strips;
                float overlap = 0.002f;

                for (int i = 0; i < strips; i++) {
                    float t = (float) i / (strips - 1);
                    float fold = (float) Math.sin(t * Math.PI * 1.8f) * 0.022f * t;
                    float sway = (float) Math.sin(time * 0.03f - i * 0.5f + posPhase) * 0.004f * t;
                    float zOff = (i == 0) ? 0.0f : (fold + sway);
                    float yDroop = -0.10f * t * t;

                    float d0 = rodHalf + i * stripW - (i > 0 ? overlap : 0.0f);
                    float d1 = rodHalf + (i + 1) * stripW + (i < strips - 1 ? overlap : 0.0f);

                    float x0, x1, u0, u1;
                    if (flagDirX >= 0.0f) {
                        x0 = d0;
                        x1 = d1;
                        u0 = (float) i / strips;
                        u1 = (float) (i + 1) / strips;
                    } else {
                        x0 = -d1;
                        x1 = -d0;
                        // Keep hoist (u=0) attached to the rod on the right (-d0 = x1) and fly (u=1) at outer left (-d1 = x0)
                        u0 = (float) (i + 1) / strips;
                        u1 = (float) i / strips;
                    }

                    float y1 = topY + yDroop;
                    float y0 = y1 - flagH;
                    float z0 = zOff - halfThick;
                    float z1 = zOff + halfThick;

                    emitBox(pose, consumer, x0, y0, z0, x1, y1, z1, u0, 0.0f, u1, 1.0f, light, overlay);
                }
            });
        }

        poseStack.popPose();
    }

    private static void emitBox(
            PoseStack.Pose pose,
            VertexConsumer consumer,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float u0, float v0, float u1, float v1,
            int light, int overlay
    ) {
        float cu0 = Math.max(0.004f, Math.min(0.996f, u0));
        float cu1 = Math.max(0.004f, Math.min(0.996f, u1));
        float cv0 = Math.max(0.004f, Math.min(0.996f, v0));
        float cv1 = Math.max(0.004f, Math.min(0.996f, v1));

        // Front (+Z)
        quad(pose, consumer, x0, y1, z1, cu0, cv0, x0, y0, z1, cu0, cv1, x1, y0, z1, cu1, cv1, x1, y1, z1, cu1, cv0, 0, 0, 1, light, overlay);
        // Back (-Z)
        quad(pose, consumer, x1, y1, z0, cu1, cv0, x1, y0, z0, cu1, cv1, x0, y0, z0, cu0, cv1, x0, y1, z0, cu0, cv0, 0, 0, -1, light, overlay);
        // Top (+Y)
        quad(pose, consumer, x0, y1, z0, cu0, cv0, x0, y1, z1, cu0, cv0, x1, y1, z1, cu1, cv0, x1, y1, z0, cu1, cv0, 0, 1, 0, light, overlay);
        // Bottom (-Y)
        quad(pose, consumer, x0, y0, z1, cu0, cv1, x0, y0, z0, cu0, cv1, x1, y0, z0, cu1, cv1, x1, y0, z1, cu1, cv1, 0, -1, 0, light, overlay);
        // Left (-X)
        quad(pose, consumer, x0, y1, z0, cu0, cv0, x0, y0, z0, cu0, cv1, x0, y0, z1, cu0, cv1, x0, y1, z1, cu0, cv0, -1, 0, 0, light, overlay);
        // Right (+X)
        quad(pose, consumer, x1, y1, z1, cu1, cv0, x1, y0, z1, cu1, cv1, x1, y0, z0, cu1, cv1, x1, y1, z0, cu1, cv0, 1, 0, 0, light, overlay);
    }

    private static void quad(
            PoseStack.Pose pose, VertexConsumer c,
            float x0, float y0, float z0, float u0, float v0,
            float x1, float y1, float z1, float u1, float v1,
            float x2, float y2, float z2, float u2, float v2,
            float x3, float y3, float z3, float u3, float v3,
            float nx, float ny, float nz, int light, int overlay
    ) {
        c.addVertex(pose, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(pose, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(pose, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u2, v2).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        c.addVertex(pose, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u3, v3).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }

    @Override
    public boolean shouldRender(DeskFlagBlockEntity be, Vec3 cameraPos) {
        return Vec3.atCenterOf(be.getBlockPos()).closerThan(cameraPos, 48.0);
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
