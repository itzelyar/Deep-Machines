package com.deepmachines.entity;

import com.deepmachines.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What all monsters of the deep can do: swim where they want, find players (also in submarines), and show a pose. */
public abstract class SeaMonster extends Monster {
    private static final EntityDataAccessor<Integer> DATA_POSE = SynchedEntityData.defineId(SeaMonster.class, EntityDataSerializers.INT);
    /** For the look: when the pose has changed. */
    private int poseSeen, poseStart;

    protected SeaMonster(EntityType<? extends SeaMonster> type, Level level) { super(type, level); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_POSE, 0);
    }

    public int getMobPose() { return this.entityData.get(DATA_POSE); }

    protected void setMobPose(int pose) { if (this.getMobPose() != pose) this.entityData.set(DATA_POSE, pose); }

    public float getPoseTime(float partialTick) { return this.tickCount - this.poseStart + partialTick; }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() && this.getMobPose() != this.poseSeen) {
            this.poseSeen = this.getMobPose();
            this.poseStart = this.tickCount;
        }
    }

    // ------------------------------------------------------------------ swimming

    @Override
    public void travel(Vec3 input) {
        if (this.isInWater() || this.noPhysics) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.94));
        } else {
            super.travel(input);
        }
    }

    protected boolean isWater(Vec3 at) { return this.level().getFluidState(BlockPos.containing(at)).is(FluidTags.WATER); }

    /** Swims this way, and turns slowly (turn: 0.05 = slow, 1 = at once). */
    protected void swim(Vec3 way, double speed, double turn) {
        if (way.lengthSqr() < 1.0E-4) return;
        Vec3 now = this.getDeltaMovement().lerp(way.normalize().scale(speed), turn);
        if (now.y > 0.0 && !this.isWater(this.position().add(0.0, this.getBbHeight() + 0.4, 0.0))) now = new Vec3(now.x, -0.03, now.z); // not out of the water
        if (this.horizontalCollision) now = now.add(0.0, 0.06, 0.0);
        this.setDeltaMovement(now);
        this.face(now, 14.0F);
    }

    protected void face(Vec3 way, float most) {
        if (way.horizontalDistanceSqr() > 1.0E-5) {
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(this.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - this.getYRot()), -most, most));
        }
        this.setXRot((float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
        this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    // ------------------------------------------------------------------ players

    public static boolean isFoe(LivingEntity e) { return e instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator(); }

    /** The player, or the submarine around him. */
    public static LivingEntity body(LivingEntity e) { return e.getVehicle() instanceof Submarine sub ? sub : e; }

    /** The nearest player in the water. */
    protected LivingEntity findFoe(ServerLevel level, double range) {
        ServerPlayer best = null;
        for (ServerPlayer p : level.players()) {
            if (!isFoe(p) || p.distanceTo(this) > range || !body(p).isInWater()) continue;
            if (best == null || p.distanceToSqr(this) < best.distanceToSqr(this)) best = p;
        }
        return best;
    }

    protected boolean hit(ServerLevel level, LivingEntity foe, double damage) {
        return body(foe).hurtServer(level, level.damageSources().mobAttack(this), (float) (damage * Config.MONSTER_DAMAGE.get()));
    }

    /** Pushes a player or his submarine. */
    public static void push(LivingEntity foe, Vec3 way) {
        LivingEntity body = body(foe);
        if (body instanceof Submarine sub) {
            sub.pull(way);
        } else {
            // the server only knows how a player moved in the last tick
            Vec3 now = body instanceof ServerPlayer player ? player.getKnownMovement().scale(0.8) : body.getDeltaMovement();
            body.setDeltaMovement(now.add(way));
            body.hurtMarked = true;
        }
    }

    protected void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, this.getX(), this.getY(), this.getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return net.minecraft.sounds.SoundEvents.GUARDIAN_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return net.minecraft.sounds.SoundEvents.GUARDIAN_DEATH; }
}
