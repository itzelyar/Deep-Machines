package com.deepmachines.world;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import com.deepmachines.block.CableBlock;
import com.deepmachines.block.MachineBlock;
import com.deepmachines.machine.MachineKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.Random;

/** Runs in every chunk of the ocean, and builds a ship or a lab where SeaSites wants one. */
public class SeaSiteFeature extends Feature<NoneFeatureConfiguration> {
    private static final BlockState WATER = Blocks.WATER.defaultBlockState(), AIR = Blocks.AIR.defaultBlockState();

    private static final Block WOOL = vanilla("white_wool"), WINDOW = vanilla("light_blue_stained_glass");

    private static Block vanilla(String name) { return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(name)); }

    public SeaSiteFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        ServerLevel level = context.level().getLevel();
        if (level.dimension() != Level.OVERWORLD || !Config.SITES.get()) return false;
        int cx = context.origin().getX() >> 4, cz = context.origin().getZ() >> 4;
        SeaSites.Site lab = SeaSites.inChunk(level, SeaSites.Kind.LAB, cx, cz);
        if (lab != null) {
            new Builder(context.level(), lab).lab();
            return true;
        }
        SeaSites.Site ship = SeaSites.inChunk(level, SeaSites.Kind.SHIP, cx, cz);
        if (ship == null) return false;
        new Builder(context.level(), ship).ship();
        return true;
    }

    /** a goes along the ship, b to the side, h up. A site can be turned. */
    private static final class Builder {
        private final WorldGenLevel level;
        private final SeaSites.Site site;
        private final Random random;
        private final boolean turned;

        private Builder(WorldGenLevel level, SeaSites.Site site) {
            this.level = level;
            this.site = site;
            this.random = new Random(site.x() * 31L + site.z() * 17L + level.getSeed());
            this.random.nextInt();
            this.turned = this.random.nextBoolean();
        }

        private BlockPos at(int a, int h, int b) { return this.turned ? new BlockPos(this.site.x() + b, this.site.floor() + h, this.site.z() + a) : new BlockPos(this.site.x() + a, this.site.floor() + h, this.site.z() + b); }

        private void set(int a, int h, int b, BlockState state) { this.level.setBlock(this.at(a, h, b), state, 2); }

        private void set(int a, int h, int b, Block block) { this.set(a, h, b, block.defaultBlockState()); }

        private void chest(int a, int h, int b, String loot, boolean wet) {
            BlockPos pos = this.at(a, h, b);
            this.level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, this.turned ? Direction.EAST : Direction.SOUTH).setValue(BlockStateProperties.WATERLOGGED, wet), 2);
            if (this.level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest) chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, DeepMachines.id("chests/" + loot)), this.random.nextLong());
        }

        private Block wood() {
            int r = this.random.nextInt(10);
            return r < 5 ? Blocks.DARK_OAK_PLANKS : r < 9 ? Blocks.SPRUCE_PLANKS : Blocks.MOSS_BLOCK;
        }

        private BlockState beam(boolean up) {
            BlockState log = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
            return up ? log : log.setValue(RotatedPillarBlock.AXIS, this.turned ? Direction.Axis.X : Direction.Axis.Z);
        }

        // ------------------------------------------------------------------ the ship

        /** How high this place of the ship is: it lies on its side and is broken in the middle. */
        private int lift(int a, int b) { return (int) Math.floor(b * 0.28 + (a > 2 ? (a - 2) * -0.12 : a * 0.05)) - 1; }

        private double half(int a) { return 4.3 * Math.sqrt(Math.max(0.0, 1.0 - Math.pow(Math.abs(a + 0.5) / 15.0, 2.6))); }

        /** No kelp in front of it. */
        private void clear(int a0, int a1, int b0, int b1, int high) {
            for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) for (int h = high; h >= -8; h--) {
                BlockState state = this.level.getBlockState(this.at(a, h, b));
                if (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT) || state.is(Blocks.TALL_SEAGRASS)) this.set(a, h, b, WATER);
            }
        }

        private void ship() {
            this.clear(-18, 18, -10, 12, 24);
            for (int a = -14; a <= 14; a++) {
                if (a == 2 || a == 3 && this.random.nextBoolean()) continue; // here it broke
                boolean edge = a >= 1 && a <= 4;
                for (int h = 0; h <= 5; h++) {
                    double wide = this.half(a) * (0.45 + 0.11 * h);
                    if (h == 0 && Math.abs(a) > 11) continue;
                    for (int b = -6; b <= 6; b++) {
                        int y = h + this.lift(a, b);
                        if (Math.abs(b) > wide + 0.5) continue;
                        boolean wall = Math.abs(b) > wide - 0.6 || h == 0 || Math.abs(a) >= 13;
                        if (h == 5 && !wall) continue;
                        if (wall || h == 4) {
                            if (this.random.nextInt(100) < (edge ? 45 : h == 4 ? 22 : 9)) this.set(a, y, b, WATER);
                            else this.set(a, y, b, a % 5 == 0 && wall ? Blocks.STRIPPED_DARK_OAK_LOG : this.wood());
                        } else {
                            this.set(a, y, b, WATER);
                        }
                    }
                }
            }
            // the captain's room at the back
            for (int a = -12; a <= -6; a++) for (int b = -3; b <= 3; b++) for (int h = 5; h <= 8; h++) {
                boolean wall = a == -12 || a == -6 || Math.abs(b) == 3 || h == 8;
                int y = h + this.lift(a, b);
                boolean window = h == 6 && (a == -9 || b == 0 && a == -12), door = a == -6 && b == 0 && h < 7;
                if (!wall || door || window || this.random.nextInt(100) < 14) this.set(a, y, b, window && this.random.nextBoolean() ? DeepMachines.DEEP_LAMP.get().defaultBlockState() : WATER);
                else this.set(a, y, b, this.wood());
            }
            // one mast still stands, the other one lies there
            for (int h = 1; h <= 13; h++) this.set(-3, h + this.lift(-3, 0), 0, this.beam(true));
            for (int b = -4; b <= 4; b++) this.set(-3, 11 + this.lift(-3, 0), b, this.beam(false));
            for (int b = -3; b <= 3; b++) for (int h = 7; h <= 10; h++) if (b != 0 && this.random.nextInt(100) < 62 - (10 - h) * 9) this.set(-3, h + this.lift(-3, 0), b, WOOL);
            for (int b = 1; b <= 10; b++) this.set(8, 5 + this.lift(8, 0) - (b > 5 ? (b - 5) : 0), b, this.beam(false));
            for (int i = 1; i <= 3; i++) this.set(14 + i, 5 + this.lift(14, 0) + i / 2, 0, this.beam(true));
            // things inside
            this.chest(-8, 1 + this.lift(-8, 0), 0, "ship", true);
            this.chest(8, 1 + this.lift(8, 0), 0, "ship", true);
            this.chest(-10, 5 + this.lift(-10, 1), 1, "captain", true);
            for (int[] p : new int[][] {{-5, 1}, {-10, -1}, {6, 1}, {10, 0}}) this.set(p[0], 1 + this.lift(p[0], p[1]), p[1], Blocks.BARREL);
            this.set(-7, 1 + this.lift(-7, 1), 1, DeepMachines.DEEP_LAMP.get());
            this.set(7, 1 + this.lift(7, -1), -1, DeepMachines.DEEP_LAMP.get());
        }

        // ------------------------------------------------------------------ the lab

        private static final int R = 9;

        private void wall(int a, int h, int b) { this.set(a, h, b, this.random.nextInt(9) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.DEEPSLATE_TILES); }

        /** A room made of boxes: walls, a floor, and air (or water) inside. */
        private void room(int a0, int a1, int b0, int b1, int high, boolean wet) {
            for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) {
                for (int h = -5; h < 0; h++) this.set(a, h, b, Blocks.DEEPSLATE_BRICKS);
                for (int h = 0; h <= high; h++) {
                    boolean side = a == a0 || a == a1 || b == b0 || b == b1;
                    if (h == 0) this.set(a, h, b, (a + b) % 4 == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE);
                    else if (h == high) this.wall(a, h, b);
                    else if (side) {
                        if (h == 2 && (a + b) % 3 == 0) this.set(a, h, b, WINDOW);
                        else this.wall(a, h, b);
                    } else this.set(a, h, b, wet ? WATER : AIR);
                }
            }
        }

        private void lab() {
            this.clear(-22, 22, -12, 18, 24);
            this.foundation();
            this.room(-20, -11, -4, 4, 5, false);
            this.room(11, 20, -4, 4, 5, true);
            this.dome();
            // the ways from the dome to the rooms
            for (int a = 7; a <= 11; a++) for (int s = -1; s <= 1; s += 2) for (int b = -2; b <= 2; b++) for (int h = 0; h <= 4; h++) {
                boolean inside = Math.abs(b) <= 1 && h >= 1 && h <= 3;
                if (inside) this.set(a * s, h, b, s > 0 && a == 10 ? DeepMachines.BUBBLE_WALL.get().defaultBlockState() : s > 0 && a > 10 ? WATER : AIR);
                else if (h == 0) this.set(a * s, h, b, Blocks.POLISHED_DEEPSLATE);
                else if (a > 7) this.wall(a * s, h, b);
            }
            // the door to the sea: you can walk through, the water can't
            for (int b = R - 1; b <= R + 3; b++) for (int a = -2; a <= 2; a++) for (int h = 0; h <= 4; h++) {
                boolean inside = Math.abs(a) <= 1 && h >= 1 && h <= 3;
                if (inside) this.set(a, h, b, b == R + 2 ? DeepMachines.BUBBLE_WALL.get().defaultBlockState() : b > R + 2 ? WATER : AIR);
                else if (b <= R + 2 && b >= R - 1) this.wall(a, h, b);
            }
            for (int b = R + 3; b <= R + 6; b++) for (int a = -2; a <= 2; a++) for (int h = 1; h <= 4; h++) this.set(a, h, b, WATER);
            this.set(-2, 5, R + 2, DeepMachines.DEEP_LAMP.get());
            this.set(2, 5, R + 2, DeepMachines.DEEP_LAMP.get());
            this.middle();
            this.store();
            this.broken();
        }

        private void foundation() {
            for (int a = -R - 1; a <= R + 1; a++) for (int b = -R - 1; b <= R + 3; b++) {
                if (b <= R + 1 ? Math.hypot(a, b) > R + 1.2 : Math.abs(a) > 2) continue;
                for (int h = -6; h < 0; h++) this.set(a, h, b, Blocks.DEEPSLATE_BRICKS);
            }
        }

        private void dome() {
            for (int a = -R - 1; a <= R + 1; a++) for (int b = -R - 1; b <= R + 1; b++) for (int h = 0; h <= R + 1; h++) {
                double d = Math.sqrt(a * a + b * b + h * h);
                if (d > R + 0.5) continue;
                if (h == 0) {
                    boolean ring = Math.round(Math.hypot(a, b)) % 4 == 0;
                    this.set(a, h, b, ring ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE);
                } else if (d > R - 0.5) {
                    boolean rib = a == 0 || b == 0 || Math.abs(a) == Math.abs(b) || h == 1 || h == 6;
                    this.set(a, h, b, rib ? Blocks.DEEPSLATE_TILES : Blocks.GLASS);
                } else {
                    this.set(a, h, b, AIR);
                }
            }
        }

        private void middle() {
            // a big glass tube with the caller in it
            for (int[] p : new int[][] {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}}) {
                for (int h = 1; h <= 4; h++) this.set(p[0], h, p[1], h == 4 ? DeepMachines.DEEP_LAMP.get() : Blocks.POLISHED_DEEPSLATE);
            }
            this.set(0, 0, 0, Blocks.SEA_LANTERN);
            this.set(0, 1, 0, DeepMachines.KRAKEN_CALLER.get());
            for (int[] p : new int[][] {{-6, -4}, {6, -4}, {-6, 4}, {6, 4}}) this.set(p[0], 0, p[1], Blocks.SEA_LANTERN);
            this.set(0, R, 0, DeepMachines.DEEP_LAMP.get());
            this.set(-5, 1, -4, Blocks.BOOKSHELF);
            this.set(-5, 1, -5, Blocks.BOOKSHELF);
            this.set(-5, 2, -4, Blocks.BOOKSHELF);
            this.set(5, 1, -5, Blocks.CRAFTING_TABLE);
            this.set(4, 1, -6, Blocks.CAULDRON);
            this.chest(5, 1, -4, "lab", false);
        }

        private void store() {
            this.set(-19, 1, -3, this.machine(MachineKind.GENERATOR));
            this.set(-18, 1, -3, DeepMachines.CABLE.get().defaultBlockState().setValue(this.turned ? CableBlock.NORTH : CableBlock.WEST, true).setValue(this.turned ? CableBlock.SOUTH : CableBlock.EAST, true));
            this.set(-17, 1, -3, this.machine(MachineKind.CRUSHER));
            this.set(-15, 1, -3, this.machine(MachineKind.WORKSHOP));
            this.chest(-19, 1, 3, "lab", false);
            this.chest(-15, 1, 3, "lab", false);
            this.set(-17, 1, 3, Blocks.BARREL);
            this.set(-17, 5, 0, DeepMachines.DEEP_LAMP.get());
            this.set(-13, 5, 0, DeepMachines.DEEP_LAMP.get());
        }

        private BlockState machine(MachineKind kind) { return DeepMachines.MACHINES.get(kind).get().defaultBlockState().setValue(MachineBlock.FACING, this.turned ? Direction.EAST : Direction.SOUTH); }

        /** Something broke in here from outside. */
        private void broken() {
            for (int a = 16; a <= 20; a++) for (int b = -4; b <= 4; b++) for (int h = 1; h <= 5; h++) {
                if (Math.hypot(Math.hypot(a - 20, b - 1), (h - 3) * 1.2) < 3.4 + this.random.nextDouble()) this.set(a, h, b, WATER);
            }
            this.chest(13, 1, -3, "lab_broken", true);
            this.set(13, 5, 2, DeepMachines.DEEP_LAMP.get());
            for (int i = 0; i < 9; i++) this.set(12 + this.random.nextInt(8), 1, -3 + this.random.nextInt(7), this.random.nextBoolean() ? Blocks.COBBLED_DEEPSLATE : Blocks.PRISMARINE);
            this.chest(13, 1, -3, "lab_broken", true);
        }
    }
}
