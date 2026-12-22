package com.gregtechceu.gtceu.api.data.worldgen.ores;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.config.ConfigHolder;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import lombok.Getter;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

/**
 * Used for caching ore veins between generated chunks.
 * 
 * <p>
 * Uses the {@link OreGenerator} to generate new veins in case no vein is cached for a queried chunk.
 */
public class OreGenCache {

    @Getter
    private final OreGenerator oreGenerator = new OreGenerator();

    private final int oreGenerationCacheSize = ConfigHolder.INSTANCE != null ?
            ConfigHolder.INSTANCE.worldgen.oreVeins.oreGenerationChunkCacheSize : 512;

    private final int oreIndicatorCacheSize = ConfigHolder.INSTANCE != null ?
            ConfigHolder.INSTANCE.worldgen.oreVeins.oreIndicatorChunkCacheSize : 512;

    private final int veinMetadataCacheSize = Math.max(oreGenerationCacheSize, oreIndicatorCacheSize);

    private final Cache<ChunkPos, List<GeneratedVeinMetadata>> veinMetadataByOrigin = CacheBuilder.newBuilder()
            .maximumSize(veinMetadataCacheSize)
            .expireAfterAccess(30, TimeUnit.SECONDS)
            .softValues()
            .build();

    private final Cache<ChunkPos, List<GeneratedVein>> generatedVeinsByOrigin = CacheBuilder.newBuilder()
            .maximumSize(oreGenerationCacheSize)
            .expireAfterAccess(30, TimeUnit.SECONDS)
            .softValues()
            .build();

    private final Cache<ChunkPos, List<GeneratedIndicators>> indicatorsByOrigin = CacheBuilder.newBuilder()
            .maximumSize(oreIndicatorCacheSize)
            .expireAfterAccess(30, TimeUnit.SECONDS)
            .softValues()
            .build();

    private List<GeneratedVeinMetadata> getOrCreateVeinMetadata(WorldGenLevel level, ChunkGenerator generator,
                                                                ChunkPos chunkPos) {
        try {
            return veinMetadataByOrigin
                    .get(chunkPos, () -> oreGenerator.generateMetadata(level, generator, chunkPos));
        } catch (ExecutionException e) {
            GTCEu.LOGGER.error("Cannot create vein position in chunk {}", chunkPos, e);
            return List.of();
        }
    }

    /**
     * Get (or create) all veins to be generated, surrounding the supplied chunk.
     *
     * <p>
     * The search radius depends on the largest registered vein size, as well as the relevant config options.
     */
    public List<GeneratedVein> consumeChunkVeins(WorldGenLevel level, ChunkGenerator generator, ChunkAccess chunk) {
        ChunkPos center = chunk.getPos();
        int distance = OreVeinUtil.getMaxVeinSearchDistance();
        int minX = center.x - distance;
        int maxX = center.x + distance;
        int minZ = center.z - distance;
        int maxZ = center.z + distance;
        List<GeneratedVein> result = new java.util.ArrayList<>();

        // Preserve the original z-major, x-minor traversal order without allocating
        // a stream pipeline and mutable counters for every queried chunk.
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = minX; x <= maxX; x++) {
                ChunkPos origin = new ChunkPos(x, z);
                try {
                    List<GeneratedVein> veins = generatedVeinsByOrigin.get(origin,
                            () -> oreGenerator.generateOres(level,
                                    getOrCreateVeinMetadata(level, generator, origin), origin));
                    for (GeneratedVein vein : veins) {
                        if (vein != null) result.add(vein);
                    }
                } catch (ExecutionException e) {
                    GTCEu.LOGGER.error("Cannot create vein in chunk {}", origin, e);
                }
            }
        }
        return result;
    }

    /**
     * Get (or create) all indicators to be generated, surrounding the supplied chunk.
     *
     * <p>
     * The search radius depends on the largest registered indicator size, as well as the relevant config options.
     */
    public List<GeneratedIndicators> consumeChunkIndicators(WorldGenLevel level, ChunkGenerator generator,
                                                            ChunkAccess chunk) {
        ChunkPos center = chunk.getPos();
        int distance = OreVeinUtil.getMaxIndicatorSearchDistance();
        int minX = center.x - distance;
        int maxX = center.x + distance;
        int minZ = center.z - distance;
        int maxZ = center.z + distance;
        List<GeneratedIndicators> result = new java.util.ArrayList<>();

        // Keep the same traversal order as the former surrounding-chunk stream.
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = minX; x <= maxX; x++) {
                ChunkPos origin = new ChunkPos(x, z);
                try {
                    List<GeneratedIndicators> indicators = indicatorsByOrigin.get(origin,
                            () -> oreGenerator.generateIndicators(level,
                                    getOrCreateVeinMetadata(level, generator, origin), origin));
                    for (GeneratedIndicators indicator : indicators) {
                        if (indicator != null) result.add(indicator);
                    }
                } catch (ExecutionException e) {
                    GTCEu.LOGGER.error("Cannot create vein in chunk {}", origin, e);
                }
            }
        }
        return result;
    }
}
