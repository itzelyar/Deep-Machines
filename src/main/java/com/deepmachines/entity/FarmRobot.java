package com.deepmachines.entity;

import com.deepmachines.DeepMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Looks after the field around its home: takes ripe crops, plants them again and brings everything into the nearest chest. */
public class FarmRobot extends PathfinderMob {
    public static final int RADIUS = 9;
    private final SimpleContainer bag = new SimpleContainer(9);
    private BlockPos home, target;
    /** Bringing things to the chest. */
    private boolean bringing;
    private int busy, stuck;

    public FarmRobot(EntityType<? extends FarmRobot> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.ARMOR, 8.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.STEP_HEIGHT, 1.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public void setHome(BlockPos home) { this.home = home; }

    // ------------------------------------------------------------------ work

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.home == null) this.home = this.blockPosition();
        if (this.busy > 0) {
            this.busy--;
            return;
        }
        if (this.target == null) {
            if (this.tickCount % 10 != 0) return;
            this.stuck = 0;
            if (!this.isFull()) this.target = this.findCrop(level);
            this.bringing = false;
            if (this.target == null && !this.bag.isEmpty()) {
                this.target = this.findChest(level);
                this.bringing = this.target != null;
            }
            if (this.target == null) { // nothing to do: go home
                if (this.distanceToSqr(Vec3.atBottomCenterOf(this.home)) > 4.0) this.getNavigation().moveTo(this.home.getX() + 0.5, this.home.getY(), this.home.getZ() + 0.5, 0.8);
                this.busy = 20;
                return;
            }
        }
        Vec3 at = Vec3.atCenterOf(this.target);
        this.getLookControl().setLookAt(at.x, at.y, at.z);
        double dx = at.x - this.getX(), dy = at.y - this.getY() - 0.5, dz = at.z - this.getZ();
        if (dx * dx + dz * dz < 1.7 * 1.7 && Math.abs(dy) < 2.2) {
            this.getNavigation().stop();
            if (this.bringing) this.unload(level, this.target);
            else this.harvest(level, this.target);
            this.target = null;
            this.busy = 8;
        } else {
            if (this.tickCount % 10 == 0) this.getNavigation().moveTo(at.x, at.y, at.z, 1.1);
            if (++this.stuck > 200) { // it can't get there
                this.target = null;
                this.busy = 60;
            }
        }
    }

    private static boolean isRipe(ServerLevel level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) return crop.isMaxAge(state);
        if (block instanceof NetherWartBlock) return state.getValue(NetherWartBlock.AGE) >= 3;
        if (block == Blocks.SUGAR_CANE) return level.getBlockState(pos.below()).is(Blocks.SUGAR_CANE);
        return block == Blocks.MELON || block == Blocks.PUMPKIN;
    }

    private BlockPos findCrop(ServerLevel level) {
        BlockPos best = null;
        double near = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(this.home.offset(-RADIUS, -3, -RADIUS), this.home.offset(RADIUS, 3, RADIUS))) {
            if (!level.isLoaded(pos) || !isRipe(level, pos, level.getBlockState(pos))) continue;
            double distance = pos.distToCenterSqr(this.position());
            if (distance < near) {
                near = distance;
                best = pos.immutable();
            }
        }
        return best;
    }

    private BlockPos findChest(ServerLevel level) {
        BlockPos best = null;
        double near = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(this.home.offset(-RADIUS - 2, -3, -RADIUS - 2), this.home.offset(RADIUS + 2, 3, RADIUS + 2))) {
            if (!level.isLoaded(pos) || !level.getBlockState(pos).hasBlockEntity()) continue;
            Container chest = HopperBlockEntity.getContainerAt(level, pos);
            if (chest == null || chest.getContainerSize() < 27) continue;
            double distance = pos.distToCenterSqr(this.position());
            if (distance < near) {
                near = distance;
                best = pos.immutable();
            }
        }
        return best;
    }

    private void harvest(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isRipe(level, pos, state)) return;
        BlockState young = state.getBlock() instanceof CropBlock crop ? crop.getStateForAge(0) : state.getBlock() instanceof NetherWartBlock ? state.setValue(NetherWartBlock.AGE, 0) : null;
        ItemStack seed = young == null ? ItemStack.EMPTY : state.getBlock().asItem().getDefaultInstance();
        boolean planted = seed.isEmpty();
        for (ItemStack drop : Block.getDrops(state, level, pos, null)) {
            if (!planted && drop.is(seed.getItem())) { // one of the seeds goes back into the ground
                drop.shrink(1);
                planted = true;
            }
            this.keep(level, drop);
        }
        level.levelEvent(2001, pos, Block.getId(state));
        level.setBlock(pos, young != null ? young : Blocks.AIR.defaultBlockState(), 3);
        this.swing(InteractionHand.MAIN_HAND);
    }

    private void keep(ServerLevel level, ItemStack stack) {
        ItemStack left = this.bag.addItem(stack);
        if (!left.isEmpty()) Containers.dropItemStack(level, this.getX(), this.getY() + 0.5, this.getZ(), left);
    }

    private boolean isFull() {
        for (int i = 0; i < this.bag.getContainerSize(); i++) if (this.bag.getItem(i).isEmpty()) return false;
        return true;
    }

    private void unload(ServerLevel level, BlockPos pos) {
        Container chest = HopperBlockEntity.getContainerAt(level, pos);
        if (chest == null) return;
        boolean moved = false;
        for (int i = 0; i < this.bag.getContainerSize(); i++) {
            ItemStack stack = this.bag.getItem(i);
            if (stack.isEmpty()) continue;
            ItemStack left = HopperBlockEntity.addItem(null, chest, stack.copy(), Direction.UP);
            moved |= left.getCount() != stack.getCount();
            this.bag.setItem(i, left);
        }
        if (moved) level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.NEUTRAL, 0.4F, 1.2F);
        else this.busy = 100; // the chest is full
    }

    // ------------------------------------------------------------------ players

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.IRON_INGOT) && this.getHealth() < this.getMaxHealth()) {
            if (!this.level().isClientSide()) {
                this.heal(15.0F);
                stack.consume(1, player);
                this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 0.8F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty()) return InteractionResult.PASS;
        if (!(this.level() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (player.isSecondaryUseActive()) {
            Containers.dropContents(level, this, this.bag);
            player.getInventory().placeItemBackInInventory(new ItemStack(DeepMachines.FARM_ROBOT_ITEM.get()));
            this.playSound(SoundEvents.ITEM_PICKUP, 0.6F, 1.0F);
            this.discard();
        } else {
            this.setHome(this.blockPosition());
            this.target = null;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.0, this.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
            ((net.minecraft.server.level.ServerPlayer) player).sendOverlayMessage(Component.translatable("message.deepmachines.robot_home"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            Containers.dropContents(level, this, this.bag);
            Containers.dropItemStack(level, this.getX(), this.getY() + 0.3, this.getZ(), new ItemStack(DeepMachines.MACHINE_FRAME.get()));
        }
        super.die(source);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        if (this.home != null) out.store("Home", BlockPos.CODEC, this.home);
        for (int i = 0; i < this.bag.getContainerSize(); i++) if (!this.bag.getItem(i).isEmpty()) out.store("Slot" + i, ItemStack.CODEC, this.bag.getItem(i));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        this.home = in.read("Home", BlockPos.CODEC).orElse(null);
        for (int i = 0; i < this.bag.getContainerSize(); i++) this.bag.setItem(i, in.read("Slot" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY));
    }
}
