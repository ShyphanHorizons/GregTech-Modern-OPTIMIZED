package com.gregtechceu.gtceu.common.machine.multiblock.part;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IHazardParticleContainer;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredPartMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.common.data.GTMedicalConditions;
import com.gregtechceu.gtceu.common.data.GTParticleTypes;
import com.gregtechceu.gtceu.common.machine.trait.hazard.EnvironmentalHazardEmitterTrait;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import dev.ryanhcode.sable.companion.ClientSubLevelAccess;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import lombok.Getter;
import org.jetbrains.annotations.MustBeInvokedByOverriders;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

import java.util.stream.IntStream;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class MufflerPartMachine extends TieredPartMachine implements IFancyUIMachine {

    @Getter
    private final int recoveryChance;
    @Getter
    @SaveField
    private final CustomItemStackHandler inventory;

    private @Nullable TickableSubscription snowSubscription;
    @Getter
    private final EnvironmentalHazardEmitterTrait hazardEmitter;

    public MufflerPartMachine(BlockEntityCreationInfo info, int tier) {
        super(info, tier);
        this.recoveryChance = Math.max(1, tier * 10);
        this.inventory = new CustomItemStackHandler((int) Math.pow(tier + 1, 2));
        this.hazardEmitter = attachTrait(
                new EnvironmentalHazardEmitterTrait(GTMedicalConditions.CARBON_MONOXIDE_POISONING,
                        2.5f / Math.max(tier, 1)));
    }

    //////////////////////////////////////
    // ******** Muffler *********//
    //////////////////////////////////////

    public void recoverItemsTable(ItemStack... recoveryItems) {
        int numRolls = Math.min(recoveryItems.length, inventory.getSlots());
        IntStream.range(0, numRolls).forEach(slot -> {
            if (calculateChance()) {
                ItemHandlerHelper.insertItemStacked(inventory, recoveryItems[slot].copy(), false);
            }
        });
    }

    private boolean calculateChance() {
        return recoveryChance >= 100 || recoveryChance >= GTValues.RNG.nextInt(100);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void clientTick() {
        super.clientTick();
        for (MultiblockControllerMachine controller : getControllers()) {
            if (controller instanceof IRecipeLogicMachine recipeLogicMachine &&
                    recipeLogicMachine.getRecipeLogic().isWorking()) {
                emitPollutionParticles();
                break;
            }
        }
    }

    @Override
    public @Nullable GTRecipe modifyRecipe(GTRecipe recipe) {
        return isFrontFaceFree() ? recipe : null;
    }

    @Override
    public void afterWorking(WorkableMultiblockMachine controller) {
        hazardEmitter.emitHazard();
        var supplier = controller.getDefinition().getRecoveryItems();
        if (supplier != null) {
            recoverItemsTable(supplier.get());
        }
    }

    @Override
    public void addedToController(MultiblockControllerMachine controller, String substructure) {
        super.addedToController(controller, substructure);
        if (snowSubscription == null) {
            this.snowSubscription = subscribeServerTick(null, this::tryBreakSnow);
        }
    }

    @MustBeInvokedByOverriders
    @Override
    public void removedFromController(MultiblockControllerMachine controller) {
        super.removedFromController(controller);
        if (controllers.isEmpty()) {
            unsubscribe(snowSubscription);
            snowSubscription = null;
        }
    }

    private void tryBreakSnow() {
        if (getOffsetTimer() % 10 == 0) {
            for (MultiblockControllerMachine controller : getControllers()) {
                if (controller instanceof IRecipeLogicMachine recipeLogicMachine &&
                        recipeLogicMachine.getRecipeLogic().isWorking()) {
                    BlockPos mufflerPos = getBlockPos().relative(getFrontFacing());
                    GTUtil.tryBreakSnow(getLevel(), mufflerPos, getLevel().getBlockState(mufflerPos), true);
                }
            }
        }
    }

    public boolean isFrontFaceFree() {
        var frontPos = getBlockPos().relative(getFrontFacing());
        return getLevel().getBlockState(frontPos).isAir() ||
                GTCapabilityHelper.getHazardContainer(getLevel(),
                        frontPos, getFrontFacing().getOpposite()) != null;
    }

    public void emitPollutionParticles() {
        var pos = getBlockPos();
        var facing = getFrontFacing();
        Vector3d normal = new Vector3d(
                facing.getStepX(), facing.getStepY(), facing.getStepZ());

        IHazardParticleContainer container = GTCapabilityHelper.getHazardContainer(getLevel(),
                pos.relative(facing), facing.getOpposite());
        if (container != null) {
            // do not emit particles if front face has a duct on it.
            return;
        }

        var center = pos.getCenter();

        if (GTCEu.Mods.isSableLoaded()) {
            center = SableUtils.transformPositionAndNormal(center, normal);
        }

        var offset = .75f;
        var xPos = (float) (center.x + normal.x * offset + (GTValues.RNG.nextFloat() - .5f) * .35f);
        var yPos = (float) (center.y + normal.y * offset + (GTValues.RNG.nextFloat() - .5f) * .35f);
        var zPos = (float) (center.z + normal.z * offset + (GTValues.RNG.nextFloat() - .5f) * .35f);

        var ySpd = normal.y + (GTValues.RNG.nextFloat() - .15f) * .5f;
        var xSpd = normal.x + (GTValues.RNG.nextFloat() - .5f) * .5f;
        var zSpd = normal.z + (GTValues.RNG.nextFloat() - .5f) * .5f;

        getLevel().addParticle(GTParticleTypes.MUFFLER_PARTICLE.get(),
                xPos, yPos, zPos, xSpd, ySpd, zSpd);
    }

    //////////////////////////////////////
    // ********** GUI ***********//
    //////////////////////////////////////

    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        int columns = Math.max(1, Math.min(9, (int) Math.ceil(Math.sqrt(inventory.getSlots()))));
        int rows = (inventory.getSlots() + columns - 1) / columns;
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, 176, 44 + rows * 18);
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(4, 4,
                () -> "Pollution recovery: " + recoveryChance + "%"));
        for (int i = 0; i < inventory.getSlots(); i++) {
            group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(inventory, i,
                    4 + (i % columns) * 18, 24 + (i / columns) * 18)
                    .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
        }
        return group;
    }

    private static class SableUtils {

        public static Vec3 transformPositionAndNormal(Vec3 pos, Vector3d normal) {
            ClientSubLevelAccess clientSubLevelAccess = SableCompanion.INSTANCE.getContainingClient(pos);
            if (clientSubLevelAccess != null) {
                // if in a sublevel, we should transform our center and normal to match the sublevel's pose
                clientSubLevelAccess.renderPose().transformNormal(normal);
                return JOMLConversion
                        .toMojang(clientSubLevelAccess.renderPose().transformPosition(JOMLConversion.toJOML(pos)));
            }
            return pos;
        }
    }

    @Override
    public Component getFailReason() {
        return Component.translatable("gui.gtceu.machine.muffler_obstructed");
    }

    @Override
    public com.lowdragmc.lowdraglib.gui.modular.ModularUI createUI(
                                                                   net.minecraft.world.entity.player.Player player) {
        int rowSize = (int) Math.sqrt(inventory.getSlots());
        int xOffset = rowSize == 10 ? 9 : 0;
        var modular = new com.lowdragmc.lowdraglib.gui.modular.ModularUI(
                176 + xOffset * 2, 18 + 18 * rowSize + 94, this, player)
                .background(com.gregtechceu.gtceu.api.gui.GuiTextures.BACKGROUND)
                .widget(new com.lowdragmc.lowdraglib.gui.widget.LabelWidget(
                        10, 5, getBlockState().getBlock().getDescriptionId()))
                .widget(com.gregtechceu.gtceu.api.gui.UITemplate.bindPlayerInventory(
                        player.getInventory(), com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT,
                        7 + xOffset, 18 + 18 * rowSize + 12, true));

        for (int y = 0; y < rowSize; y++) {
            for (int x = 0; x < rowSize; x++) {
                int index = y * rowSize + x;
                modular.widget(new com.gregtechceu.gtceu.api.gui.widget.SlotWidget(inventory, index,
                        88 - rowSize * 9 + x * 18 + xOffset, 18 + y * 18, true, false)
                        .setBackgroundTexture(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
            }
        }
        return modular;
    }
}
