package com.deepmachines.block;

import com.deepmachines.DeepMachines;
import com.deepmachines.machine.MachineEntity;
import com.deepmachines.machine.MachineKind;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The block of every machine. LIT = it is working. */
public class MachineBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public final MachineKind kind;
    private final MapCodec<MachineBlock> codec;

    public MachineBlock(MachineKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        this.codec = simpleCodec(p -> new MachineBlock(kind, p));
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() { return this.codec; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, LIT); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) { return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return this.kind.maker.make(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, DeepMachines.MACHINE_ENTITIES.get(this.kind).get(), MachineEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MachineEntity machine) player.openMenu(machine);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Direction front = state.getValue(FACING);
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        switch (this.kind) {
            case GENERATOR -> {
                double side = random.nextDouble() * 0.5 - 0.25;
                level.addParticle(ParticleTypes.SMALL_FLAME, x + front.getStepX() * 0.54 + front.getStepZ() * side, y + 0.25 + random.nextDouble() * 0.2, z + front.getStepZ() * 0.54 + front.getStepX() * side, 0.0, 0.0, 0.0);
                level.addParticle(ParticleTypes.SMOKE, x, y + 1.05, z, 0.0, 0.05, 0.0);
            }
            case DRILL -> level.addParticle(ParticleTypes.SMOKE, x + random.nextDouble() - 0.5, y + 0.05, z + random.nextDouble() - 0.5, 0.0, 0.02, 0.0);
            case CRUSHER -> level.addParticle(ParticleTypes.WHITE_ASH, x + random.nextDouble() * 0.6 - 0.3, y + 1.05, z + random.nextDouble() * 0.6 - 0.3, 0.0, 0.05, 0.0);
            default -> {
                if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + random.nextDouble() * 0.6 - 0.3, y + 1.05, z + random.nextDouble() * 0.6 - 0.3, 0.0, 0.05, 0.0);
            }
        }
    }
}
