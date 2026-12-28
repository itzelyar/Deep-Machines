package com.deepmachines.machine;

import com.deepmachines.DeepMachines;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** What comes out of a crusher. */
public final class Crushing {
    private Crushing() {}

    private record Recipe(Predicate<ItemStack> in, Supplier<ItemStack> out) {}

    private static final List<Recipe> RECIPES = new ArrayList<>();

    static {
        // two dusts from every ore: that is twice as many ingots
        metal("iron", () -> DeepMachines.IRON_DUST.get());
        metal("gold", () -> DeepMachines.GOLD_DUST.get());
        metal("copper", () -> DeepMachines.COPPER_DUST.get());
        metal("titanium", () -> DeepMachines.TITANIUM_DUST.get());
        ore("coal", Items.COAL, 3);
        ore("diamond", Items.DIAMOND, 2);
        ore("emerald", Items.EMERALD, 2);
        ore("lapis", Items.LAPIS_LAZULI, 14);
        ore("redstone", Items.REDSTONE, 10);
        ore("quartz", Items.QUARTZ, 4);
        item(Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP, 2);
        item(Items.COBBLESTONE, Items.GRAVEL, 1);
        item(Items.STONE, Items.GRAVEL, 1);
        item(Items.COBBLED_DEEPSLATE, Items.GRAVEL, 1);
        item(Items.GRAVEL, Items.SAND, 1);
        item(Items.SANDSTONE, Items.SAND, 4);
        item(Items.BONE, Items.BONE_MEAL, 6);
        item(Items.BLAZE_ROD, Items.BLAZE_POWDER, 4);
    }

    private static TagKey<Item> tag(String name) { return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", name)); }

    private static void metal(String name, Supplier<Item> dust) {
        TagKey<Item> raw = tag("raw_materials/" + name), ore = tag("ores/" + name);
        RECIPES.add(new Recipe(s -> s.is(raw) || s.is(ore), () -> new ItemStack(dust.get(), 2)));
    }

    private static void ore(String name, ItemLike out, int count) {
        TagKey<Item> ore = tag("ores/" + name);
        RECIPES.add(new Recipe(s -> s.is(ore), () -> new ItemStack(out, count)));
    }

    private static void item(Item in, ItemLike out, int count) { RECIPES.add(new Recipe(s -> s.is(in), () -> new ItemStack(out, count))); }

    /** Empty = you can't crush this. */
    public static ItemStack result(ItemStack in) {
        if (in.isEmpty()) return ItemStack.EMPTY;
        for (Recipe recipe : RECIPES) if (recipe.in.test(in)) return recipe.out.get();
        return ItemStack.EMPTY;
    }
}
