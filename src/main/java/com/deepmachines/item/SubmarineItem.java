package com.deepmachines.item;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.Submarine;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/** Right-click on water (or the ground) to put the submarine there. */
public class SubmarineItem extends InfoItem {
    public SubmarineItem(Item.Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean diving = player.isUnderWater();
        HitResult hit = getPlayerPOVHitResult(level, player, diving ? ClipContext.Fluid.NONE : ClipContext.Fluid.ANY);
        if (hit.getType() == HitResult.Type.MISS && !diving) return InteractionResult.PASS;
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        Submarine sub = new Submarine(DeepMachines.SUBMARINE.get(), server);
        Vec3 at = diving ? player.getEyePosition().add(player.getLookAngle().scale(3.0)).subtract(0.0, 1.0, 0.0) : hit.getLocation();
        boolean water = !diving && server.getFluidState(net.minecraft.core.BlockPos.containing(at.x, at.y - 0.2, at.z)).isSource();
        sub.snapTo(at.x, at.y - (water ? 0.9 : 0.0), at.z, player.getYRot(), 0.0F);
        sub.yBodyRot = sub.yHeadRot = player.getYRot();
        if (!server.noCollision(sub, sub.getBoundingBox().deflate(0.05))) {
            player.sendOverlayMessage(Component.translatable("message.deepmachines.no_room"));
            return InteractionResult.FAIL;
        }
        sub.fromItem(stack);
        server.addFreshEntity(sub);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.8F, 0.7F);
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tooltip.accept(Component.translatable("tooltip.deepmachines.battery", tag.getIntOr("Energy", 0) * 100 / ((tag.getIntOr("Upgrades", 0) & Submarine.BATTERY) != 0 ? Submarine.BIG_ENERGY : Submarine.MAX_ENERGY)).withStyle(s -> s.withColor(0xFFD24A)));
        int upgrades = tag.getIntOr("Upgrades", 0);
        if ((upgrades & Submarine.DRILL_ARM) != 0) tooltip.accept(line("drill_arm"));
        if ((upgrades & Submarine.LAUNCHER) != 0) tooltip.accept(line("torpedo_launcher"));
        if ((upgrades & Submarine.PLATES) != 0) tooltip.accept(line("armor_plates"));
        if ((upgrades & Submarine.BATTERY) != 0) tooltip.accept(line("big_battery"));
        if ((upgrades & Submarine.CORE) != 0) tooltip.accept(line("kraken_core"));
    }

    private static Component line(String item) { return Component.literal("+ ").append(Component.translatable("item.deepmachines." + item)).withStyle(s -> s.withColor(0xAAAAAA)); }
}
