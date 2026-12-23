package com.gregtechceu.gtceu.api.cover.filter;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.world.item.ItemStack;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Range;

import java.util.function.Consumer;
import java.util.function.Predicate;

public abstract class Filter<T> implements Predicate<T> {

    @Setter
    private Consumer<Filter<T>> onUpdated = $ -> {};
    @Setter
    private @Nullable Consumer<Filter<T>> itemWriter = null;

    @Getter
    @Setter
    protected ItemStack filterItemStack = ItemStack.EMPTY;

    public Filter() {}

    public Widget createUIWidget() {
        WidgetGroup group = new WidgetGroup(0, 0, 176, 28);
        group.addWidget(new LabelWidget(4, 4, () -> "Filter: " + filterItemStack.getHoverName().getString()));
        return group;
    }

    /** Writes this filter to the filter item's NBT and calls the update listener. */
    public void updateAndSaveFilter() {
        if (itemWriter != null) itemWriter.accept(this);
        onUpdated.accept(this);
    }

    /** Called when this filter is loaded by a filter handler. */
    public void onFilterLoaded(FilterHandler<T> handler) {}

    /** Whether this filter supports querying for exact content amounts. */
    public boolean supportsAmounts() {
        return false;
    }

    @Override
    public abstract boolean test(T t);

    @Range(from = 0, to = Integer.MAX_VALUE)
    public int testAmount(T stack) {
        throw new UnsupportedOperationException("This filter does not support testing amounts.");
    }

    public abstract Filter<T> createCopy();
}
