package com.deepmachines.machine;

import com.deepmachines.entity.Submarine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Fills the batteries of submarines that are close. */
public class ChargerEntity extends MachineEntity {
    private static final double RANGE = 6.0;
    private static final int PER_TICK = 40;

    private List<Submarine> close = List.of();

    // extra = how many submarines it charges
    public ChargerEntity(BlockPos pos, BlockState state) { super(MachineKind.CHARGER, pos, state); }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.time % 10 == 0) this.close = level.getEntitiesOfClass(Submarine.class, new AABB(pos).inflate(RANGE), s -> s.isAlive() && s.getEnergy() < Submarine.MAX_ENERGY);
        this.extra = 0;
        for (Submarine sub : this.close) {
            if (sub.isRemoved() || this.energy <= 0) continue;
            int given = sub.charge(Math.min(PER_TICK, this.energy));
            if (given <= 0) continue;
            this.energy -= given;
            this.extra++;
            this.setChanged();
            if (this.time % 10 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sub.getX(), sub.getY() + 1.0, sub.getZ(), 6, 0.9, 0.6, 0.9, 0.05);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.05);
            }
        }
        this.status = this.energy <= 0 ? NO_POWER : this.extra > 0 ? WORKING : IDLE;
        this.lit(level, pos, state, this.status == WORKING);
    }
}
