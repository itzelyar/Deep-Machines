package com.deepmachines.item;

import com.deepmachines.DeepMachines;
import com.deepmachines.entity.FarmRobot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** Right-click a block next to your field: the robot works around that place. */
public class FarmRobotItem extends InfoItem {
    public FarmRobotItem(Item.Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = level.getBlockState(clicked).getCollisionShape(level, clicked).isEmpty() ? clicked : clicked.relative(context.getClickedFace());
        FarmRobot robot = new FarmRobot(DeepMachines.FARM_ROBOT.get(), level);
        Player player = context.getPlayer();
        robot.snapTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, player == null ? 0.0F : player.getYRot() + 180.0F, 0.0F);
        if (!level.noCollision(robot)) return InteractionResult.FAIL;
        robot.setHome(pos);
        level.addFreshEntity(robot);
        level.playSound(null, pos, SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, 1.0F, 1.4F);
        context.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
