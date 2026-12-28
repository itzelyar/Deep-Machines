package com.deepmachines.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Carries everything that lies on it, and puts items into the chest or machine at its end. It also climbs up one block. */
public class ConveyorBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ConveyorBlock> CODEC = simpleCodec(ConveyorBlock::new);
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final double SPEED = 0.12;

    public ConveyorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    /** It carries things away from you. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection()); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    /** Not too many items on one conveyor, or the game gets slow. */
    public static boolean hasRoom(Level level, BlockPos pos) { return level.getEntitiesOfClass(ItemEntity.class, new AABB(pos)).size() < 6; }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier applier, boolean intersects) {
        if (entity.getY() > pos.getY() + 0.6 || !entity.blockPosition().equals(pos)) return;
        if (entity instanceof Player player && (player.isShiftKeyDown() || player.getAbilities().flying)) return;
        Direction way = state.getValue(FACING);
        double x = entity.getX() - pos.getX() - 0.5, z = entity.getZ() - pos.getZ() - 0.5;
        double along = x * way.getStepX() + z * way.getStepZ();
        BlockPos next = pos.relative(way);

        if (entity instanceof ItemEntity item) {
            if (along > 0.2 && !level.isClientSide()) {
                Container container = HopperBlockEntity.getContainerAt(level, next);
                if (container != null) {
                    ItemStack left = HopperBlockEntity.addItem(null, container, item.getItem().copy(), way.getOpposite());
                    if (left.isEmpty()) {
                        item.discard();
                        return;
                    }
                    if (left.getCount() != item.getItem().getCount()) item.setItem(left);
                }
            }
            if (along > 0.2 && !level.isClientSide() && level.getBlockState(next.above()).getBlock() instanceof ConveyorBlock && !(level.getBlockState(next).getBlock() instanceof ConveyorBlock)) {
                item.teleportTo(next.getX() + 0.5 - way.getStepX() * 0.3, next.getY() + 1.15, next.getZ() + 0.5 - way.getStepZ() * 0.3); // up to the next belt
                return;
            }
            if (!level.isClientSide() && level.getGameTime() % 40 == 0) item.setExtendedLifetime(); // things on a conveyor don't disappear
        }

        Vec3 now = entity.getDeltaMovement();
        boolean straight = way.getAxis() == Direction.Axis.X;
        // to the middle of the belt, but don't pull players
        double pull = entity instanceof Player ? 0.0 : 0.15;
        double vx = straight ? push(now.x, way.getStepX()) : now.x * 0.5 - x * pull;
        double vz = straight ? now.z * 0.5 - z * pull : push(now.z, way.getStepZ());
        entity.setDeltaMovement(vx, now.y, vz);
    }

    private static double push(double now, int way) { return way > 0 ? Math.max(now, SPEED) : Math.min(now, -SPEED); }
}
