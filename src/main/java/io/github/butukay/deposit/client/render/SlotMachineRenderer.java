package io.github.butukay.deposit.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.butukay.deposit.DepositMod;
import io.github.butukay.deposit.block.SlotMachineBlock;
import io.github.butukay.deposit.block.SlotMachineBlockEntity;
import io.github.butukay.deposit.slot.SlotRules;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

public final class SlotMachineRenderer implements BlockEntityRenderer<SlotMachineBlockEntity> {
    private static final ResourceLocation REEL_STRIP = new ResourceLocation(DepositMod.MOD_ID, "textures/block/slot_reel_strip.png");
    private static final ResourceLocation LEVER_TEX = new ResourceLocation(DepositMod.MOD_ID, "textures/block/slot_machine_lever.png");
    private static final float[] REEL_SPEEDS = {0.82f, 1.05f, 1.28f};
    private static final float PX = 1.0f / 16.0f;

    private final ItemRenderer itemRenderer;

    public SlotMachineRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(SlotMachineBlockEntity be, float partialTicks, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Direction facing = be.getBlockState().hasProperty(SlotMachineBlock.FACING)
                ? be.getBlockState().getValue(SlotMachineBlock.FACING) : Direction.NORTH;
        Level level = be.getLevel();
        int frontLight = level != null
                ? LevelRenderer.getLightColor(level, be.getBlockPos().relative(facing))
                : packedLight;

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.0f, 0.5f);
        float yRot = switch (facing) {
            case EAST -> -90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 90.0f;
            default -> 0.0f;
        };
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));

        // 1. Live 3D spinning reels
        renderReels(be, partialTicks, poseStack, bufferSource, frontLight);

        // 2. Live 3D animated side lever on player's right
        renderLever(be, partialTicks, poseStack, bufferSource, frontLight);

        // 3. Mini 3D preview of loaded stake sitting on console shelf
        ItemStack stake = be.stake();
        if (!stake.isEmpty() && !be.isSpinning()) {
            float bobPhase = level != null ? (level.getGameTime() + partialTicks) : 0f;
            float bob = (float) Math.sin(bobPhase * 0.12f) * 0.015f;
            poseStack.pushPose();
            poseStack.translate(0.0f, 5.7f * PX + bob, -7.2f * PX);
            poseStack.mulPose(Axis.YP.rotationDegrees(bobPhase * 2.5f));
            poseStack.scale(0.24f, 0.24f, 0.24f);
            itemRenderer.renderStatic(stake, ItemDisplayContext.FIXED, frontLight, OverlayTexture.NO_OVERLAY,
                    poseStack, bufferSource, level, (int) be.getBlockPos().asLong());
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void renderReels(SlotMachineBlockEntity be, float partialTicks, PoseStack poseStack,
                                    MultiBufferSource bufferSource, int frontLight) {
        int displayed = be.displayedReels();
        int r0 = SlotRules.reel(displayed, 0);
        int r1 = SlotRules.reel(displayed, 1);
        int r2 = SlotRules.reel(displayed, 2);
        boolean spinning = be.isSpinning();
        float spinTime = spinning ? be.spinTick() + partialTicks : 0f;
        int revealed = be.revealed();
        boolean flashingWin = !spinning && be.winFlashTicks() > 0 && be.lastWinMultiplier() > 0;
        boolean jackpot = be.lastWinMultiplier() >= 10;

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entitySolid(REEL_STRIP));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f norm = pose.normal();

        float z = -6.08f * PX;
        float yMin = 6.2f * PX;
        float yMax = 11.8f * PX;
        float[] leftEdges = {5.7f * PX, 1.8f * PX, -2.1f * PX};
        float[] rightEdges = {2.1f * PX, -1.8f * PX, -5.7f * PX};
        int[] symbols = {r0, r1, r2};

        for (int r = 0; r < 3; r++) {
            boolean reelSpinning = spinning && r >= revealed;
            float symbolPos = reelSpinning
                    ? (spinTime * REEL_SPEEDS[r] + r * 2.1f) % SlotRules.SYMBOLS
                    : symbols[r];
            float vCenter = (symbolPos + 0.5f) / (float) SlotRules.SYMBOLS;
            float vHalf = 0.72f / (float) SlotRules.SYMBOLS;
            float vTop = vCenter - vHalf;
            float vBot = vCenter + vHalf;

            boolean winGlow = flashingWin && isWinningReel(r, r0, r1, r2);
            int light = winGlow ? LightTexture.FULL_BRIGHT : frontLight;
            int centerColor = winGlow ? (jackpot ? 0xfffff2a8 : 0xffd2ffd9) : 0xffffffff;
            int edgeColor = winGlow ? (jackpot ? 0xffd9bd6c : 0xff9bd4a4) : 0xffb8b4a8;

            drawWrappedReelQuad(mat, norm, buffer, leftEdges[r], rightEdges[r], yMin, yMax, z, vTop, vBot, centerColor, edgeColor, light);
        }
    }

    private static boolean isWinningReel(int index, int r0, int r1, int r2) {
        if (r0 == r1 && r1 == r2) return true;
        return switch (index) {
            case 0 -> r0 == r1 || r0 == r2;
            case 1 -> r1 == r0 || r1 == r2;
            default -> r2 == r0 || r2 == r1;
        };
    }

    private static void drawWrappedReelQuad(
            Matrix4f mat, Matrix3f norm, VertexConsumer buffer,
            float xLeft, float xRight, float yMin, float yMax, float z,
            float vTop, float vBot, int centerColor, int edgeColor, int light
    ) {
        float start = vTop - (float) Math.floor(vTop);
        float span = vBot - vTop;
        float end = start + span;
        if (end <= 1.0f) {
            float yMid = (yMin + yMax) * 0.5f;
            float vMid = (start + end) * 0.5f;
            frontQuad(mat, norm, buffer, xLeft, xRight, yMid, yMax, z, start, vMid, edgeColor, centerColor, light);
            frontQuad(mat, norm, buffer, xLeft, xRight, yMin, yMid, z, vMid, end, centerColor, edgeColor, light);
        } else {
            float frac = (1.0f - start) / span;
            float ySplit = yMax - (yMax - yMin) * frac;
            frontQuad(mat, norm, buffer, xLeft, xRight, ySplit, yMax, z, start, 1.0f, edgeColor, centerColor, light);
            frontQuad(mat, norm, buffer, xLeft, xRight, yMin, ySplit, z, 0.0f, end - 1.0f, centerColor, edgeColor, light);
        }
    }

    private static void frontQuad(
            Matrix4f mat, Matrix3f norm, VertexConsumer buffer,
            float xLeft, float xRight, float yMin, float yMax, float z,
            float vTop, float vBot, int topColor, int botColor, int light
    ) {
        vertex(mat, norm, buffer, xLeft, yMax, z, topColor, 0.0f, vTop, light, 0, 0, -1);
        vertex(mat, norm, buffer, xLeft, yMin, z, botColor, 0.0f, vBot, light, 0, 0, -1);
        vertex(mat, norm, buffer, xRight, yMin, z, botColor, 1.0f, vBot, light, 0, 0, -1);
        vertex(mat, norm, buffer, xRight, yMax, z, topColor, 1.0f, vTop, light, 0, 0, -1);
    }

    private static void renderLever(SlotMachineBlockEntity be, float partialTicks, PoseStack poseStack,
                                    MultiBufferSource bufferSource, int light) {
        float leverProgress = 0f;
        if (be.leverTicks() > 0) {
            float elapsed = (SlotMachineBlockEntity.LEVER_ANIM_TICKS - be.leverTicks() + partialTicks)
                    / (float) SlotMachineBlockEntity.LEVER_ANIM_TICKS;
            if (elapsed < 0.35f) {
                float t = elapsed / 0.35f;
                leverProgress = 1f - (1f - t) * (1f - t);
            } else {
                float t = Math.min(1f, (elapsed - 0.35f) / 0.65f);
                leverProgress = (1f - t) * (1f - t);
            }
        }

        poseStack.pushPose();
        poseStack.translate(-7.5f * PX, 7.5f * PX, 0.5f * PX);
        poseStack.mulPose(Axis.XP.rotationDegrees(-leverProgress * 95.0f));

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entitySolid(LEVER_TEX));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f norm = pose.normal();

        drawBox(mat, norm, buffer, -0.45f * PX, 0.0f, -0.45f * PX, 0.45f * PX, 5.8f * PX, 0.45f * PX,
                0.25f, 0.56f, 0.62f, 0.94f, light);
        drawBox(mat, norm, buffer, -1.1f * PX, 5.4f * PX, -1.1f * PX, 1.1f * PX, 7.6f * PX, 1.1f * PX,
                0.06f, 0.06f, 0.94f, 0.44f, light);

        poseStack.popPose();
    }

    private static void drawBox(
            Matrix4f mat, Matrix3f norm, VertexConsumer b,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float u0, float v0, float u1, float v1, int light
    ) {
        int white = 0xffffffff;
        // North (-Z)
        vertex(mat, norm, b, x1, y1, z0, white, u0, v0, light, 0, 0, -1);
        vertex(mat, norm, b, x1, y0, z0, white, u0, v1, light, 0, 0, -1);
        vertex(mat, norm, b, x0, y0, z0, white, u1, v1, light, 0, 0, -1);
        vertex(mat, norm, b, x0, y1, z0, white, u1, v0, light, 0, 0, -1);
        // South (+Z)
        vertex(mat, norm, b, x0, y1, z1, white, u0, v0, light, 0, 0, 1);
        vertex(mat, norm, b, x0, y0, z1, white, u0, v1, light, 0, 0, 1);
        vertex(mat, norm, b, x1, y0, z1, white, u1, v1, light, 0, 0, 1);
        vertex(mat, norm, b, x1, y1, z1, white, u1, v0, light, 0, 0, 1);
        // West (-X)
        vertex(mat, norm, b, x0, y1, z0, white, u0, v0, light, -1, 0, 0);
        vertex(mat, norm, b, x0, y0, z0, white, u0, v1, light, -1, 0, 0);
        vertex(mat, norm, b, x0, y0, z1, white, u1, v1, light, -1, 0, 0);
        vertex(mat, norm, b, x0, y1, z1, white, u1, v0, light, -1, 0, 0);
        // East (+X)
        vertex(mat, norm, b, x1, y1, z1, white, u0, v0, light, 1, 0, 0);
        vertex(mat, norm, b, x1, y0, z1, white, u0, v1, light, 1, 0, 0);
        vertex(mat, norm, b, x1, y0, z0, white, u1, v1, light, 1, 0, 0);
        vertex(mat, norm, b, x1, y1, z0, white, u1, v0, light, 1, 0, 0);
        // Up (+Y)
        vertex(mat, norm, b, x0, y1, z0, white, u0, v0, light, 0, 1, 0);
        vertex(mat, norm, b, x0, y1, z1, white, u0, v1, light, 0, 1, 0);
        vertex(mat, norm, b, x1, y1, z1, white, u1, v1, light, 0, 1, 0);
        vertex(mat, norm, b, x1, y1, z0, white, u1, v0, light, 0, 1, 0);
        // Down (-Y)
        vertex(mat, norm, b, x0, y0, z1, white, u0, v0, light, 0, -1, 0);
        vertex(mat, norm, b, x0, y0, z0, white, u0, v1, light, 0, -1, 0);
        vertex(mat, norm, b, x1, y0, z0, white, u1, v1, light, 0, -1, 0);
        vertex(mat, norm, b, x1, y0, z1, white, u1, v0, light, 0, -1, 0);
    }

    private static void vertex(
            Matrix4f mat, Matrix3f norm, VertexConsumer buffer,
            float x, float y, float z, int color, float u, float v,
            int light, float nx, float ny, float nz
    ) {
        int a = (color >>> 24) & 255;
        int r = (color >>> 16) & 255;
        int g = (color >>> 8) & 255;
        int b = color & 255;
        buffer.vertex(mat, x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(norm, nx, ny, nz)
                .endVertex();
    }
}
