package com.deepmachines.menu;

import com.deepmachines.DeepMachines;
import com.deepmachines.machine.CrusherEntity;
import com.deepmachines.machine.MachineEntity;
import com.deepmachines.machine.MachineKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The menu of all machines. Each kind has its own slots. */
public class MachineMenu extends AbstractContainerMenu {
    /** Numbers that the server sends: power / 10, progress, most progress, status, extra, option. */
    public static final int DATA = 6;

    public final MachineKind kind;
    public final Inventory inventory;
    private final ContainerData data;
    private final ContainerLevelAccess access;
    private final MachineEntity machine;

    /** Client side. */
    public MachineMenu(MachineKind kind, int id, Inventory inventory) {
        this(kind, id, inventory, new SimpleContainer(kind.slots), new SimpleContainerData(DATA), ContainerLevelAccess.NULL, null);
    }

    public MachineMenu(MachineKind kind, int id, Inventory inventory, Container container, ContainerData data, ContainerLevelAccess access, MachineEntity machine) {
        super(DeepMachines.MACHINE_MENUS.get(kind).get(), id);
        this.kind = kind;
        this.inventory = inventory;
        this.data = data;
        this.access = access;
        this.machine = machine;
        switch (kind) {
            case GENERATOR -> this.addSlot(new Slot(container, 0, 80, 44) {
                @Override public boolean mayPlace(ItemStack stack) { return inventory.player.level().fuelValues().isFuel(stack) || stack.is(DeepMachines.KRAKEN_CORE.get()); }
            });
            case DRILL -> {
                for (int i = 0; i < 9; i++) this.output(container, i, 62 + i % 3 * 18, 17 + i / 3 * 18);
                this.upgrade(container, 9, 134, 53);
            }
            case CRUSHER -> {
                this.addSlot(new Slot(container, CrusherEntity.IN, 50, 35));
                this.output(container, CrusherEntity.OUT, 110, 35);
                this.upgrade(container, 2, 152, 53);
            }
            case PUMP -> this.upgrade(container, 0, 80, 44);
            default -> {}
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, 9 + col + row * 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        this.addDataSlots(data);
    }

    private void output(Container container, int slot, int x, int y) {
        this.addSlot(new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
    }

    private void upgrade(Container container, int slot, int x, int y) {
        this.addSlot(new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(DeepMachines.SPEED_UPGRADE.get()); }
        });
    }

    public int energy() { return this.data.get(0) * 10; }
    public int progress() { return this.data.get(1); }
    public int maxProgress() { return Math.max(1, this.data.get(2)); }
    public int status() { return this.data.get(3); }
    public int extra() { return this.data.get(4); }
    public int option() { return this.data.get(5); }

    @Override
    public boolean clickMenuButton(Player player, int button) { return this.machine != null && player instanceof ServerPlayer server && this.machine.button(server, button); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        int own = this.kind.slots, hotbar = own + 27, end = own + 36;
        if (index < own) {
            if (!this.moveItemStackTo(stack, own, end, true)) return ItemStack.EMPTY;
        } else if (own == 0 || !this.moveItemStackTo(stack, 0, own, false)) {
            if (index < hotbar ? !this.moveItemStackTo(stack, hotbar, end, false) : !this.moveItemStackTo(stack, own, hotbar, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) { return stillValid(this.access, player, DeepMachines.MACHINES.get(this.kind).get()); }
}
