package com.deepmachines.item;

import com.deepmachines.entity.SeaMonster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.function.Consumer;

/** 9 damage, but 16 when you are in the water. */
public class SharkSword extends InfoItem {
    private static final float IN_WATER = 1.75F;

    public SharkSword(Item.Properties properties) { super(properties.sword(ToolMaterial.DIAMOND, 5.0F, -2.3F)); }

    public static void registerEvents() { LivingHurtEvent.BUS.addListener((Consumer<LivingHurtEvent>) SharkSword::onHurt); }

    private static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player player) || event.getSource().getDirectEntity() != player) return;
        if (player.getMainHandItem().getItem() instanceof SharkSword && (player.isInWater() || event.getEntity() instanceof SeaMonster)) event.setAmount(event.getAmount() * IN_WATER);
    }
}
