package com.gregtechceu.gtceu.common.cover.ender;

import com.gregtechceu.gtceu.api.capability.IControllable;
import com.gregtechceu.gtceu.api.capability.ICoverable;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.cover.CoverBehavior;
import com.gregtechceu.gtceu.api.cover.CoverDefinition;
import com.gregtechceu.gtceu.api.cover.IUICover;
import com.gregtechceu.gtceu.api.cover.filter.FilterHandler;
import com.gregtechceu.gtceu.api.machine.ConditionalSubscriptionHandler;
import com.gregtechceu.gtceu.api.machine.MachineCoverContainer;
import com.gregtechceu.gtceu.api.misc.virtualregistry.EntryTypes;
import com.gregtechceu.gtceu.api.misc.virtualregistry.VirtualEnderRegistry;
import com.gregtechceu.gtceu.api.misc.virtualregistry.VirtualEntry;
import com.gregtechceu.gtceu.api.sync_system.annotations.RerenderOnChanged;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.connection.ConnectionType;

import io.netty.buffer.Unpooled;
import lombok.AccessLevel;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.regex.Pattern;

@SuppressWarnings("SameParameterValue")
public abstract class AbstractEnderLinkCover<T extends VirtualEntry> extends CoverBehavior
                                            implements IUICover, IControllable {

    public static final Pattern COLOR_INPUT_PATTERN = Pattern.compile("([^0-9a-fA-F])");

    protected final ConditionalSubscriptionHandler subscriptionHandler;

    @SaveField
    @SyncToClient
    @Getter(value = AccessLevel.PROTECTED)
    protected String colorStr = VirtualEntry.DEFAULT_COLOR;
    @Getter
    @SaveField
    @SyncToClient
    protected Permissions permission = Permissions.PUBLIC;
    @SaveField
    @Getter
    protected boolean isWorkingEnabled = true;
    @Getter
    @SaveField
    @SyncToClient
    @RerenderOnChanged
    protected IO io = IO.OUT;

    public AbstractEnderLinkCover(CoverDefinition definition, ICoverable coverHolder, Direction attachedSide) {
        super(definition, coverHolder, attachedSide);
        subscriptionHandler = new ConditionalSubscriptionHandler(coverHolder, this::update, this::isWorkingEnabled);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        subscriptionHandler.initialize(coverHolder.getLevel());
    }

    private VirtualEnderRegistry getRegistry() {
        if (!(coverHolder.getLevel() instanceof ServerLevel sLvl)) {
            throw new IllegalStateException("Cannot get ender registry from client side");
        }
        return VirtualEnderRegistry.get(sLvl);
    }

    @Override
    public abstract boolean canAttach();

    @Override
    public void onUnload() {
        super.onUnload();
        subscriptionHandler.unsubscribe();
        if (!isRemote()) {
            getRegistry().tryDeleteEntry(getOwner(), getEntryType(), getColorStr());
        }
    }

    @Override
    public void setWorkingEnabled(boolean isWorkingAllowed) {
        if (this.isWorkingEnabled != isWorkingAllowed) {
            this.isWorkingEnabled = isWorkingAllowed;
            subscriptionHandler.updateSubscription();
        }
    }

    public void setIo(IO io) {
        if (io == IO.IN || io == IO.OUT) {
            this.io = io;
            syncDataHolder.markClientSyncFieldDirty("io");
            subscriptionHandler.updateSubscription();
        }
    }

    public @Nullable UUID getOwner() {
        if (permission == Permissions.PRIVATE && coverHolder instanceof MachineCoverContainer mcc) {
            var owner = mcc.getMachine().getOwner();
            return owner != null ? owner.getPlayerUUID() : null;
        }
        if (permission == Permissions.PROTECTED && coverHolder instanceof MachineCoverContainer mcc) {
            var owner = mcc.getMachine().getOwner();
            return owner != null ? owner.getUUID() : null;
        }
        return null;
    }

    protected @Nullable abstract VirtualEntry getEntry();

    protected abstract void setEntry(VirtualEntry entry);

    protected abstract EntryTypes<T> getEntryType();

    protected abstract void transfer();

    /**
     * All syncers registered through this method MUST use the {@link PanelSyncManager#getOrCreateSyncHandler} method
     * for applying a syncer to a widget because it gets placed into a {@link DynamicWidget}.
     *
     * @return A widget to represent the entry type for this cover
     */

    @Nullable
    protected FilterHandler<?> getFilterHandler() {
        return null;
    }

    protected void setColorStr(String str) {
        if (isRemote()) return;
        if (str.length() != 8) str = str.concat("F".repeat(8 - str.length()));
        getRegistry().tryDeleteEntry(getOwner(), getEntryType(), getColorStr());
        this.colorStr = str;
        syncDataHolder.markClientSyncFieldDirty("colorStr");
        setVirtualEntry();
    }

    protected void setPermission(Permissions permission) {
        if (isRemote()) return;
        getRegistry().tryDeleteEntry(getOwner(), getEntryType(), getColorStr());
        this.permission = permission;
        syncDataHolder.markClientSyncFieldDirty("permission");
        setVirtualEntry();
    }

    protected void setVirtualEntry() {
        setEntry(getRegistry().getOrCreateEntry(getOwner(), getEntryType(), getColorStr()));
        Objects.requireNonNull(getEntry()).setColor(this.colorStr);
        subscriptionHandler.updateSubscription();
    }

    protected void update() {
        long timer = coverHolder.getOffsetTimer();
        if (timer % 5 != 0) return;

        if (isWorkingEnabled() && !isRemote()) {
            var entry = getRegistry().getOrCreateEntry(getOwner(), getEntryType(), getColorStr());
            if (!entry.getColorStr().equals(this.colorStr)) {
                entry.setColor(this.colorStr);
            }
            if (!Objects.equals(getEntry(), entry)) {
                setEntry(entry);
            }
            transfer();
        }

        subscriptionHandler.updateSubscription();
    }

    protected int getColor() {
        return VirtualEntry.parseColor(this.colorStr);
    }

    private String getDescription() {
        return getEntry() == null ? "null" : getEntry().getDescription();
    }

    private void setDescription(String description) {
        if (description.length() > 32) description = description.substring(0, 32);
        if (getEntry() != null) getEntry().setDescription(description);
    }

    @Override
    public void copyConfig(CompoundTag tag) {
        tag.putString("colorStr", colorStr);
        tag.putInt("permission", getPermission().ordinal());
        tag.putInt("io", getIo().ordinal());
    }

    @Override
    public void pasteConfig(ServerPlayer player, CompoundTag tag) {
        setColorStr(tag.getString("colorStr"));
        setPermission(Permissions.values()[tag.getInt("permission")]);
        setIo(IO.values()[tag.getInt("io")]);
        super.pasteConfig(player, tag);
    }

    private List<VirtualEntry> getVirtualEntries(Predicate<VirtualEntry> filter) {
        return VirtualEnderRegistry.get((ServerLevel) coverHolder.getLevel()).getEntries(getOwner(), getEntryType())
                .values()
                .stream()
                .filter(filter)
                .toList();
    }

    protected enum Permissions {

        PUBLIC("cover.gtceu.ender_link.public.tooltip"),
        PROTECTED("cover.gtceu.ender_link.protected.tooltip"),
        PRIVATE("cover.gtceu.ender_link.private.tooltip");

        @Getter
        private final String tooltip;

        Permissions(String tooltip) {
            this.tooltip = tooltip;
        }
    }


    public IDrawable createColorBlock(IntSupplier colorSupplier, int size) {
        return IDrawable.of(
                // Border
                (context, x, y, w, h, widgetTheme) -> new Rectangle().color(Color.BLACK.main)
                        .draw(context, x, y, size, size, widgetTheme),
                // Colored block
                (context, x, y, w, h, widgetTheme) -> new Rectangle().color(colorSupplier.getAsInt())
                        .draw(context, x + 1, y + 1, size - 2, size - 2, widgetTheme));
    }


    private class VirtualEntryAdapter implements IByteBufAdapter<RegistryFriendlyByteBuf, VirtualEntry> {

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, VirtualEntry u) {
            buffer.writeNbt(u.serializeNBT(buffer.registryAccess()));
        }

        @Override
        public VirtualEntry decode(RegistryFriendlyByteBuf buffer) {
            VirtualEntry entry = getEntryType().createInstance();

            CompoundTag nbt = buffer.readNbt();
            if (nbt == null) return entry;

            entry.deserializeNBT(buffer.registryAccess(), nbt);
            return entry;
        }

        @Override
        public boolean areEqual(VirtualEntry t1, VirtualEntry t2) {
            return t1.getColor() == t2.getColor() && t1.getDescription().equals(t2.getDescription());
        }
    }
}
