package com.deepmachines.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** Builds big things out of the items in your inventory and a lot of power. */
public class WorkshopEntity extends MachineEntity {
    public WorkshopEntity(BlockPos pos, BlockState state) { super(MachineKind.WORKSHOP, pos, state); }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.time % 20 == 0) {
            this.status = this.energy > 0 ? WORKING : NO_POWER;
            this.lit(level, pos, state, this.energy > 0);
        }
    }

    @Override
    public boolean button(ServerPlayer player, int button) {
        if (button < 0 || button >= Product.ALL.size()) return false;
        Product product = Product.ALL.get(button);
        boolean free = player.isCreative();
        if (!free && (this.energy < product.power() || !product.canPay(player.getInventory()))) return false;
        if (!free) {
            product.pay(player.getInventory());
            this.energy -= product.power();
            this.setChanged();
        }
        player.getInventory().placeItemBackInInventory(product.make());
        ServerLevel level = player.level();
        level.playSound(null, this.worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.1, this.worldPosition.getZ() + 0.5, 20, 0.3, 0.1, 0.3, 0.1);
        return true;
    }
}
