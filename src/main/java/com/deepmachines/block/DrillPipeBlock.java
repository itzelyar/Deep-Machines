package com.deepmachines.block;

import com.deepmachines.machine.MachineKind;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The pipe of a drill. The lowest one has the drill head. */
public class DrillPipeBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<DrillPipeBlock> CODEC = simpleCodec(DrillPipeBlock::new);
    public static final BooleanProperty HEAD = BooleanProperty.create("head");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape PIPE = Block.box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);

    public DrillPipeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HEAD, true).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(HEAD, WATERLOGGED); }

    /** No drill, no pipe. */
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos next, BlockState nextState, RandomSource random) {
        boolean water = state.getValue(WATERLOGGED);
        if (water) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        if (side != Direction.UP || nextState.getBlock() instanceof DrillPipeBlock || nextState.getBlock() instanceof MachineBlock machine && machine.kind == MachineKind.DRILL) return state;
        return (water ? Blocks.WATER : Blocks.AIR).defaultBlockState();
    }

    @Override
    protected FluidState getFluidState(BlockState state) { return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state); }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return PIPE; }
}
