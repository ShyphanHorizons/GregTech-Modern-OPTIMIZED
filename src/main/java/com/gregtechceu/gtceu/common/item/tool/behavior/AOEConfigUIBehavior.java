package com.gregtechceu.gtceu.common.item.tool.behavior;

import com.gregtechceu.gtceu.api.item.datacomponents.AoESymmetrical;
import com.gregtechceu.gtceu.api.item.tool.behavior.IToolUIBehavior;
import com.gregtechceu.gtceu.api.item.tool.behavior.ToolBehaviorType;
import com.gregtechceu.gtceu.common.data.GTToolBehaviors;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;

import static com.gregtechceu.gtceu.api.item.tool.ToolHelper.getAoEStateMutable;

public class AOEConfigUIBehavior implements IToolUIBehavior<AOEConfigUIBehavior> {

    public static final AOEConfigUIBehavior INSTANCE = new AOEConfigUIBehavior();
    public static final Codec<AOEConfigUIBehavior> CODEC = Codec.unit(INSTANCE);
    public static final StreamCodec<ByteBuf, AOEConfigUIBehavior> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public boolean openUI(@NotNull Player player, @NotNull InteractionHand hand) {
        return player.isShiftKeyDown() &&
                !player.getItemInHand(hand).getOrDefault(GTDataComponents.MAX_AOE, AoESymmetrical.ZERO).isZero();
    }

    @Override
    public ModularUI createUI(Player player, HeldItemUIFactory.HeldItemHolder holder) {
        ItemStack held = player.getMainHandItem();
        WidgetGroup group = new WidgetGroup(0, 0, 176, 88);
        group.addWidget(new LabelWidget(4, 4, "Area of effect"));
        group.addWidget(new LabelWidget(4, 28, () -> "Columns: " +
                (2 * getAoEStateMutable(held).column() + 1)));
        group.addWidget(new ButtonWidget(116, 24, 22, 20, new TextTexture("-"), click -> {
            if (!click.isRemote) held.set(GTDataComponents.AOE,
                    getAoEStateMutable(held).decreaseColumn().toImmutable());
        }));
        group.addWidget(new ButtonWidget(148, 24, 22, 20, new TextTexture("+"), click -> {
            if (!click.isRemote) held.set(GTDataComponents.AOE,
                    getAoEStateMutable(held).increaseColumn().toImmutable());
        }));
        group.addWidget(new LabelWidget(4, 52, () -> "Rows: " +
                (2 * getAoEStateMutable(held).row + 1)));
        group.addWidget(new ButtonWidget(116, 48, 22, 20, new TextTexture("-"), click -> {
            if (!click.isRemote) held.set(GTDataComponents.AOE,
                    getAoEStateMutable(held).decreaseRow().toImmutable());
        }));
        group.addWidget(new ButtonWidget(148, 48, 22, 20, new TextTexture("+"), click -> {
            if (!click.isRemote) held.set(GTDataComponents.AOE,
                    getAoEStateMutable(held).increaseRow().toImmutable());
        }));
        group.addWidget(new LabelWidget(4, 76, () -> "Layers: " +
                (getAoEStateMutable(held).layer + 1)));
        group.addWidget(new ButtonWidget(116, 72, 22, 16, new TextTexture("-"), click -> {
            if (!click.isRemote) held.set(GTDataComponents.AOE,
                    getAoEStateMutable(held).decreaseLayer().toImmutable());
        }));
        group.addWidget(new ButtonWidget(148, 72, 22, 16, new TextTexture("+"), click -> {
            if (!click.isRemote) held.set(GTDataComponents.AOE,
                    getAoEStateMutable(held).increaseLayer().toImmutable());
        }));
        return new ModularUI(176, 112, holder, player).widget(group);
    }

    @Override
    public ToolBehaviorType<AOEConfigUIBehavior> getType() {
        return GTToolBehaviors.AOE_CONFIG_UI.value();
    }
}
