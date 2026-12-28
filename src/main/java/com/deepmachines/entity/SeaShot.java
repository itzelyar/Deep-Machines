package com.deepmachines.entity;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A harpoon, a torpedo, or a rock from the Kraken. Water doesn't make them slower. */
public class SeaShot extends ThrowableProjectile {
    public static final int HARPOON = 0, TORPEDO = 1, ROCK = 2;
    private static final double BLAST = 4.5;
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SeaShot.class, EntityDataSerializers.INT);
    private double damage = 5.0;

    public SeaShot(EntityType<? extends SeaShot> type, Level level) {
        super(type, level);
    }

    public static void shoot(ServerLevel level, LivingEntity owner, int kind, Vec3 from, Vec3 way, double speed, double damage) {
        SeaShot shot = new SeaShot(DeepMachines.SEA_SHOT.get(), level);
        shot.setOwner(owner);
        shot.entityData.set(DATA_KIND, kind);
        shot.damage = kind == ROCK ? damage : damage * Config.DAMAGE.get();
        shot.setPos(from.x, from.y, from.z);
        shot.shoot(way.x, way.y, way.z, (float) speed, 0.0F);
        level.addFreshEntity(shot);
    }

    public int getKind() { return this.entityData.get(DATA_KIND); }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(DATA_KIND, HARPOON); }

    @Override
    protected double getDefaultGravity() { return 0.0; }

    @Override
    public void tick() {
        Vec3 way = this.getDeltaMovement();
        super.tick();
        if (this.isRemoved()) return;
        this.setDeltaMovement(way);
        if (this.getKind() != ROCK && this.level() instanceof ServerLevel level) {
            KrakenArm arm = Kraken.armHit(level, this.position(), this.position().add(way), this.getKind() == TORPEDO ? 1.1 : 0.9);
            if (arm != null) {
                if (this.getKind() == TORPEDO) {
                    this.explode(level);
                } else {
                    arm.hurtServer(level, level.damageSources().thrown(this, this.getOwner()), (float) this.damage);
                    level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 1.0F);
                    this.discard();
                }
                return;
            }
        }
        if (this.level().isClientSide()) {
            this.level().addParticle(this.isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.SMOKE, this.getX(), this.getY() + 0.15, this.getZ(), 0.0, 0.0, 0.0);
            return;
        }
        if (this.getKind() == TORPEDO && this.tickCount > 80 && this.level() instanceof ServerLevel level) this.explode(level);
        else if (this.getKind() == ROCK && this.tickCount > 60) this.discard();
        else if (this.getKind() == HARPOON && (this.tickCount > 22 || this.getOwner() == null)) this.discard();
    }

    private boolean isMine(Entity e) {
        Entity owner = this.getOwner();
        if (owner == null) return false;
        if (owner instanceof SeaMonster) return !(e instanceof Player || e instanceof Submarine);
        if (e == owner || e == owner.getVehicle() || e.getVehicle() != null && e.getVehicle() == owner.getVehicle()) return true;
        if (e instanceof TamableAnimal pet && pet.getOwner() == owner) return true;
        return owner instanceof Player player && e instanceof Player other && !player.canHarmPlayer(other);
    }

    @Override
    protected boolean canHitEntity(Entity e) { return super.canHitEntity(e) && !this.isMine(e); }

    @Override
    protected void onHit(HitResult result) {
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) return;
        if (this.getKind() == TORPEDO) {
            this.explode(level);
            return;
        }
        if (this.getKind() == ROCK) {
            if (result instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity e) {
                SeaMonster.body(e).hurtServer(level, level.damageSources().thrown(this, this.getOwner()), (float) this.damage);
                SeaMonster.push(e, this.getDeltaMovement().normalize().scale(0.6));
            }
            level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY(), this.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.5F, 0.6F);
            this.discard();
            return;
        }
        if (result instanceof EntityHitResult hit) this.pullIn(level, hit.getEntity());
        else if (result instanceof BlockHitResult hit) this.pullOwner(level, hit.getLocation());
        this.discard();
    }

    // ------------------------------------------------------------------ harpoon

    private void rope(ServerLevel level, Vec3 a, Vec3 b) {
        int steps = (int) (a.distanceTo(b) * 2.0);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) Math.max(1, steps));
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xC8B58A, 0.6F), p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** What you hit comes to you. */
    private void pullIn(ServerLevel level, Entity target) {
        Entity owner = this.getOwner();
        if (owner == null) return;
        target.hurtServer(level, level.damageSources().thrown(this, owner), (float) this.damage);
        Vec3 to = owner.position().subtract(target.position());
        this.rope(level, owner.getEyePosition().subtract(0.0, 0.4, 0.0), target.getBoundingBox().getCenter());
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (target instanceof Kraken || target instanceof KrakenArm) return;
        double heavy = target instanceof LivingEntity living && living.getMaxHealth() > 100.0F ? 0.25 : 1.0, distance = to.length();
        if (distance < 2.5) return;
        double strength = Math.min(2.4, (distance - 1.5) * (target.isInWater() ? 0.24 : 0.17)) * heavy;
        Vec3 way = to.normalize().scale(strength);
        target.setDeltaMovement(way.x, way.y + 0.25 * heavy, way.z);
        target.hurtMarked = true;
    }

    /** You hit a block while you sneak: you go there. */
    private void pullOwner(ServerLevel level, Vec3 at) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!(this.getOwner() instanceof Player player) || !player.isShiftKeyDown() || player.isPassenger()) return;
        Vec3 to = at.subtract(player.getEyePosition());
        this.rope(level, player.getEyePosition().subtract(0.0, 0.4, 0.0), at);
        Vec3 way = to.normalize().scale(Math.min(2.6, to.length() * (player.isInWater() ? 0.24 : 0.16)));
        player.setDeltaMovement(way.x, way.y + (player.isInWater() ? 0.05 : 0.35), way.z);
        player.hurtMarked = true;
        player.resetFallDistance();
    }

    // ------------------------------------------------------------------ torpedo

    private void explode(ServerLevel level) {
        Vec3 c = this.position();
        for (Entity e : level.getEntities(this, new AABB(c, c).inflate(BLAST), e -> e instanceof LivingEntity && !(e instanceof KrakenArm) && e.isAlive() && !this.isMine(e))) {
            double distance = e.getBoundingBox().getCenter().distanceTo(c) - e.getBbWidth() * 0.5;
            if (distance > BLAST) continue;
            e.hurtServer(level, level.damageSources().explosion(this, this.getOwner()), (float) (this.damage * (1.0 - 0.6 * Math.max(0.0, distance) / BLAST)));
        }
        // the nearest arm gets everything, the others only a little
        List<KrakenArm> arms = new ArrayList<>(level.getEntitiesOfClass(KrakenArm.class, new AABB(c, c).inflate(24.0), a -> a.isAlive() && a.distanceTo(c) < BLAST));
        arms.sort(Comparator.comparingDouble(a -> a.distanceTo(c)));
        for (int i = 0; i < arms.size(); i++) arms.get(i).hurtServer(level, level.damageSources().explosion(this, this.getOwner()), (float) (this.damage * (i == 0 ? 1.0 : 0.25)));
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 8, 1.2, 1.2, 1.2, 0.0);
        level.sendParticles(ParticleTypes.BUBBLE, c.x, c.y, c.z, 60, 1.5, 1.5, 1.5, 0.2);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0F, 0.9F);
        this.discard();
    }
}
