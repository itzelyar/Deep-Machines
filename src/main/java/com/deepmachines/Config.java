package com.deepmachines;

import net.minecraftforge.common.ForgeConfigSpec;

/** config/deepmachines-common.toml */
public final class Config {
    private Config() {}

    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.IntValue GENERATOR_POWER = B
            .comment("Power that a generator makes every tick (20 ticks = 1 second)")
            .defineInRange("generatorPower", 20, 1, 1000);
    public static final ForgeConfigSpec.DoubleValue POWER_USE = B
            .comment("How much power everything needs. 1.0 = hard, 0.5 = half as much")
            .defineInRange("powerUse", 1.0, 0.0, 100.0);
    public static final ForgeConfigSpec.DoubleValue MACHINE_SPEED = B
            .comment("How fast drills and crushers work")
            .defineInRange("machineSpeed", 1.0, 0.1, 100.0);
    public static final ForgeConfigSpec.IntValue DRILL_RADIUS = B
            .comment("A drill digs a square hole. 2 = 5x5 blocks, 1 = 3x3 blocks")
            .defineInRange("drillRadius", 2, 0, 7);
    public static final ForgeConfigSpec.IntValue PUMP_RADIUS = B
            .comment("The radius of the dry place around a pump. Every speed upgrade in the pump makes it 1 block bigger")
            .defineInRange("pumpRadius", 5, 2, 10);
    public static final ForgeConfigSpec.DoubleValue DAMAGE = B
            .comment("Damage of harpoons and torpedoes")
            .defineInRange("weaponDamage", 1.0, 0.0, 100.0);

    public static final ForgeConfigSpec.BooleanValue SEA_MONSTERS = B
            .comment("true = sharks, angler fish and electric jellyfish live in the ocean")
            .define("seaMonsters", true);
    public static final ForgeConfigSpec.DoubleValue MONSTER_DAMAGE = B
            .comment("Damage of the sea monsters and the Kraken. 1.0 = hard, 0.5 = half as much")
            .defineInRange("monsterDamage", 1.0, 0.0, 100.0);
    public static final ForgeConfigSpec.DoubleValue KRAKEN_HEALTH = B
            .comment("Health of the Kraken and its arms. 1.0 = hard, 0.5 = half as much")
            .defineInRange("krakenHealth", 1.0, 0.05, 100.0);
    public static final ForgeConfigSpec.BooleanValue SITES = B
            .comment("true = there are sunken ships and old labs in new parts of the ocean")
            .define("shipsAndLabs", true);

    public static final ForgeConfigSpec SPEC = B.build();

    public static int use(int power) { return (int) Math.ceil(power * POWER_USE.get()); }
}
