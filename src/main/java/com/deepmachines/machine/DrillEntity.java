package com.deepmachines.machine;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import com.deepmachines.block.CableBlock;
import com.deepmachines.block.DrillPipeBlock;
import com.deepmachines.block.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Digs a square hole below itself, one layer after the other, down to the bedrock. It works in the ocean too. */
public class DrillEntity extends MachineEntity {
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));
    private static final int OUT = 9, POWER = 10;

    /** The layer below the drill that it works on (1 = the first one), and the block in it. */
    private int index;

    // extra = how deep it is, option: 0 = only ores, 1 = everything
    public DrillEntity(BlockPos pos, BlockState state) {
        super(MachineKind.DRILL, pos, state);
        this.extra = 1;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (this.time % 4 == 0) {
            for (int i = 0; i < OUT; i++) this.putOutSlot(level, pos, i);
        }
        this.status = this.work(level, pos);
        this.lit(level, pos, state, this.status == WORKING);
        if (this.status == WORKING && this.time % 16 == 0) level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.25F, 0.6F);
    }

    private int work(ServerLevel level, BlockPos pos) {
        if (!this.hasRoom()) return FULL;
        BlockPos target = this.find(level, pos);
        if (target == null) return pos.getY() - this.extra < level.getMinY() ? DONE : WORKING;
        BlockState block = level.getBlockState(target);
        if (!this.use(POWER)) return NO_POWER;
        this.maxProgress = (int) Math.ceil(10.0 * Math.min(170.0, 8.0 + block.getDestroySpeed(level, target) * 6.0));
        this.progress += (int) Math.max(1, 10.0 * (1.0 + this.upgrades() * 0.5) * Config.MACHINE_SPEED.get());
        if (this.progress < this.maxProgress) return WORKING;
        this.progress = 0;
        if (this.keeps(block)) {
            for (ItemStack drop : Block.getDrops(block, level, target, null, null, new ItemStack(Items.DIAMOND_PICKAXE))) {
                ItemStack left = this.store(drop);
                if (!left.isEmpty()) Block.popResource(level, pos.above(), left);
            }
        }
        level.destroyBlock(target, false);
        return WORKING;
    }

    /** The next block to dig, or null when there is none (yet). Goes to the next layer when one is empty. */
    private BlockPos find(ServerLevel level, BlockPos pos) {
        int r = Config.DRILL_RADIUS.get(), wide = r * 2 + 1;
        for (int i = 0; i < 80; i++) {
            if (pos.getY() - this.extra < level.getMinY()) return null;
            if (this.index >= wide * wide) {
                this.pipe(level, pos);
                this.index = 0;
                this.extra++;
                this.setChanged();
                continue;
            }
            BlockPos target = pos.offset(this.index % wide - r, -this.extra, this.index / wide - r);
            BlockState state = level.getBlockState(target);
            if (this.canDig(level, target, state)) return target;
            this.index++;
        }
        return null;
    }

    private boolean canDig(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.hasBlockEntity()) return false;
        if (state.getBlock() instanceof DrillPipeBlock || state.getBlock() instanceof MachineBlock || state.getBlock() instanceof CableBlock) return false;
        return state.getDestroySpeed(level, pos) >= 0.0F && !state.is(DeepMachines.BUBBLE_WALL.get());
    }

    /** The pipe grows into the hole. */
    private void pipe(ServerLevel level, BlockPos pos) {
        BlockPos at = pos.below(this.extra), above = at.above();
        BlockState old = level.getBlockState(at);
        if (!old.isAir() && !(old.getBlock() instanceof LiquidBlock)) return;
        if (this.extra > 1 && !(level.getBlockState(above).getBlock() instanceof DrillPipeBlock)) return;
        if (this.extra > 1) level.setBlock(above, level.getBlockState(above).setValue(DrillPipeBlock.HEAD, false), 2);
        level.setBlock(at, DeepMachines.DRILL_PIPE.get().defaultBlockState().setValue(DrillPipeBlock.WATERLOGGED, old.getFluidState().is(FluidTags.WATER)), 3);
    }

    private boolean keeps(BlockState state) {
        if (this.option == 1 || state.is(ORES)) return true;
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return name.startsWith("raw_") || name.equals("amethyst_cluster") || name.equals("ancient_debris");
    }

    private boolean hasRoom() {
        for (int i = 0; i < OUT; i++) if (this.items.get(i).isEmpty()) return true;
        return false;
    }

    private ItemStack store(ItemStack stack) {
        for (int i = 0; i < OUT && !stack.isEmpty(); i++) {
            ItemStack here = this.items.get(i);
            if (here.isEmpty()) {
                this.items.set(i, stack);
                return ItemStack.EMPTY;
            }
            if (ItemStack.isSameItemSameComponents(here, stack)) {
                int moved = Math.min(stack.getCount(), here.getMaxStackSize() - here.getCount());
                here.grow(moved);
                stack.shrink(moved);
            }
        }
        return stack;
    }

    @Override
    public boolean button(ServerPlayer player, int button) {
        if (button != 0) return false;
        this.option = 1 - this.option;
        this.setChanged();
        return true;
    }

    @Override
    protected boolean isOutput(int slot) { return slot < OUT; }
}
