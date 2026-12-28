package com.deepmachines.machine;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

/** Something the workshop can build. */
public record Product(Supplier<Item> item, int count, int basePower, List<Part> parts) {
    public record Part(Supplier<Item> item, int count) {}

    private static Part p(Item item, int count) { return new Part(() -> item, count); }

    private static Part p(Supplier<Item> item, int count) { return new Part(item, count); }

    public static final List<Product> ALL = List.of(
            new Product(() -> DeepMachines.DIVING_HELMET.get(), 1, 4000, List.of(p(Items.COPPER_INGOT, 6), p(Items.GLASS, 3), p(Items.GLOWSTONE_DUST, 4))),
            new Product(() -> DeepMachines.AIR_TANK.get(), 1, 6000, List.of(p(Items.IRON_INGOT, 8), p(Items.COPPER_INGOT, 6), p(Items.GLASS_BOTTLE, 2))),
            new Product(() -> DeepMachines.DIVING_LEGGINGS.get(), 1, 4000, List.of(p(Items.LEATHER, 6), p(Items.DRIED_KELP, 6), p(Items.COPPER_INGOT, 4))),
            new Product(() -> DeepMachines.FLIPPERS.get(), 1, 3000, List.of(p(Items.LEATHER, 4), p(Items.DRIED_KELP, 8))),
            new Product(() -> DeepMachines.HARPOON_GUN.get(), 1, 6000, List.of(p(Items.IRON_INGOT, 8), p(Items.CROSSBOW, 1), p(Items.STRING, 6), p(Items.TRIPWIRE_HOOK, 1))),
            new Product(() -> DeepMachines.FARM_ROBOT_ITEM.get(), 1, 10000, List.of(p(() -> DeepMachines.MACHINE_FRAME.get(), 1), p(Items.IRON_HOE, 1), p(Items.OBSERVER, 1), p(Items.REDSTONE, 6))),
            new Product(() -> DeepMachines.SUBMARINE_ITEM.get(), 1, 30000, List.of(p(() -> DeepMachines.MACHINE_FRAME.get(), 3), p(Items.IRON_BLOCK, 5), p(Items.GLASS, 6), p(Items.CHEST, 1), p(Items.REDSTONE_BLOCK, 1))),
            new Product(() -> DeepMachines.DRILL_ARM.get(), 1, 15000, List.of(p(() -> DeepMachines.MACHINE_FRAME.get(), 1), p(() -> DeepMachines.TITANIUM_INGOT.get(), 6), p(Items.DIAMOND, 3))),
            new Product(() -> DeepMachines.TORPEDO_LAUNCHER.get(), 1, 12000, List.of(p(() -> DeepMachines.MACHINE_FRAME.get(), 1), p(() -> DeepMachines.TITANIUM_INGOT.get(), 5), p(Items.DISPENSER, 1))),
            new Product(() -> DeepMachines.TORPEDO.get(), 4, 2000, List.of(p(Items.IRON_INGOT, 2), p(Items.GUNPOWDER, 3), p(Items.REDSTONE, 1))),
            new Product(() -> DeepMachines.ARMOR_PLATES.get(), 1, 15000, List.of(p(() -> DeepMachines.TITANIUM_INGOT.get(), 12), p(Items.IRON_BLOCK, 2))),
            new Product(() -> DeepMachines.SONAR.get(), 1, 5000, List.of(p(Items.COMPASS, 1), p(Items.COPPER_INGOT, 6), p(Items.REDSTONE, 4), p(Items.GLASS, 2))),
            new Product(() -> DeepMachines.SHARK_SWORD.get(), 1, 8000, List.of(p(() -> DeepMachines.SHARK_TOOTH.get(), 8), p(() -> DeepMachines.TITANIUM_INGOT.get(), 3), p(Items.STICK, 1))),
            new Product(() -> DeepMachines.BIG_BATTERY.get(), 1, 15000, List.of(p(() -> DeepMachines.BATTERY_PART.get(), 6), p(() -> DeepMachines.TITANIUM_INGOT.get(), 3), p(Items.COPPER_INGOT, 8))),
            new Product(() -> DeepMachines.DEEP_LAMP.get().asItem(), 8, 1000, List.of(p(() -> DeepMachines.ANGLER_LIGHT.get(), 1), p(Items.GLASS, 4))),
            new Product(() -> DeepMachines.SPEED_UPGRADE.get(), 1, 5000, List.of(p(() -> DeepMachines.TITANIUM_INGOT.get(), 2), p(Items.GOLD_INGOT, 4), p(Items.REDSTONE, 4))));

    public int power() { return Math.min(MachineKind.WORKSHOP.maxEnergy, Config.use(this.basePower)); }

    public ItemStack make() { return new ItemStack(this.item.get(), this.count); }

    public static int count(Inventory inventory, Item item) {
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    public boolean canPay(Inventory inventory) {
        for (Part part : this.parts) if (count(inventory, part.item.get()) < part.count) return false;
        return true;
    }

    void pay(Inventory inventory) {
        for (Part part : this.parts) {
            int left = part.count;
            for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
                ItemStack stack = inventory.getItem(i);
                if (!stack.is(part.item.get())) continue;
                int taken = Math.min(left, stack.getCount());
                inventory.removeItem(i, taken);
                left -= taken;
            }
        }
    }
}
