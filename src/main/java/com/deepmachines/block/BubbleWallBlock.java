package com.deepmachines.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** You can go through it and you can't touch it, but water stays outside. */
public class BubbleWallBlock extends HalfTransparentBlock {
    public static final MapCodec<BubbleWallBlock> CODEC = simpleCodec(BubbleWallBlock::new);

    public BubbleWallBlock(Properties properties) { super(properties); }

    @Override
    protected MapCodec<? extends HalfTransparentBlock> codec() { return CODEC; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1.0F; }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) { return true; }
}
