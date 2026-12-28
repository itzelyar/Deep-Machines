package com.deepmachines.item;

import com.deepmachines.DeepMachines;
import com.deepmachines.world.SeaSites;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Says where the nearest sunken ship and the nearest old lab are. */
public class SonarItem extends InfoItem {
    public SonarItem(Item.Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer p) {
            for (SeaSites.Kind kind : SeaSites.Kind.values()) {
                SeaSites.Site site = server.dimension() == Level.OVERWORLD ? SeaSites.nearest(server, player.getBlockX(), player.getBlockZ(), kind) : null;
                Component name = Component.translatable("site.deepmachines." + kind.id).withStyle(s -> s.withColor(kind == SeaSites.Kind.LAB ? 0x7FE0FF : 0xE0B070));
                if (site == null) p.sendSystemMessage(Component.translatable("message.deepmachines.sonar_nothing", name));
                else p.sendSystemMessage(Component.translatable("message.deepmachines.sonar", name, site.x(), site.z(), (int) Math.hypot(site.x() - player.getX(), site.z() - player.getZ())));
            }
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 0.5F);
        }
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 60);
        return InteractionResult.SUCCESS;
    }
}
