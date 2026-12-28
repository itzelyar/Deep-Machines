package com.deepmachines.item;

import com.deepmachines.DeepMachines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/** Helmet: you see in the dark water. Air tank: 10 minutes of air. Leggings: you dig faster under water. Flippers: you swim fast. */
public class DivingGear extends InfoItem {
    /** Seconds. */
    public static final int MAX_AIR = 600;
    private static final String AIR = "Air";
    private static final Identifier FAST_SWIM = DeepMachines.id("flippers"), FAST_DIG = DeepMachines.id("diving_leggings");

    private static final ArmorMaterial MATERIAL = new ArmorMaterial(20,
            new EnumMap<>(Map.of(ArmorType.HELMET, 2, ArmorType.CHESTPLATE, 6, ArmorType.LEGGINGS, 5, ArmorType.BOOTS, 2, ArmorType.BODY, 5)), 12, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F,
            TagKey.create(Registries.ITEM, DeepMachines.id("repairs_diving_gear")), ResourceKey.create(EquipmentAssets.ROOT_ID, DeepMachines.id("diving")));

    private final ArmorType type;

    public DivingGear(ArmorType type, Item.Properties properties) {
        super(properties.humanoidArmor(MATERIAL, type));
        this.type = type;
    }

    public static void registerEvents() {
        TickEvent.PlayerTickEvent.Post.BUS.addListener(DivingGear::onPlayerTick);
    }

    private static void onPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()) return;
        boolean diving = player.isUnderWater();
        if (diving && player.getItemBySlot(EquipmentSlot.HEAD).is(DeepMachines.DIVING_HELMET.get()) && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
        ItemStack tank = player.getItemBySlot(EquipmentSlot.CHEST);
        if (tank.is(DeepMachines.AIR_TANK.get())) breathe(player, tank, diving);
        modifier(player, ForgeMod.SWIM_SPEED.getHolder().get(), FAST_SWIM, 0.8, player.getItemBySlot(EquipmentSlot.FEET).is(DeepMachines.FLIPPERS.get()));
        modifier(player, Attributes.SUBMERGED_MINING_SPEED, FAST_DIG, 4.0, player.getItemBySlot(EquipmentSlot.LEGS).is(DeepMachines.DIVING_LEGGINGS.get()));
    }

    private static void modifier(ServerPlayer player, net.minecraft.core.Holder<Attribute> attribute, Identifier id, double amount, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null || instance.hasModifier(id) == on) return;
        if (on) instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        else instance.removeModifier(id);
    }

    // ------------------------------------------------------------------ the air tank

    public static int air(ItemStack stack) { return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(AIR, MAX_AIR); }

    private static void setAir(ItemStack stack, int air) { CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(AIR, air)); }

    private static void breathe(ServerPlayer player, ItemStack tank, boolean diving) {
        int air = air(tank);
        if (diving) {
            if (air <= 0 || player.isCreative()) return;
            player.setAirSupply(player.getMaxAirSupply());
            if (player.tickCount % 20 != 0) return;
            setAir(tank, air - 1);
            if (air - 1 == 60 || air - 1 == 20 || air == 1) player.sendOverlayMessage(Component.translatable("message.deepmachines.air", air - 1));
            ServerLevel level = player.level();
            if (player.tickCount % 60 == 0) level.sendParticles(ParticleTypes.BUBBLE, player.getX(), player.getEyeY(), player.getZ(), 6, 0.2, 0.1, 0.2, 0.1);
        } else if (air < MAX_AIR && player.tickCount % 10 == 0) {
            setAir(tank, Math.min(MAX_AIR, air + 15)); // full again after 20 seconds
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) { return slotChanged; }

    @Override
    public boolean isBarVisible(ItemStack stack) { return this.type == ArmorType.CHESTPLATE ? air(stack) < MAX_AIR : super.isBarVisible(stack); }

    @Override
    public int getBarWidth(ItemStack stack) { return this.type == ArmorType.CHESTPLATE ? Math.round(13.0F * air(stack) / MAX_AIR) : super.getBarWidth(stack); }

    @Override
    public int getBarColor(ItemStack stack) { return this.type == ArmorType.CHESTPLATE ? 0x4AC8FF : super.getBarColor(stack); }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        if (this.type == ArmorType.CHESTPLATE) {
            int air = air(stack);
            tooltip.accept(Component.translatable("tooltip.deepmachines.air", air / 60, String.format("%02d", air % 60)).withStyle(s -> s.withColor(0xFFFFFF)));
        }
    }
}
