package com.deepmachines;

import com.deepmachines.block.BubbleWallBlock;
import com.deepmachines.block.CableBlock;
import com.deepmachines.block.ConveyorBlock;
import com.deepmachines.block.DrillPipeBlock;
import com.deepmachines.block.KrakenCallerBlock;
import com.deepmachines.block.MachineBlock;
import com.deepmachines.entity.AnglerFish;
import com.deepmachines.entity.ElectricJellyfish;
import com.deepmachines.entity.FarmRobot;
import com.deepmachines.entity.Kraken;
import com.deepmachines.entity.KrakenArm;
import com.deepmachines.entity.SeaShot;
import com.deepmachines.entity.Shark;
import com.deepmachines.entity.Submarine;
import com.deepmachines.item.DivingGear;
import com.deepmachines.item.FarmRobotItem;
import com.deepmachines.item.HarpoonGunItem;
import com.deepmachines.item.InfoItem;
import com.deepmachines.item.SharkSword;
import com.deepmachines.item.SonarItem;
import com.deepmachines.item.SubmarineItem;
import com.deepmachines.machine.MachineEntity;
import com.deepmachines.machine.MachineKind;
import com.deepmachines.menu.MachineMenu;
import com.deepmachines.network.Network;
import com.deepmachines.world.SeaSiteFeature;
import com.deepmachines.world.SeaSpawns;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Machines that work with power, and a submarine and diving gear for the deep ocean. */
@Mod(DeepMachines.MODID)
public final class DeepMachines {
    public static final String MODID = "deepmachines";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MODID);

    // ---- the machines: each kind has a block, an item, a block entity and a menu
    public static final Map<MachineKind, RegistryObject<Block>> MACHINES = new EnumMap<>(MachineKind.class);
    public static final Map<MachineKind, RegistryObject<BlockEntityType<MachineEntity>>> MACHINE_ENTITIES = new EnumMap<>(MachineKind.class);
    public static final Map<MachineKind, RegistryObject<MenuType<MachineMenu>>> MACHINE_MENUS = new EnumMap<>(MachineKind.class);

    static {
        for (MachineKind kind : MachineKind.values()) {
            RegistryObject<Block> block = block(kind.id, p -> new MachineBlock(kind, p), BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F)
                    .sound(SoundType.METAL).lightLevel(s -> s.getValue(MachineBlock.LIT) ? kind.light : 0));
            MACHINES.put(kind, block);
            MACHINE_ENTITIES.put(kind, BLOCK_ENTITIES.register(kind.id, () -> new BlockEntityType<>(kind.maker::make, Set.of(block.get()))));
            MACHINE_MENUS.put(kind, MENUS.register(kind.id, () -> new MenuType<>((id, inventory) -> new MachineMenu(kind, id, inventory), FeatureFlags.VANILLA_SET)));
        }
    }

    // ---- other blocks
    public static final RegistryObject<Block> CABLE = block("cable", CableBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.8F).sound(SoundType.COPPER).noOcclusion());
    public static final RegistryObject<Block> CONVEYOR = block("conveyor", ConveyorBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.0F).sound(SoundType.METAL).noOcclusion());
    public static final RegistryObject<Block> TITANIUM_ORE = block("titanium_ore", p -> new DropExperienceBlock(ConstantInt.of(0), p), BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.0F, 4.0F).requiresCorrectToolForDrops());
    public static final RegistryObject<Block> DEEPSLATE_TITANIUM_ORE = block("deepslate_titanium_ore", p -> new DropExperienceBlock(ConstantInt.of(0), p), BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(5.5F, 4.0F).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops());
    public static final RegistryObject<Block> DEEP_LAMP = block("deep_lamp", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.6F).sound(SoundType.GLASS).lightLevel(s -> 15));
    /** In the middle of the old lab. */
    public static final RegistryObject<Block> KRAKEN_CALLER = BLOCKS.register("kraken_caller", () -> new KrakenCallerBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("kraken_caller"))
            .mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).sound(SoundType.METAL).lightLevel(s -> 10).noLootTable()));
    /** What a drill puts into its hole. You can't get it. */
    public static final RegistryObject<Block> DRILL_PIPE = BLOCKS.register("drill_pipe", () -> new DrillPipeBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("drill_pipe"))
            .mapColor(MapColor.METAL).strength(1.5F, 6.0F).sound(SoundType.METAL).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK)));
    /** The skin of the dry place around a pump: you can walk through, water can't. */
    public static final RegistryObject<Block> BUBBLE_WALL = BLOCKS.register("bubble_wall", () -> new BubbleWallBlock(BlockBehaviour.Properties.of().setId(BLOCKS.key("bubble_wall"))
            .mapColor(MapColor.WATER).strength(-1.0F, 3600000.0F).noCollision().noOcclusion().forceSolidOn().replaceable().noLootTable().noTerrainParticles()
            .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false).pushReaction(PushReaction.DESTROY)));

    // ---- items
    public static final RegistryObject<Item> MACHINE_FRAME = item("machine_frame", Item::new);
    public static final RegistryObject<Item> RAW_TITANIUM = item("raw_titanium", Item::new);
    public static final RegistryObject<Item> TITANIUM_INGOT = item("titanium_ingot", Item::new);
    public static final RegistryObject<Item> IRON_DUST = item("iron_dust", Item::new);
    public static final RegistryObject<Item> GOLD_DUST = item("gold_dust", Item::new);
    public static final RegistryObject<Item> COPPER_DUST = item("copper_dust", Item::new);
    public static final RegistryObject<Item> TITANIUM_DUST = item("titanium_dust", Item::new);
    public static final RegistryObject<Item> SPEED_UPGRADE = item("speed_upgrade", p -> new InfoItem(p.stacksTo(4).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> FARM_ROBOT_ITEM = item("farm_robot", p -> new FarmRobotItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SUBMARINE_ITEM = item("submarine", p -> new SubmarineItem(p.stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> DRILL_ARM = item("drill_arm", p -> new InfoItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TORPEDO_LAUNCHER = item("torpedo_launcher", p -> new InfoItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> ARMOR_PLATES = item("armor_plates", p -> new InfoItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TORPEDO = item("torpedo", p -> new InfoItem(p.stacksTo(16)));
    public static final RegistryObject<Item> DIVING_HELMET = item("diving_helmet", p -> new DivingGear(ArmorType.HELMET, p));
    public static final RegistryObject<Item> AIR_TANK = item("air_tank", p -> new DivingGear(ArmorType.CHESTPLATE, p));
    public static final RegistryObject<Item> DIVING_LEGGINGS = item("diving_leggings", p -> new DivingGear(ArmorType.LEGGINGS, p));
    public static final RegistryObject<Item> FLIPPERS = item("flippers", p -> new DivingGear(ArmorType.BOOTS, p));
    public static final RegistryObject<Item> HARPOON_GUN = item("harpoon_gun", p -> new HarpoonGunItem(p.durability(500).enchantable(10).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> SHARK_TOOTH = item("shark_tooth", Item::new);
    public static final RegistryObject<Item> ANGLER_LIGHT = item("angler_light", Item::new);
    public static final RegistryObject<Item> BATTERY_PART = item("battery_part", Item::new);
    public static final RegistryObject<Item> SONAR = item("sonar", p -> new SonarItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BIG_BATTERY = item("big_battery", p -> new InfoItem(p.stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SHARK_SWORD = item("shark_sword", p -> new SharkSword(p.rarity(Rarity.RARE)));
    public static final RegistryObject<Item> KRAKEN_CORE = item("kraken_core", p -> new InfoItem(p.stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    // ---- entities
    public static final RegistryObject<EntityType<Shark>> SHARK = ENTITIES.register("shark", () -> EntityType.Builder.of(Shark::new, MobCategory.MONSTER)
            .sized(1.4F, 0.9F).eyeHeight(0.5F).clientTrackingRange(8).build(ENTITIES.key("shark")));
    public static final RegistryObject<EntityType<AnglerFish>> ANGLER_FISH = ENTITIES.register("angler_fish", () -> EntityType.Builder.of(AnglerFish::new, MobCategory.MONSTER)
            .sized(1.2F, 1.1F).eyeHeight(0.6F).clientTrackingRange(8).build(ENTITIES.key("angler_fish")));
    public static final RegistryObject<EntityType<ElectricJellyfish>> JELLYFISH = ENTITIES.register("electric_jellyfish", () -> EntityType.Builder.of(ElectricJellyfish::new, MobCategory.MONSTER)
            .sized(0.9F, 1.5F).eyeHeight(1.1F).clientTrackingRange(8).build(ENTITIES.key("electric_jellyfish")));
    public static final RegistryObject<EntityType<Kraken>> KRAKEN = ENTITIES.register("kraken", () -> EntityType.Builder.of(Kraken::new, MobCategory.MONSTER)
            .sized(3.8F, 5.0F).eyeHeight(2.0F).fireImmune().clientTrackingRange(10).updateInterval(1).build(ENTITIES.key("kraken")));
    public static final RegistryObject<EntityType<KrakenArm>> KRAKEN_ARM = ENTITIES.register("kraken_arm", () -> EntityType.Builder.of(KrakenArm::new, MobCategory.MONSTER)
            .sized(1.4F, 1.4F).fireImmune().noSave().clientTrackingRange(10).updateInterval(1).build(ENTITIES.key("kraken_arm")));
    public static final RegistryObject<EntityType<Submarine>> SUBMARINE = ENTITIES.register("submarine", () -> EntityType.Builder.of(Submarine::new, MobCategory.MISC)
            .sized(2.2F, 2.0F).passengerAttachments(new net.minecraft.world.phys.Vec3(0.0, 0.55, 0.45), new net.minecraft.world.phys.Vec3(0.0, 0.55, -0.55)).clientTrackingRange(10).updateInterval(2).build(ENTITIES.key("submarine")));
    public static final RegistryObject<EntityType<FarmRobot>> FARM_ROBOT = ENTITIES.register("farm_robot", () -> EntityType.Builder.of(FarmRobot::new, MobCategory.MISC)
            .sized(0.6F, 0.95F).clientTrackingRange(8).build(ENTITIES.key("farm_robot")));
    /** Torpedoes and harpoons. */
    public static final RegistryObject<EntityType<SeaShot>> SEA_SHOT = ENTITIES.register("sea_shot", () -> EntityType.Builder.<SeaShot>of(SeaShot::new, MobCategory.MISC)
            .sized(0.35F, 0.35F).noSave().clientTrackingRange(8).updateInterval(1).build(ENTITIES.key("sea_shot")));

    static {
        egg("shark", SHARK);
        egg("angler_fish", ANGLER_FISH);
        egg("electric_jellyfish", JELLYFISH);
        egg("kraken", KRAKEN);
    }

    /** Builds the sunken ships and the old labs while the world is made. */
    public static final RegistryObject<Feature<?>> SEA_SITE = FEATURES.register("sea_site", SeaSiteFeature::new);

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("deep_machines", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.deepmachines"))
            .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
            .icon(() -> new ItemStack(SUBMARINE_ITEM.get()))
            .displayItems((params, out) -> {
                for (RegistryObject<Item> item : ITEMS.getEntries()) out.accept(item.get());
            })
            .build());

    private static void egg(String name, RegistryObject<? extends EntityType<? extends net.minecraft.world.entity.Mob>> type) {
        ITEMS.register(name + "_spawn_egg", () -> new SpawnEggItem(new Item.Properties().setId(ITEMS.key(name + "_spawn_egg")).spawnEgg(type.get())));
    }

    /** Gives an advancement that only the code can give. */
    public static void award(net.minecraft.server.level.ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(id(name));
        if (advancement != null) player.getAdvancements().award(advancement, "done");
    }

    private static RegistryObject<Item> item(String name, Function<Item.Properties, Item> maker) {
        return ITEMS.register(name, () -> maker.apply(new Item.Properties().setId(ITEMS.key(name))));
    }

    /** A block with an item. */
    private static RegistryObject<Block> block(String name, Function<BlockBehaviour.Properties, Block> maker, BlockBehaviour.Properties properties) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> maker.apply(properties.setId(BLOCKS.key(name))));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().setId(ITEMS.key(name)).useBlockDescriptionPrefix()));
        return block;
    }

    public DeepMachines(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        BLOCKS.register(modBusGroup);
        ITEMS.register(modBusGroup);
        ENTITIES.register(modBusGroup);
        BLOCK_ENTITIES.register(modBusGroup);
        MENUS.register(modBusGroup);
        TABS.register(modBusGroup);
        FEATURES.register(modBusGroup);
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        FMLCommonSetupEvent.getBus(modBusGroup).addListener(event -> Network.init());
        EntityAttributeCreationEvent.BUS.addListener(event -> {
            event.put(SUBMARINE.get(), Submarine.createAttributes().build());
            event.put(SHARK.get(), Shark.createAttributes().build());
            event.put(ANGLER_FISH.get(), AnglerFish.createAttributes().build());
            event.put(JELLYFISH.get(), ElectricJellyfish.createAttributes().build());
            event.put(KRAKEN.get(), Kraken.createAttributes().build());
            event.put(KRAKEN_ARM.get(), KrakenArm.createAttributes().build());
            event.put(FARM_ROBOT.get(), FarmRobot.createAttributes().build());
        });
        DivingGear.registerEvents();
        Submarine.registerEvents();
        SharkSword.registerEvents();
        SeaSpawns.registerEvents();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
