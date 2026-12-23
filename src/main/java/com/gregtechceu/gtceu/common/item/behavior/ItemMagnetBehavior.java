package com.gregtechceu.gtceu.common.item.behavior;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.IElectricItem;
import com.gregtechceu.gtceu.api.cover.filter.*;
import com.gregtechceu.gtceu.api.item.ComponentItem;
import com.gregtechceu.gtceu.api.item.IComponentItem;
import com.gregtechceu.gtceu.api.item.component.IAddInformation;
import com.gregtechceu.gtceu.api.item.component.IItemLifeCycle;
import com.gregtechceu.gtceu.api.item.component.IItemUIFactory;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tterrag.registrate.util.entry.ItemEntry;
import io.netty.buffer.ByteBuf;
import lombok.NonNull;
import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.gregtechceu.gtceu.api.gui.widget.ToggleButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.NotNull;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

public class ItemMagnetBehavior implements IItemUIFactory, IItemLifeCycle, IAddInformation {

    private final int range;
    private final long energyDraw;

    public ItemMagnetBehavior(int range) {
        this.range = range;
        this.energyDraw = GTValues.V[range > 8 ? GTValues.HV : GTValues.LV];
    }

    static {
        NeoForge.EVENT_BUS.register(ItemMagnetBehavior.class);
    }

    @Override
    public ModularUI createUI(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        ItemStack held = player.getMainHandItem();
        MagnetComponent data = held.getOrDefault(GTDataComponents.MAGNET, MagnetComponent.EMPTY);
        FilterMode mode = data.filterType();
        Filter<ItemStack> filter = mode.loadFilter(held);
        if (mode == FilterMode.SIMPLE) {
            filter.setItemWriter(value -> held.set(GTDataComponents.SIMPLE_ITEM_FILTER,
                    (SimpleItemFilter) value));
        } else {
            filter.setItemWriter(value -> held.set(GTDataComponents.ITEM_TAG_FILTER,
                    (TagFilter<ItemStack, Item>) value));
        }

        WidgetGroup group = new WidgetGroup(0, 0, 176, 112);
        group.addWidget(new LabelWidget(4, 4, "Item magnet"));
        group.addWidget(new ToggleButtonWidget(4, 24, 20, 20, com.gregtechceu.gtceu.api.gui.GuiTextures.TOGGLE_BUTTON_BACK,
                () -> isActive(held), active -> held.update(GTDataComponents.MAGNET, MagnetComponent.EMPTY,
                        current -> new MagnetComponent(active, current.filterType()))));
        group.addWidget(new LabelWidget(30, 28, () -> isActive(held) ? "Active" : "Inactive"));
        group.addWidget(new ButtonWidget(4, 52, 168, 20, new TextTexture("Filter: " + mode.name()), click -> {
            if (click.isRemote) return;
            FilterMode next = mode == FilterMode.SIMPLE ? FilterMode.TAG : FilterMode.SIMPLE;
            held.update(GTDataComponents.MAGNET, MagnetComponent.EMPTY,
                    current -> new MagnetComponent(current.active(), next));
        }));
        group.addWidget(filter.createUIWidget());
        return new ModularUI(176, 154, holder, player).widget(group);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(ItemStack item, Level level, @NotNull Player player,
                                                  InteractionHand usedHand) {
        ItemStack heldItem = player.getItemInHand(usedHand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable(toggleActive(heldItem) ?
                        "item.gtceu.behavior.item_magnet.enabled" : "item.gtceu.behavior.item_magnet.disabled"), true);
            }
            return InteractionResultHolder.sidedSuccess(heldItem, level.isClientSide);
        }
        return IItemUIFactory.super.use(item, level, player, usedHand);
    }

    private static boolean isActive(ItemStack stack) {
        if (stack == ItemStack.EMPTY) {
            return false;
        }
        return stack.getOrDefault(GTDataComponents.MAGNET, MagnetComponent.EMPTY).active();
    }

    private static boolean toggleActive(ItemStack stack) {
        MutableBoolean active = new MutableBoolean();
        stack.update(GTDataComponents.MAGNET, MagnetComponent.EMPTY,
                c -> {
                    active.setValue(!c.active);
                    return new MagnetComponent(!c.active, c.filterType);
                });
        return active.booleanValue();
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        // Adapted logic from Draconic Evolution
        // https://github.com/Draconic-Inc/Draconic-Evolution/blob/1.12.2/src/main/java/com/brandon3055/draconicevolution/items/tools/Magnet.java
        if (!entity.isShiftKeyDown() && entity.tickCount % 10 == 0 && isActive(stack) &&
                entity instanceof Player player) {
            Level world = entity.level();
            if (!drainEnergy(true, stack, energyDraw)) {
                return;
            }

            List<ItemEntity> items = world.getEntitiesOfClass(ItemEntity.class,
                    new AABB(entity.getX(), entity.getY(), entity.getZ(), entity.getX(), entity.getY(), entity.getZ())
                            .inflate(range, range, range));

            Filter<ItemStack> filter = null;
            boolean didMoveEntity = false;
            for (ItemEntity itemEntity : items) {
                if (itemEntity.isRemoved()) {
                    continue;
                }

                CompoundTag itemTag = itemEntity.getPersistentData();
                if (itemTag.contains("PreventRemoteMovement")) {
                    continue;
                }

                if (itemEntity.getOwner() != null && itemEntity.getOwner().equals(entity) &&
                        itemEntity.hasPickUpDelay()) {
                    continue;
                }

                Player closest = world.getNearestPlayer(itemEntity, 4);
                if (closest != null && closest != entity) {
                    continue;
                }

                if (!world.isClientSide) {
                    if (filter == null) {
                        filter = stack.getOrDefault(GTDataComponents.MAGNET, MagnetComponent.EMPTY).filterType()
                                .loadFilter(stack);
                    }

                    if (!filter.test(itemEntity.getItem())) {
                        continue;
                    }

                    if (itemEntity.hasPickUpDelay()) {
                        itemEntity.setNoPickUpDelay();
                    }
                    itemEntity.setDeltaMovement(0, 0, 0);
                    itemEntity.setPos(entity.getX() - 0.2 + (world.random.nextDouble() * 0.4), entity.getY() - 0.6,
                            entity.getZ() - 0.2 + (world.random.nextDouble() * 0.4));
                    didMoveEntity = true;
                }
            }

            if (didMoveEntity) {
                world.playSound(null, entity, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                        0.1F, 0.5F * ((world.random.nextFloat() - world.random.nextFloat()) * 0.7F + 2F));
            }

            List<ExperienceOrb> xp = world.getEntitiesOfClass(ExperienceOrb.class,
                    new AABB(entity.getX(), entity.getY(), entity.getZ(), entity.getX(), entity.getY(), entity.getZ())
                            .inflate(4, 4, 4));

            for (ExperienceOrb orb : xp) {
                if (!world.isClientSide && !orb.isRemoved()) {
                    if (player.takeXpDelay == 0) {
                        if (NeoForge.EVENT_BUS.post(new PlayerXpEvent.PickupXp(player, orb)).isCanceled()) {
                            continue;
                        }
                        world.playSound(null, entity, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                                0.1F, 0.5F * ((world.random.nextFloat() - world.random.nextFloat()) * 0.7F + 1.8F));
                        player.take(orb, 1);
                        player.giveExperiencePoints(orb.value);
                        orb.discard();
                        didMoveEntity = true;
                    }
                }
            }

            if (didMoveEntity) {
                drainEnergy(false, stack, energyDraw);
            }
        }
    }

    @SubscribeEvent
    public static void onItemToss(@NotNull ItemTossEvent event) {
        if (hasMagnet(event.getPlayer())) {
            event.getEntity().setPickUpDelay(60);
        }
    }

    private static boolean hasMagnet(@NotNull Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stackInSlot = inventory.getItem(i);
            if (isMagnet(stackInSlot) && isActive(stackInSlot)) {
                return true;
            }
        }

        if (!GTCEu.Mods.isCuriosLoaded()) {
            return false;
        }
        return CuriosUtils.hasMagnetCurios(player);
    }

    private static boolean isMagnet(@NotNull ItemStack stack) {
        if (stack.getItem() instanceof IComponentItem metaItem) {
            for (var behavior : metaItem.getComponents()) {
                if (behavior instanceof ItemMagnetBehavior) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean drainEnergy(boolean simulate, @NotNull ItemStack stack, long amount) {
        IElectricItem electricItem = GTCapabilityHelper.getElectricItem(stack);
        if (electricItem == null)
            return false;

        return electricItem.discharge(amount, Integer.MAX_VALUE, true, false, simulate) >= amount;
    }

    @Override
    public void appendHoverText(ItemStack itemStack, Item.TooltipContext context, List<Component> lines,
                                TooltipFlag isAdvanced) {
        lines.add(Component
                .translatable(isActive(itemStack) ? "item.gtceu.behavior.item_magnet.enabled" :
                        "item.gtceu.behavior.item_magnet.disabled")
                .withStyle(isActive(itemStack) ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static class CuriosUtils {

        public static boolean hasMagnetCurios(Player player) {
            return CuriosApi.getCuriosInventory(player)
                    .map(curios -> curios.findFirstCurio(i -> isMagnet(i) && isActive(i)).isPresent())
                    .orElse(false);
        }
    }

    public enum FilterMode implements StringRepresentable {

        SIMPLE(GTItems.ITEM_FILTER, "item_filter"),
        TAG(GTItems.TAG_FILTER, "item_tag_filter");

        public static final Codec<FilterMode> CODEC = StringRepresentable.fromEnum(FilterMode::values);

        public final ItemEntry<ComponentItem> item;
        public final String texture;

        FilterMode(ItemEntry<ComponentItem> item, String texture) {
            this.item = item;
            this.texture = texture;
        }

        public ItemStack getFilter(ItemStack magnet) {
            var mockStack = new ItemStack(item.asItem());
            switch (this) {
                case SIMPLE -> mockStack.set(GTDataComponents.SIMPLE_ITEM_FILTER,
                        magnet.get(GTDataComponents.SIMPLE_ITEM_FILTER));
                case TAG -> mockStack.set(GTDataComponents.ITEM_TAG_FILTER,
                        magnet.get(GTDataComponents.ITEM_TAG_FILTER));
            }
            return mockStack;
        }

        @Override
        public @NonNull String getSerializedName() {
            return texture;
        }

        public Filter<ItemStack> loadFilter(ItemStack magnet) {
            var stack = getFilter(magnet);
            return Filters.loadItemFilter(stack);
        }

        public static FilterMode get(int ordinal) {
            return FilterMode.values()[ordinal];
        }

        public @NotNull String getTooltip() {
            return item.asItem().getDescriptionId();
        }
    }

    public record MagnetComponent(boolean active, FilterMode filterType) {

        public static final Codec<MagnetComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.orElse(false).fieldOf("active").forGetter(MagnetComponent::active),
                FilterMode.CODEC.fieldOf("filter_type").forGetter(MagnetComponent::filterType))
                .apply(instance, MagnetComponent::new));
        public static final StreamCodec<ByteBuf, MagnetComponent> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, MagnetComponent::active,
                ByteBufCodecs.VAR_INT, c -> c.filterType().ordinal(),
                (active, ordinal) -> new MagnetComponent(active, FilterMode.get(ordinal)));

        public static final MagnetComponent EMPTY = new MagnetComponent(false, FilterMode.SIMPLE);
    }
}
