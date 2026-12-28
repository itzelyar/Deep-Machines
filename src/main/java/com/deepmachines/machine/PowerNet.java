package com.deepmachines.machine;

import com.deepmachines.block.CableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Finds the machines that a generator can reach: next to it, or over cables. */
final class PowerNet {
    private PowerNet() {}

    private static final int MOST_CABLES = 512;

    static List<BlockPos> machines(ServerLevel level, BlockPos generator) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        seen.add(generator);
        todo.add(generator);
        int cables = 0;
        while (!todo.isEmpty()) {
            BlockPos pos = todo.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (!level.isLoaded(next) || !seen.add(next)) continue;
                if (level.getBlockState(next).getBlock() instanceof CableBlock) {
                    if (cables++ < MOST_CABLES) todo.add(next);
                } else if (level.getBlockEntity(next) instanceof MachineEntity machine && machine.kind != MachineKind.GENERATOR) {
                    found.add(next);
                }
            }
        }
        return found;
    }
}
