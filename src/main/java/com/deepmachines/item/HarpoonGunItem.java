package com.deepmachines.item;

import com.deepmachines.entity.SeaShot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Shoots a harpoon on a rope and pulls enemies to you. If you sneak and hit a block, it pulls you there. */
public class HarpoonGunItem extends InfoItem {
    private static final int COOLDOWN = 25;

    public HarpoonGunItem(Item.Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            SeaShot.shoot(server, player, SeaShot.HARPOON, player.getEyePosition().add(player.getLookAngle().scale(0.4)).subtract(0.0, 0.2, 0.0), player.getLookAngle(), 1.5, 10.0);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 0.8F);
            stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
        }
        player.getCooldowns().addCooldown(stack, COOLDOWN);
        return InteractionResult.SUCCESS;
    }
}
