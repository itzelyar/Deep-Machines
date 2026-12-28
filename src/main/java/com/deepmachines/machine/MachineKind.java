package com.deepmachines.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/** All machines. */
public enum MachineKind {
    GENERATOR(1, 20000, -1, 13, GeneratorEntity::new),
    DRILL(10, 10000, 9, 7, DrillEntity::new),
    CRUSHER(3, 10000, 2, 0, CrusherEntity::new),
    WORKSHOP(0, 60000, -1, 7, WorkshopEntity::new),
    PUMP(1, 20000, 0, 10, PumpEntity::new),
    CHARGER(0, 40000, -1, 10, ChargerEntity::new);

    @FunctionalInterface
    public interface Maker {
        MachineEntity make(BlockPos pos, BlockState state);
    }

    public final String id = this.name().toLowerCase(Locale.ROOT);
    /** Slots inside, the most power it can hold, the slot for speed upgrades (-1 = none), and its light when it works. */
    public final int slots, maxEnergy, upgradeSlot, light;
    public final Maker maker;

    MachineKind(int slots, int maxEnergy, int upgradeSlot, int light, Maker maker) {
        this.slots = slots;
        this.maxEnergy = maxEnergy;
        this.upgradeSlot = upgradeSlot;
        this.light = light;
        this.maker = maker;
    }

    public Component title() { return Component.translatable("block.deepmachines." + this.id); }
}
