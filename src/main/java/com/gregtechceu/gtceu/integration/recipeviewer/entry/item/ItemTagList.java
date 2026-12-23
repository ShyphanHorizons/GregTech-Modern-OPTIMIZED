package com.gregtechceu.gtceu.integration.recipeviewer.entry.item;

import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class ItemTagList implements ItemEntryList {

    private final List<ItemTagEntry> entries = new ArrayList<>();

    public static ItemTagList of(@NotNull TagKey<Item> tag, int amount, @NotNull DataComponentPatch patch) {
        var list = new ItemTagList();
        list.add(tag, amount, patch);
        return list;
    }

    public void add(ItemTagEntry entry) {
        entries.add(entry);
    }

    public void add(@NotNull TagKey<Item> tag, int amount, @NotNull DataComponentPatch patch) {
        add(new ItemTagEntry(tag, amount, patch));
    }

    @Override
    public boolean isEmpty() {
        return entries.isEmpty();
    }

    @Override
    public List<ItemStack> getStacks() {
        return entries.stream().flatMap(ItemTagEntry::stacks).toList();
    }

    public record ItemTagEntry(@NotNull TagKey<Item> tag, int amount, @NotNull DataComponentPatch patch) {

        public Stream<ItemStack> stacks() {
            return BuiltInRegistries.ITEM.getTag(tag).map(HolderSet.ListBacked::stream).orElseGet(Stream::empty)
                    .map(holder -> new ItemStack(holder, amount, patch));
        }
    }
}
