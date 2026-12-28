package com.deepmachines.world;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import com.deepmachines.entity.Kraken;
import com.deepmachines.entity.SeaMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraftforge.event.TickEvent;

/** Brings sea monsters to players in the ocean, also in worlds that are older than this mod. */
public final class SeaSpawns {
    private SeaSpawns() {}

    private static final int MOST = 5;

    public static void registerEvents() {
        TickEvent.LevelTickEvent.Post.BUS.addListener(event -> {
            if (event.level() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) tick(level);
        });
    }

    private static void tick(ServerLevel level) {
        long time = level.getGameTime();
        if (time % 40 == 0) for (ServerPlayer p : level.players()) visit(level, p);
        if (time % 60 != 0 || !Config.SEA_MONSTERS.get() || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || !level.getBiome(p.blockPosition()).is(BiomeTags.IS_OCEAN)) continue;
            if (level.getEntitiesOfClass(SeaMonster.class, p.getBoundingBox().inflate(56.0)).size() >= MOST) continue;
            if (!level.getEntitiesOfClass(Kraken.class, p.getBoundingBox().inflate(80.0)).isEmpty()) continue; // the boss is enough
            for (int i = 0; i < 6; i++) if (spawn(level, p)) break;
        }
    }

    private static boolean spawn(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        double a = random.nextDouble() * Math.PI * 2.0, r = 24.0 + random.nextDouble() * 20.0;
        int x = player.getBlockX() + (int) (Math.cos(a) * r), z = player.getBlockZ() + (int) (Math.sin(a) * r), sea = level.getSeaLevel();
        BlockPos pos = new BlockPos(x, Math.min(sea - 5, player.getBlockY() - 12 + random.nextInt(22)), z);
        if (!level.isLoaded(pos) || !level.getBiome(pos).is(BiomeTags.IS_OCEAN)) return false;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) if (!level.getFluidState(near).is(FluidTags.WATER) || !level.getBlockState(near).getCollisionShape(level, near).isEmpty()) return false;
        int depth = sea - pos.getY(), dice = random.nextInt(10);
        EntityType<? extends SeaMonster> type = depth < 10 ? dice < 3 ? DeepMachines.SHARK.get() : dice < 6 ? DeepMachines.JELLYFISH.get() : null
                : dice < 4 ? DeepMachines.SHARK.get() : dice < 7 ? DeepMachines.JELLYFISH.get() : DeepMachines.ANGLER_FISH.get();
        if (type == null) return true; // near the surface there are not so many
        SeaMonster monster = type.create(level, net.minecraft.world.entity.EntitySpawnReason.NATURAL);
        if (monster == null) return false;
        monster.snapTo(x + 0.5, pos.getY(), z + 0.5, random.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(monster);
        return true;
    }

    /** The advancements for finding a ship or a lab. */
    private static void visit(ServerLevel level, ServerPlayer player) {
        if (player.isSpectator() || player.getY() > level.getSeaLevel() || !Config.SITES.get() || !level.getBiome(player.blockPosition()).is(BiomeTags.IS_OCEAN)) return;
        for (SeaSites.Kind kind : SeaSites.Kind.values()) {
            SeaSites.Site site = SeaSites.inSquare(level, kind, Math.floorDiv(player.getBlockX() >> 4, kind.spacing), Math.floorDiv(player.getBlockZ() >> 4, kind.spacing));
            if (site != null && Math.hypot(site.x() - player.getX(), site.z() - player.getZ()) < 15.0 && Math.abs(player.getY() - site.floor()) < 14.0) DeepMachines.award(player, kind.id);
        }
    }
}
