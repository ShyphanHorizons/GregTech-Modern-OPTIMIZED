package com.gregtechceu.gtceu.integration.recipeviewer.entry.item;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

public final class ItemStackList implements ItemEntryList {

    private final List<ItemStack> stacks = new ArrayList<>();

    public ItemStackList() {}

    public ItemStackList(List<ItemStack> list) {
        stacks.addAll(list);
    }

    public static ItemStackList of(ItemStack stack) {
        var list = new ItemStackList();
        list.add(stack);
        return list;
    }

    public static ItemStackList of(Collection<ItemStack> stacks) {
        var list = new ItemStackList();
        list.addAll(stacks);
        return list;
    }

    public void add(ItemStack stack) {
        stacks.add(stack);
    }

    public void addAll(Collection<ItemStack> values) {
        stacks.addAll(values);
    }

    @Override
    public boolean isEmpty() {
        return stacks.isEmpty();
    }

    @Override
    public List<ItemStack> getStacks() {
        return stacks;
    }

    public Stream<ItemStack> stream() {
        return stacks.stream();
    }
}
