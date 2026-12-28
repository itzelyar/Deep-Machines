package com.deepmachines.machine;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/** Pushes the water away and keeps a dry ball around itself. When the power is gone, the water comes back. */
public class PumpEntity extends MachineEntity {
    private static final int POWER = 8, WAIT = 100;
    private int without;

    // extra = the radius of the dry ball that is there now (0 = none)
    public PumpEntity(BlockPos pos, BlockState state) { super(MachineKind.PUMP, pos, state); }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.use(POWER)) {
            this.without = 0;
        } else if (++this.without < WAIT) { // a warning before the water comes
            if (this.extra > 0 && this.without % 20 == 1) level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.5F, 0.6F);
        } else if (this.extra > 0) {
            this.flood(level, pos, this.extra);
            this.extra = 0;
            this.setChanged();
        }
        boolean on = this.without == 0;
        if (on && this.time % 20 == 0) {
            int radius = Config.PUMP_RADIUS.get() + this.upgrades();
            if (this.extra > radius) this.flood(level, pos, this.extra); // somebody took an upgrade out
            boolean water = this.dry(level, pos, radius) || this.extra > 0;
            this.extra = water ? radius : 0;
            this.setChanged();
        }
        this.status = !on ? NO_POWER : this.extra > 0 ? WORKING : NO_WATER;
        this.lit(level, pos, state, this.status == WORKING);
        if (this.status == WORKING && this.time % 40 == 0) level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.1, 0.0, 0.1, 0.02);
    }

    private static double shell(int x, int y, int z) { return Math.sqrt(x * x + y * y + z * z); }

    /** Walls where water touches the ball, and no water inside. True = there was water. */
    private boolean dry(ServerLevel level, BlockPos pos, int radius) {
        boolean found = false;
        // first the walls, so that no water runs in
        for (int pass = 0; pass < 2; pass++) {
            for (int x = -radius - 1; x <= radius + 1; x++) for (int y = -radius - 1; y <= radius + 1; y++) for (int z = -radius - 1; z <= radius + 1; z++) {
                double d = shell(x, y, z);
                boolean wall = d > radius - 0.5 && d <= radius + 0.6, inside = d <= radius - 0.5;
                if (pass == 0 ? !wall : !inside) continue;
                BlockPos at = pos.offset(x, y, z);
                if (!level.isLoaded(at) || level.isOutsideBuildHeight(at)) continue;
                BlockState state = level.getBlockState(at);
                if (state.is(DeepMachines.BUBBLE_WALL.get())) {
                    found = true;
                    if (inside) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2);
                    continue;
                }
                if (!state.getFluidState().is(FluidTags.WATER)) continue;
                found = true;
                BlockState empty = inside ? Blocks.AIR.defaultBlockState() : DeepMachines.BUBBLE_WALL.get().defaultBlockState();
                if (state.getBlock() instanceof LiquidBlock || !state.hasProperty(BlockStateProperties.WATERLOGGED)) level.setBlock(at, empty, 2);
                else if (inside) level.setBlock(at, state.setValue(BlockStateProperties.WATERLOGGED, false), 2);
            }
        }
        return found;
    }

    /** The walls become water, and it runs into everything that is open. A closed house stays dry. */
    private void flood(ServerLevel level, BlockPos pos, int radius) {
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        int top = Integer.MIN_VALUE;
        for (int x = -radius - 1; x <= radius + 1; x++) for (int y = -radius - 1; y <= radius + 1; y++) for (int z = -radius - 1; z <= radius + 1; z++) {
            double d = shell(x, y, z);
            if (d <= radius - 0.5 || d > radius + 0.6) continue;
            BlockPos at = pos.offset(x, y, z);
            if (!level.isLoaded(at) || !level.getBlockState(at).is(DeepMachines.BUBBLE_WALL.get())) continue;
            todo.add(at);
            seen.add(at);
            top = Math.max(top, at.getY());
        }
        while (!todo.isEmpty()) {
            BlockPos at = todo.poll();
            level.setBlock(at, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            for (Direction side : Direction.values()) {
                BlockPos next = at.relative(side);
                if (next.getY() > top || shell(next.getX() - pos.getX(), next.getY() - pos.getY(), next.getZ() - pos.getZ()) > radius - 0.5 || !level.isLoaded(next)) continue;
                if (level.getBlockState(next).isAir() && seen.add(next)) todo.add(next);
            }
        }
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 1.5F, 0.7F);
    }

    @Override
    protected void cleanUp(ServerLevel level, BlockPos pos) {
        if (this.extra > 0) this.flood(level, pos, this.extra);
        this.extra = 0;
    }
}
