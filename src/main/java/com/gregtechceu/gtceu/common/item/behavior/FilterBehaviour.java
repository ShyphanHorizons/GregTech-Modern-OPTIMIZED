package com.gregtechceu.gtceu.common.item.behavior;

import com.gregtechceu.gtceu.api.cover.filter.Filter;
import com.gregtechceu.gtceu.api.cover.filter.Filters;
import com.gregtechceu.gtceu.api.item.component.IItemUIFactory;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;

import java.util.function.Supplier;

public record FilterBehaviour<T, S extends Filter<T>>(Class<T> filterableObjectType, Supplier<S> filterCreator,
                                                      Holder<DataComponentType<?>> dataComponentType)
        implements IItemUIFactory {

    @Override
    public void onAttached(Item item) {
        Filters.registerFilter(filterableObjectType, item, filterCreator, dataComponentType);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(ItemStack item, Level level, Player player,
                                                  InteractionHand usedHand) {
        if (player.isCrouching()) {
            if (player instanceof ServerPlayer serverPlayer) {
                HeldItemUIFactory.INSTANCE.openUI(serverPlayer, usedHand);
            }
            return InteractionResultHolder.sidedSuccess(item, level.isClientSide());
        }
        return InteractionResultHolder.fail(item);
    }

    @Override
    public ModularUI createUI(HeldItemUIFactory.HeldItemHolder holder, Player player) {
        Filter<T> filter = Filters.loadFilter(filterableObjectType, player.getMainHandItem());
        return new ModularUI(176, 100, holder, player).widget(filter.createUIWidget());
    }
}
