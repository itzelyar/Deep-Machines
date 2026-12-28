package com.deepmachines.world;

import com.deepmachines.Config;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

import java.util.Locale;
import java.util.Random;

/** Where the sunken ships and the old labs are. The places only come from the seed, so the sonar knows them before the world is there. */
public final class SeaSites {
    private SeaSites() {}

    public enum Kind {
        SHIP(14, 14, 771), LAB(26, 20, 4242);

        public final String id = this.name().toLowerCase(Locale.ROOT);
        /** One in every square of so many chunks, and how deep the water has to be. */
        final int spacing, depth, salt;

        Kind(int spacing, int depth, int salt) {
            this.spacing = spacing;
            this.depth = depth;
            this.salt = salt;
        }
    }

    public record Site(Kind kind, int x, int z, int floor) {}

    /** The site of a square, or null when the place isn't good (land, or not deep enough). */
    static Site inSquare(ServerLevel level, Kind kind, int squareX, int squareZ) {
        Random random = new Random(level.getSeed() * 31L + squareX * 341873128712L + squareZ * 132897987541L + kind.salt);
        random.nextInt();
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState state = level.getChunkSource().randomState();
        for (int tries = 0; tries < 6; tries++) { // some places in the same square
            int x = (squareX * kind.spacing + 2 + random.nextInt(kind.spacing - 4)) * 16 + 8, z = (squareZ * kind.spacing + 2 + random.nextInt(kind.spacing - 4)) * 16 + 8;
            if (!generator.getBiomeSource().getNoiseBiome(x >> 2, level.getSeaLevel() >> 2, z >> 2, state.sampler()).is(BiomeTags.IS_OCEAN)) continue;
            int floor = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
            for (int[] d : new int[][] {{0, 0}, {-10, 0}, {10, 0}, {0, -10}, {0, 10}}) {
                int y = generator.getBaseHeight(x + d[0], z + d[1], Heightmap.Types.OCEAN_FLOOR_WG, level, state);
                floor = Math.min(floor, y);
                high = Math.max(high, y);
            }
            if (high > level.getSeaLevel() - kind.depth || high - floor > 9) continue;
            return new Site(kind, x, z, (floor + high) / 2);
        }
        return null;
    }

    static Site inChunk(ServerLevel level, Kind kind, int chunkX, int chunkZ) {
        Site site = inSquare(level, kind, Math.floorDiv(chunkX, kind.spacing), Math.floorDiv(chunkZ, kind.spacing));
        return site != null && site.x >> 4 == chunkX && site.z >> 4 == chunkZ ? site : null;
    }

    public static Site nearest(ServerLevel level, int x, int z, Kind kind) {
        if (!Config.SITES.get()) return null;
        int size = kind.spacing * 16, sx = Math.floorDiv(x, size), sz = Math.floorDiv(z, size);
        Site best = null;
        double near = Double.MAX_VALUE;
        for (int ring = 0; ring <= 6; ring++) {
            for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                Site site = inSquare(level, kind, sx + dx, sz + dz);
                double distance = site == null ? Double.MAX_VALUE : Math.hypot(site.x - x, site.z - z);
                if (distance < near) {
                    near = distance;
                    best = site;
                }
            }
            if (best != null && near < ring * size) return best; // nothing in the next ring can be closer
        }
        return best;
    }
}
