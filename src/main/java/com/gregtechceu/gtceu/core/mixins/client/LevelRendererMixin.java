package com.gregtechceu.gtceu.core.mixins.client;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.MaterialBlock;
import com.gregtechceu.gtceu.api.block.MaterialPipeBlock;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.api.item.datacomponents.AoESymmetrical;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.api.machine.feature.ITieredMachine;
import com.gregtechceu.gtceu.api.machine.steam.SteamMachine;
import com.gregtechceu.gtceu.api.pipenet.IPipeNode;
import com.gregtechceu.gtceu.common.blockentity.CableBlockEntity;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.model.data.ModelData;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.SortedSet;

@Mixin(value = LevelRenderer.class, priority = 500)
public abstract class LevelRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private Long2ObjectMap<SortedSet<BlockDestructionProgress>> destructionProgress;

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Shadow
    private @Nullable ClientLevel level;

    @Definition(id = "long2ObjectEntrySet",
                method = "Lit/unimi/dsi/fastutil/longs/Long2ObjectMap;long2ObjectEntrySet()Lit/unimi/dsi/fastutil/objects/ObjectSet;",
                remap = false)
    @Definition(id = "destructionProgress", field = "destructionProgress")
    @Expression("this.destructionProgress.long2ObjectEntrySet()")
    @Inject(method = "renderLevel", at = @At("MIXINEXTRAS:EXPRESSION"))
    private void renderLevel(DeltaTracker partialTick, boolean renderBlockOutline, Camera camera,
                             GameRenderer gameRenderer, LightTexture lightTexture,
                             Matrix4f frustumMatrix, Matrix4f projectionMatrix,
                             CallbackInfo ci,
                             @Local(ordinal = 0) PoseStack poseStack) {
        if (minecraft.player == null || level == null) return;

        ItemStack mainHandItem = minecraft.player.getMainHandItem();
        if (minecraft.player.isShiftKeyDown() ||
                !ToolHelper.hasBehaviorsComponent(mainHandItem) ||
                !(minecraft.hitResult instanceof BlockHitResult hitResult)) {
            return;
        }
        AoESymmetrical aoeDefinition = ToolHelper.getAoEDefinition(mainHandItem);
        if (aoeDefinition.isZero()) return;

        BlockPos hitPos = hitResult.getBlockPos();
        BlockState hitState = level.getBlockState(hitPos);

        SortedSet<BlockDestructionProgress> progresses = destructionProgress.get(hitPos.asLong());
        if (progresses == null || progresses.isEmpty() || !mainHandItem.isCorrectToolForDrops(hitState)) return;
        BlockDestructionProgress progress = progresses.last();

        UseOnContext context = new UseOnContext(minecraft.player, InteractionHand.MAIN_HAND, hitResult);
        var positions = ToolHelper.getHarvestableBlocks(aoeDefinition, context);

        Vec3 camPos = camera.getPosition();

        poseStack.pushPose();
        poseStack.translate(-camPos.x(), -camPos.y(), -camPos.z());

        for (BlockPos pos : positions) {
            poseStack.pushPose();
            poseStack.translate(pos.getX(), pos.getY(), pos.getZ());

            PoseStack.Pose last = poseStack.last();
            VertexConsumer breakProgressDecal = new SheetedDecalTextureGenerator(
                    this.renderBuffers.crumblingBufferSource()
                            .getBuffer(ModelBakery.DESTROY_TYPES.get(progress.getProgress())),
                    last, 1.0f);
            ModelData modelData = level.getModelData(pos);
            this.minecraft.getBlockRenderer().renderBreakingTexture(level.getBlockState(pos), pos,
                    level, poseStack, breakProgressDecal, modelData);
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    @Shadow
    private static void renderShape(PoseStack poseStack, VertexConsumer consumer, VoxelShape shape,
                                    double x, double y, double z,
                                    float red, float green, float blue, float alpha) {
        throw new AssertionError();
    }

    @WrapOperation(method = "renderLevel",
                   at = @At(value = "INVOKE",
                            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void gtceu$handleAOEOutline(LevelRenderer instance, PoseStack poseStack, VertexConsumer consumer,
                                        Entity entity, double camX, double camY, double camZ,
                                        BlockPos pos, BlockState state, Operation<Void> original) {
        if (minecraft.player == null || level == null) {
            original.call(instance, poseStack, consumer, entity, camX, camY, camZ, pos, state);
            return;
        }

        ItemStack mainHandItem = minecraft.player.getMainHandItem();

        // Check the cheap GregTech marker before vanilla tool suitability checks on every rendered outline.
        if (state.isAir() || minecraft.player.isShiftKeyDown() || !level.isInWorldBounds(pos) ||
                !ToolHelper.hasBehaviorsComponent(mainHandItem) ||
                !(minecraft.hitResult instanceof BlockHitResult hitResult) ||
                !mainHandItem.isCorrectToolForDrops(state)) {
            gtceu$renderContextAwareOutline(instance, poseStack, consumer, entity, camX, camY, camZ,
                    pos, state, original);
            return;
        }

        UseOnContext context = new UseOnContext(minecraft.player, InteractionHand.MAIN_HAND, hitResult);
        var blocks = ToolHelper.getHarvestableBlocks(ToolHelper.getAoEDefinition(mainHandItem), context);
        // Stable sort with one block-state lookup per comparator invocation instead of up to three.
        blocks.sort(java.util.Comparator.comparing(
                blockPos -> !(level.getBlockState(blockPos).getBlock() instanceof MaterialBlock)));
        blocks.forEach(blockPos -> gtceu$renderContextAwareOutline(instance, poseStack, consumer, entity,
                camX, camY, camZ, blockPos, level.getBlockState(blockPos), original));
    }

    @Unique
    private void gtceu$renderContextAwareOutline(LevelRenderer instance, PoseStack poseStack, VertexConsumer consumer,
                                                 Entity entity, double camX, double camY, double camZ,
                                                 BlockPos pos, BlockState state, Operation<Void> original) {
        assert level != null;
        var rendererCfg = ConfigHolder.INSTANCE.client.renderer;
        // Fast path: when custom outline colors are disabled, keep vanilla's renderer untouched.
        if (!rendererCfg.coloredMaterialBlockOutline &&
                !rendererCfg.coloredTieredMachineOutline &&
                !rendererCfg.coloredWireOutline) {
            original.call(instance, poseStack, consumer, entity, camX, camY, camZ, pos, state);
            return;
        }

        int rgb = 0;
        boolean renderColoredOutline = false;

        // Avoid the material registry lookup unless material coloring is enabled.
        MaterialEntry materialEntry = rendererCfg.coloredMaterialBlockOutline
                ? ChemicalHelper.getMaterialEntry(state.getBlock())
                : null;
        if (rendererCfg.coloredMaterialBlockOutline && materialEntry != null) {
            renderColoredOutline = true;
            rgb = materialEntry.material().getMaterialRGB();
        } else if (rendererCfg.coloredTieredMachineOutline) {
            // Preserve the original fallback order, but query the block entity only once.
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof SteamMachine steam) {
                renderColoredOutline = true;
                rgb = steam.isHighPressure() ? GTValues.VC_HP_STEAM : GTValues.VC_LP_STEAM;
            } else if (blockEntity instanceof ITieredMachine tiered) {
                renderColoredOutline = true;
                rgb = GTValues.VCM[tiered.getTier()];
            }
        } else if (rendererCfg.coloredWireOutline) {
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof IPipeNode<?, ?> pipe) {
                renderColoredOutline = true;
                if (pipe.getFrameMaterial() != null) {
                    rgb = pipe.getFrameMaterial().getMaterialRGB();
                } else if (pipe instanceof CableBlockEntity cable) {
                    rgb = GTValues.VCM[GTUtil.getTierByVoltage(cable.getNodeData().getVoltage())];
                } else if (state.getBlock() instanceof MaterialPipeBlock<?, ?, ?> materialPipe) {
                    rgb = materialPipe.material.getMaterialRGB();
                }
            }
        }

        if (!renderColoredOutline) {
            original.call(instance, poseStack, consumer, entity, camX, camY, camZ, pos, state);
            return;
        }

        // Shape calculation is comparatively expensive and is needed only for a colored outline.
        VoxelShape blockShape = state.getShape(level, pos, CollisionContext.of(entity));
        float red = FastColor.ARGB32.red(rgb) / 255f;
        float green = FastColor.ARGB32.green(rgb) / 255f;
        float blue = FastColor.ARGB32.blue(rgb) / 255f;
        renderShape(poseStack, consumer, blockShape,
                pos.getX() - camX, pos.getY() - camY, pos.getZ() - camZ,
                red, green, blue, 0.4f);
    }
}
