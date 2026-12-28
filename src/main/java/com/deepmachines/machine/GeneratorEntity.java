package com.deepmachines.machine;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Burns coal (or anything else that burns, and with a Kraken Core it never stops) and gives power to all machines it can reach. */
public class GeneratorEntity extends MachineEntity {
    private static final int CORE_POWER = 5, MOST_PER_TICK = 400, ENOUGH = 20;
    private List<BlockPos> machines = List.of();

    public GeneratorEntity(BlockPos pos, BlockState state) { super(MachineKind.GENERATOR, pos, state); }

    // progress = ticks that the fire still burns, maxProgress = ticks of the whole fuel, extra = machines it can reach
    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.time % 20 == 0) {
            this.machines = PowerNet.machines(level, pos);
            this.extra = this.machines.size();
        }
        int power = Config.GENERATOR_POWER.get();
        boolean core = this.items.get(0).is(DeepMachines.KRAKEN_CORE.get());
        if (core) {
            power *= CORE_POWER;
            this.progress = this.maxProgress = 100; // it burns forever
        }
        boolean room = this.energy + power <= this.kind.maxEnergy;
        if (this.progress <= 0 && room) this.light(level);
        if (this.progress > 0 && room) { // a full generator saves its coal
            if (!core) this.progress--;
            this.energy += power;
            this.setChanged();
        }
        this.status = this.progress <= 0 ? IDLE : room ? WORKING : FULL;
        this.lit(level, pos, state, this.progress > 0);
        this.share(level);
    }

    private void light(ServerLevel level) {
        ItemStack fuel = this.items.get(0);
        int burn = fuel.isEmpty() ? 0 : level.fuelValues().burnDuration(fuel);
        if (burn <= 0) return;
        // the menu can't show bigger numbers, and nothing burns that long anyway
        this.progress = this.maxProgress = Math.min(32000, burn);
        if (fuel.is(Items.LAVA_BUCKET)) this.items.set(0, new ItemStack(Items.BUCKET));
        else fuel.shrink(1);
        this.setChanged();
    }

    /** Machines with little power come first. So a drill always gets what it needs, and the big batteries get the rest. */
    private void share(ServerLevel level) {
        if (this.energy <= 0 || this.machines.isEmpty()) return;
        List<MachineEntity> hungry = new ArrayList<>();
        for (BlockPos pos : this.machines) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof MachineEntity m && m.kind != MachineKind.GENERATOR && m.energy < m.kind.maxEnergy) hungry.add(m);
        }
        hungry.sort(Comparator.comparingInt(m -> m.energy));
        int left = Math.min(this.energy, MOST_PER_TICK);
        for (int most = ENOUGH; most <= MOST_PER_TICK; most += MOST_PER_TICK - ENOUGH) {
            for (MachineEntity machine : hungry) {
                if (left <= 0) break;
                int given = machine.give(Math.min(most, left));
                left -= given;
                this.energy -= given;
            }
        }
        this.setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) { return this.level != null && (this.level.fuelValues().isFuel(stack) || stack.is(DeepMachines.KRAKEN_CORE.get())); }

    @Override
    protected boolean isOutput(int slot) { return this.items.get(slot).is(Items.BUCKET); }
}
