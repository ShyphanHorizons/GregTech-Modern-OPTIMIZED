package com.gregtechceu.gtceu.api.mui;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.ExpandablePattern;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.predicates.BasePredicate;
import com.gregtechceu.gtceu.api.multiblock.util.AbstractStructureHelper;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;
import com.gregtechceu.gtceu.api.sync_system.data_transformers.SyncSystemCodecs;
import com.gregtechceu.gtceu.utils.codec.GTCodecUtils;
import com.gregtechceu.gtceu.utils.codec.GTStreamCodecUtils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import com.google.common.collect.HashBasedTable;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.Pair;
import it.unimi.dsi.fastutil.chars.Char2ObjectArrayMap;
import it.unimi.dsi.fastutil.chars.Char2ObjectMap;
import it.unimi.dsi.fastutil.ints.*;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine.DEFAULT_STRUCTURE;

/**
 * Persisted multiblock preview preferences used by the terminal item.
 * This is data-only; it deliberately has no ModularUI or client-screen dependency.
 */
public class MultiblockSchemaInfo {

    // spotless:off
    public static final Codec<MultiblockSchemaInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MultiblockMachineDefinition.CODEC.fieldOf("definition").forGetter(MultiblockSchemaInfo::getDefinition),
            GTCodecUtils.map(Codec.INT, Codec.INT).fieldOf("userSliceRepeats").forGetter(MultiblockSchemaInfo::getUserSliceRepeats),
            Codec.INT.listOf().fieldOf("userDimensions").forGetter(MultiblockSchemaInfo::getUserDimensions),
            GTCodecUtils.map(BlockPos.CODEC, BlockInfo.CODEC).fieldOf("userGlobalBlockPreferences").forGetter(MultiblockSchemaInfo::getUserGlobalBlockPreferences),
            GTCodecUtils.map(SyncSystemCodecs.CHAR, BlockInfo.CODEC).fieldOf("blockPreferences").forGetter(MultiblockSchemaInfo::getBlockPreferences),
            Codec.BOOL.fieldOf("flipped").forGetter(MultiblockSchemaInfo::isFlipped),
            Codec.BOOL.fieldOf("ignorePreviewCount").forGetter(MultiblockSchemaInfo::isIgnorePreviewCount)
    ).apply(instance, MultiblockSchemaInfo::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MultiblockSchemaInfo> STREAM_CODEC = GTStreamCodecUtils.composite(
            MultiblockMachineDefinition.STREAM_CODEC, MultiblockSchemaInfo::getDefinition,
            ByteBufCodecs.map(Int2IntArrayMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.VAR_INT), MultiblockSchemaInfo::getUserSliceRepeats,
            ByteBufCodecs.collection(IntArrayList::new, ByteBufCodecs.VAR_INT), MultiblockSchemaInfo::getUserDimensions,
            ByteBufCodecs.map(Object2ObjectOpenHashMap::new, BlockPos.STREAM_CODEC, BlockInfo.STREAM_CODEC), MultiblockSchemaInfo::getUserGlobalBlockPreferences,
            ByteBufCodecs.map(Char2ObjectArrayMap::new, SyncSystemCodecs.CHAR_STREAM, BlockInfo.STREAM_CODEC), MultiblockSchemaInfo::getBlockPreferences,
            ByteBufCodecs.BOOL, MultiblockSchemaInfo::isFlipped,
            ByteBufCodecs.BOOL, MultiblockSchemaInfo::isIgnorePreviewCount,
            MultiblockSchemaInfo::new);
    //spotless:on

    @Getter
    private final MultiblockMachineDefinition definition;
    @Getter
    private final Object2ObjectMap<BlockPos, BlockInfo> userGlobalBlockPreferences;
    @Getter
    @Setter
    private boolean flipped;
    @Getter
    @Setter
    private boolean ignorePreviewCount;
    @Getter
    protected final Char2ObjectMap<BlockInfo> blockPreferences = new Char2ObjectArrayMap<>();
    @Getter
    protected final HashBasedTable<MultiPredicate, BasePredicate, IntIntPair> minMaxPreferences = HashBasedTable.create();
    @Getter
    private final Int2IntMap userSliceRepeats;
    @Getter
    private final IntList userDimensions;
    @Getter
    private final Map<BlockPos, BlockInfo> structureBlocks = new HashMap<>();
    @Getter
    private @Nullable AbstractStructureHelper structureHelper;

    public MultiblockSchemaInfo(MultiblockMachineDefinition definition) {
        this.definition = definition;
        this.userSliceRepeats = new Int2IntArrayMap();
        this.userDimensions = new IntArrayList();
        this.userGlobalBlockPreferences = new Object2ObjectOpenHashMap<>();
    }

    public MultiblockSchemaInfo(MultiblockMachineDefinition definition, Map<Integer, Integer> userSliceRepeats,
                                List<Integer> userDimensions, Map<BlockPos, BlockInfo> userGlobalBlockPreferences,
                                Map<Character, BlockInfo> blockPreferenceMap, boolean flipped,
                                boolean ignorePreviewCount) {
        this.definition = definition;
        this.flipped = flipped;
        this.ignorePreviewCount = ignorePreviewCount;
        this.userSliceRepeats = new Int2IntArrayMap(userSliceRepeats);
        this.userDimensions = new IntArrayList(userDimensions);
        this.userGlobalBlockPreferences = new Object2ObjectOpenHashMap<>(userGlobalBlockPreferences);
        this.blockPreferences.putAll(blockPreferenceMap);
    }

    @ApiStatus.Internal
    public void refreshSchema(MultiblockMachineDefinition multiblockDefinition, Direction frontFacing,
                              Direction upFacing, boolean isFlipped, @Nullable Runnable onSchemaRefresh) {
        refreshSchema(multiblockDefinition, DEFAULT_STRUCTURE, frontFacing, upFacing, isFlipped, onSchemaRefresh);
    }

    /**
     * Refreshes the preview for a named structure in a multiblock definition.
     * Each named structure gets its own schema instance so repeat/dimension preferences
     * and its structure helper cannot leak between unrelated patterns.
     */
    @ApiStatus.Internal
    public void refreshSchema(MultiblockMachineDefinition multiblockDefinition, String structureName,
                              Direction frontFacing, Direction upFacing, boolean isFlipped,
                              @Nullable Runnable onSchemaRefresh) {
        Map<BlockPos, BlockInfo> resultStructure = new HashMap<>();
        var patternSupplier = multiblockDefinition.getStructurePatterns().get(structureName);
        if (patternSupplier == null) {
            this.structureBlocks.clear();
            this.structureHelper = null;
            return;
        }
        IBlockPattern pattern = patternSupplier.get();

        if (this.structureHelper == null) {
            if (pattern instanceof BlockPattern blockPattern) {
                if (this.userSliceRepeats.isEmpty()) {
                    for (int i = 0; i < blockPattern.getSlices().length; i++) {
                        this.userSliceRepeats.put(i, blockPattern.getSlices()[i].getMinRepeats());
                    }
                }
                this.structureHelper = AbstractStructureHelper.blockPattern(this.userSliceRepeats);
            } else if (pattern instanceof ExpandablePattern expandablePattern) {
                if (this.userDimensions.isEmpty()) {
                    expandablePattern.getBoundsConstraints().apply().stream()
                            .mapToInt(Pair::left)
                            .forEach(this.userDimensions::add);
                }
                this.structureHelper = AbstractStructureHelper.expandable(this.userDimensions);
            } else {
                return;
            }
        }

        this.structureHelper.populate(this, resultStructure, pattern, this.userGlobalBlockPreferences,
                frontFacing, upFacing, isFlipped);
        this.structureBlocks.clear();
        this.structureBlocks.putAll(resultStructure);
        if (onSchemaRefresh != null) onSchemaRefresh.run();
    }

    @Override
    public int hashCode() {
        return Objects.hash(definition.getId(), userGlobalBlockPreferences, blockPreferences,
                minMaxPreferences, userSliceRepeats, userDimensions, flipped, ignorePreviewCount);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof MultiblockSchemaInfo other)) return false;
        return definition.getId().equals(other.definition.getId()) &&
                userGlobalBlockPreferences.equals(other.userGlobalBlockPreferences) &&
                blockPreferences.equals(other.blockPreferences) && minMaxPreferences.equals(other.minMaxPreferences) &&
                userSliceRepeats.equals(other.userSliceRepeats) && userDimensions.equals(other.userDimensions) &&
                flipped == other.flipped && ignorePreviewCount == other.ignorePreviewCount;
    }
}
