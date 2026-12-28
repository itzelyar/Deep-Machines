package com.deepmachines.machine;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import com.deepmachines.block.ConveyorBlock;
import com.deepmachines.block.MachineBlock;
import com.deepmachines.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.stream.IntStream;

/** What all machines can do: hold power and items, put things into chests and on conveyors, and show a menu. */
public abstract class MachineEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    // what the menu says
    public static final int WORKING = 0, NO_POWER = 1, FULL = 2, IDLE = 3, DONE = 4, NO_WATER = 5;

    public final MachineKind kind;
    protected NonNullList<ItemStack> items;
    protected int energy, progress, maxProgress = 1, status = IDLE, extra, option;
    /** Counts the ticks, so that not all machines do the slow things in the same tick. */
    protected int time;

    private final ContainerData data = new ContainerData() {
        // numbers here can't be bigger than 32767
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> energy / 10;
                case 1 -> progress;
                case 2 -> maxProgress;
                case 3 -> status;
                case 4 -> extra;
                default -> option;
            };
        }

        @Override
        public void set(int i, int value) {}

        @Override
        public int getCount() { return MachineMenu.DATA; }
    };

    protected MachineEntity(MachineKind kind, BlockPos pos, BlockState state) {
        super(DeepMachines.MACHINE_ENTITIES.get(kind).get(), pos, state);
        this.kind = kind;
        this.items = NonNullList.withSize(kind.slots, ItemStack.EMPTY);
        this.time = Math.floorMod(pos.hashCode(), 200);
    }

    protected abstract void tick(ServerLevel level, BlockPos pos, BlockState state);

    /** The block is gone, or the machine stops for another reason. */
    protected void cleanUp(ServerLevel level, BlockPos pos) {}

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineEntity machine) {
        machine.time++;
        if (level instanceof ServerLevel server) machine.tick(server, pos, state);
    }

    // ------------------------------------------------------------------ power

    public int getEnergy() { return this.energy; }

    /** Gives power to this machine and says how much it took. */
    public int give(int amount) {
        int taken = Math.max(0, Math.min(amount, this.kind.maxEnergy - this.energy));
        if (taken > 0) {
            this.energy += taken;
            this.setChanged();
        }
        return taken;
    }

    /** Takes power out for one tick of work. False = there isn't enough. */
    protected boolean use(int amount) {
        int power = Config.use(amount);
        if (this.energy < power) return false;
        this.energy -= power;
        this.setChanged();
        return true;
    }

    public int upgrades() {
        if (this.kind.upgradeSlot < 0) return 0;
        ItemStack stack = this.items.get(this.kind.upgradeSlot);
        return stack.is(DeepMachines.SPEED_UPGRADE.get()) ? Math.min(4, stack.getCount()) : 0;
    }

    protected void lit(ServerLevel level, BlockPos pos, BlockState state, boolean lit) {
        if (state.getValue(MachineBlock.LIT) != lit) level.setBlock(pos, state.setValue(MachineBlock.LIT, lit), 3);
    }

    // ------------------------------------------------------------------ putting things out

    /** Puts a stack on a conveyor or into a chest next to the machine. Gives back what didn't fit. */
    protected ItemStack putOut(ServerLevel level, BlockPos pos, ItemStack stack) {
        for (Direction side : Direction.values()) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            BlockPos next = pos.relative(side);
            if (!level.isLoaded(next)) continue;
            BlockState state = level.getBlockState(next);
            if (state.getBlock() instanceof ConveyorBlock) {
                if (side.getAxis() == Direction.Axis.Y || state.getValue(ConveyorBlock.FACING) == side.getOpposite()) continue;
                if (!ConveyorBlock.hasRoom(level, next)) continue;
                ItemEntity item = new ItemEntity(level, next.getX() + 0.5 - side.getStepX() * 0.3, next.getY() + 0.2, next.getZ() + 0.5 - side.getStepZ() * 0.3, stack.copy(), 0.0, 0.0, 0.0);
                item.setPickUpDelay(10);
                level.addFreshEntity(item);
                return ItemStack.EMPTY;
            }
            // a hopper that puts things into this machine is not a place for them
            if (state.getBlock() instanceof HopperBlock && side != Direction.DOWN) continue;
            Container container = HopperBlockEntity.getContainerAt(level, next);
            if (container != null) stack = HopperBlockEntity.addItem(this, container, stack, side.getOpposite());
        }
        return stack;
    }

    protected void putOutSlot(ServerLevel level, BlockPos pos, int slot) {
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty()) return;
        ItemStack left = this.putOut(level, pos, stack.copy());
        if (left.getCount() != stack.getCount()) {
            this.items.set(slot, left);
            this.setChanged();
        }
    }

    // ------------------------------------------------------------------ items

    /** What hoppers and conveyors may put into a slot (players too). */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == this.kind.upgradeSlot && stack.is(DeepMachines.SPEED_UPGRADE.get());
    }

    protected boolean isOutput(int slot) { return false; }

    @Override
    public int[] getSlotsForFace(Direction side) { return IntStream.range(0, this.kind.slots).toArray(); }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return slot != this.kind.upgradeSlot && this.canPlaceItem(slot, stack); }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return this.isOutput(slot); }

    @Override
    public int getContainerSize() { return this.kind.slots; }

    @Override
    protected NonNullList<ItemStack> getItems() { return this.items; }

    @Override
    protected void setItems(NonNullList<ItemStack> items) { this.items = items; }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state); // drops the items
        if (this.level instanceof ServerLevel server) this.cleanUp(server, pos);
    }

    // ------------------------------------------------------------------ menu

    @Override
    protected Component getDefaultName() { return this.kind.title(); }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new MachineMenu(this.kind, id, inventory, this, this.data, ContainerLevelAccess.create(this.level, this.worldPosition), this);
    }

    /** A button of the menu. */
    public boolean button(ServerPlayer player, int button) { return false; }

    // ------------------------------------------------------------------ saving

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        for (int i = 0; i < this.items.size(); i++) {
            if (!this.items.get(i).isEmpty()) out.store("slot" + i, ItemStack.CODEC, this.items.get(i));
        }
        out.putInt("energy", this.energy);
        out.putInt("progress", this.progress);
        out.putInt("maxProgress", this.maxProgress);
        out.putInt("extra", this.extra);
        out.putInt("option", this.option);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.items = NonNullList.withSize(this.kind.slots, ItemStack.EMPTY);
        for (int i = 0; i < this.items.size(); i++) this.items.set(i, in.read("slot" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY));
        this.energy = in.getIntOr("energy", 0);
        this.progress = in.getIntOr("progress", 0);
        this.maxProgress = Math.max(1, in.getIntOr("maxProgress", 1));
        this.extra = in.getIntOr("extra", 0);
        this.option = in.getIntOr("option", 0);
    }
}
