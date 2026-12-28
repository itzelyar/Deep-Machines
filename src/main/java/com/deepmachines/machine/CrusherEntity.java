package com.deepmachines.machine;

import com.deepmachines.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Makes two dusts out of every ore. Things that it can't crush (like diamonds) just go through, so a drill can put everything in. */
public class CrusherEntity extends MachineEntity {
    public static final int IN = 0, OUT = 1;
    private static final int TICKS = 100, POWER = 8;

    public CrusherEntity(BlockPos pos, BlockState state) { super(MachineKind.CRUSHER, pos, state); }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.time % 8 == 0) this.putOutSlot(level, pos, OUT);
        this.status = this.work();
        this.lit(level, pos, state, this.status == WORKING);
        if (this.status == WORKING && this.time % 20 == 0) level.playSound(null, pos, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.4F, 0.7F);
    }

    private int work() {
        ItemStack result = Crushing.result(this.items.get(IN)), out = this.items.get(OUT);
        this.maxProgress = TICKS * 10;
        if (result.isEmpty()) {
            this.progress = 0;
            if (this.items.get(IN).isEmpty()) return IDLE;
            if (!out.isEmpty()) return FULL;
            this.items.set(OUT, this.items.get(IN));
            this.items.set(IN, ItemStack.EMPTY);
            this.setChanged();
            return IDLE;
        }
        if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, result) || out.getCount() + result.getCount() > out.getMaxStackSize())) return FULL;
        if (!this.use(POWER)) return NO_POWER;
        this.progress += (int) Math.max(1, 10.0 * (1.0 + this.upgrades() * 0.5) * Config.MACHINE_SPEED.get());
        if (this.progress < this.maxProgress) return WORKING;
        this.progress = 0;
        this.items.get(IN).shrink(1);
        if (out.isEmpty()) this.items.set(OUT, result);
        else out.grow(result.getCount());
        return WORKING;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) { return slot == IN || super.canPlaceItem(slot, stack); }

    @Override
    protected boolean isOutput(int slot) { return slot == OUT; }
}
