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

    public static final ForgeConfigSpec SPEC = B.build();

    public static int use(int power) { return (int) Math.ceil(power * POWER_USE.get()); }
}
