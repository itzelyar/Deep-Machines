package com.deepmachines.block;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.Kraken;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The machine that the people of the lab should never have built: with 3 battery parts it calls the Kraken. */
public class KrakenCallerBlock extends Block {
    public static final MapCodec<KrakenCallerBlock> CODEC = simpleCodec(KrakenCallerBlock::new);
    private static final int PRICE = 3;

    public KrakenCallerBlock(Properties properties) { super(properties); }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (server.getDifficulty() == Difficulty.PEACEFUL) return this.no(p, "caller_peaceful");
        if (!server.getEntitiesOfClass(Kraken.class, new AABB(pos).inflate(96.0)).isEmpty()) return this.no(p, "caller_there");
        if (!p.isCreative() && p.getInventory().countItem(DeepMachines.BATTERY_PART.get()) < PRICE) return this.no(p, "caller_price");
        Vec3 place = findWater(server, pos);
        if (place == null) return this.no(p, "caller_no_water");
        if (!p.isCreative()) {
            int left = PRICE;
            for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
                if (p.getInventory().getItem(i).is(DeepMachines.BATTERY_PART.get())) left -= p.getInventory().removeItem(i, left).getCount();
            }
        }
        Kraken kraken = new Kraken(DeepMachines.KRAKEN.get(), server);
        kraken.snapTo(place.x, place.y, place.z, 0.0F, 0.0F);
        int players = 0;
        for (ServerPlayer other : server.players()) if (!other.isSpectator() && other.distanceToSqr(place) < 64.0 * 64.0) players++;
        kraken.begin(place, players);
        server.addFreshEntity(kraken);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 60, 0.4, 0.6, 0.4, 0.2);
        server.playSound(null, pos, SoundEvents.CONDUIT_ACTIVATE, SoundSource.BLOCKS, 2.0F, 0.5F);
        for (ServerPlayer other : server.players()) if (other.distanceToSqr(place) < 64.0 * 64.0) other.sendSystemMessage(Component.translatable("message.deepmachines.kraken_comes").withStyle(s -> s.withColor(0x4AD0E8)));
        return InteractionResult.SUCCESS;
    }

    private InteractionResult no(ServerPlayer player, String why) {
        player.sendOverlayMessage(Component.translatable("message.deepmachines." + why));
        return InteractionResult.SUCCESS;
    }

    /** Looks for the place with the most water around the lab. */
    public static Vec3 findWater(ServerLevel level, BlockPos pos) {
        Vec3 best = null;
        int most = 0;
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2.0 * i / 12.0, r = i < 12 ? 26.0 : 34.0;
            int x = pos.getX() + (int) Math.round(Math.cos(a) * r), z = pos.getZ() + (int) Math.round(Math.sin(a) * r);
            for (int y = pos.getY() + 3; y <= level.getSeaLevel() - 8; y += 3) {
                int water = 0;
                for (int dx = -9; dx <= 9; dx += 3) for (int dy = -3; dy <= 6; dy += 3) for (int dz = -9; dz <= 9; dz += 3) {
                    if (level.getFluidState(new BlockPos(x + dx, y + dy, z + dz)).is(FluidTags.WATER)) water++;
                }
                if (water > most) {
                    most = water;
                    best = new Vec3(x + 0.5, y, z + 0.5);
                }
            }
        }
        return most >= 110 ? best : null; // out of 196
    }
}
