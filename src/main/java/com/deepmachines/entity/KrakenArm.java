package com.deepmachines.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * One arm of the Kraken. This entity is only the tip; the arm is a curve from the Kraken to the tip, and the
 * same curve is used to draw it and to find out if a harpoon or a torpedo hits it. The Kraken says where the tip goes.
 */
public class KrakenArm extends Monster {
    private static final EntityDataAccessor<Integer> DATA_KRAKEN = SynchedEntityData.defineId(KrakenArm.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_ANGLE = SynchedEntityData.defineId(KrakenArm.class, EntityDataSerializers.FLOAT);

    /** Where the tip wants to be, and how fast it goes there. */
    Vec3 goal;
    double speed = 0.4;
    /** Damage since it holds somebody. */
    float hurtSince;
    /** The Kraken needs this arm for an attack. */
    boolean busy;

    public KrakenArm(EntityType<? extends KrakenArm> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KRAKEN, -1);
        builder.define(DATA_ANGLE, 0.0F);
    }

    void belongTo(Kraken kraken, float angle) {
        this.entityData.set(DATA_KRAKEN, kraken.getId());
        this.entityData.set(DATA_ANGLE, angle);
    }

    public Kraken getKraken() { return this.level().getEntity(this.entityData.get(DATA_KRAKEN)) instanceof Kraken kraken ? kraken : null; }

    float angle() { return this.entityData.get(DATA_ANGLE); }

    // ------------------------------------------------------------------ the curve

    /** Points from the Kraken (first) to the tip (last). */
    public Vec3[] curve(int points, float partialTick) {
        Kraken kraken = this.getKraken();
        Vec3 tip = this.getPosition(partialTick).add(0.0, this.getBbHeight() * 0.5, 0.0);
        if (kraken == null) return new Vec3[] {tip, tip};
        double angle = this.angle() + kraken.getSpin(partialTick), time = this.tickCount + partialTick;
        Vec3 out = new Vec3(Math.cos(angle), 0.0, Math.sin(angle)), body = kraken.getPosition(partialTick);
        Vec3 a = body.add(out.scale(1.7)).add(0.0, 0.7, 0.0);
        double reach = a.distanceTo(tip);
        Vec3 b = a.add(out.scale(Math.min(6.0, 2.0 + reach * 0.4))).add(0.0, -2.0 + Math.sin(time * 0.07 + angle * 3.0) * 1.2, 0.0);
        Vec3 c = tip.lerp(a, 0.35).add(Math.cos(time * 0.06 + angle) * 1.2, 1.4 + Math.sin(time * 0.05 + angle * 2.0) * 1.2, Math.sin(time * 0.06 + angle) * 1.2);
        Vec3[] line = new Vec3[points];
        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1), u = 1.0 - t;
            line[i] = a.scale(u * u * u).add(b.scale(3.0 * u * u * t)).add(c.scale(3.0 * u * t * t)).add(tip.scale(t * t * t));
        }
        return line;
    }

    /** How far this place is from the arm. */
    public double distanceTo(Vec3 place) {
        double best = Double.MAX_VALUE;
        for (Vec3 p : this.curve(16, 1.0F)) best = Math.min(best, p.distanceToSqr(place));
        return Math.sqrt(best);
    }

    // ------------------------------------------------------------------ every tick

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel)) return;
        Kraken kraken = this.getKraken();
        if (kraken == null || !kraken.isAlive()) {
            this.discard();
            return;
        }
        if (this.goal == null) return;
        Vec3 way = this.goal.subtract(this.position());
        double length = way.length();
        if (length > 0.01) way = way.scale(Math.min(this.speed, length * 0.5) / length);
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(this.position().add(way));
    }

    @Override
    public void travel(Vec3 input) {}

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof net.minecraft.world.entity.player.Player) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        this.invulnerableTime = 0;
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) this.hurtSince += amount;
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            for (Vec3 p : this.curve(10, 1.0F)) level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 6, 0.3, 0.3, 0.3, 0.05);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ELDER_GUARDIAN_HURT, this.getSoundSource(), 3.0F, 0.6F);
            Kraken kraken = this.getKraken();
            if (kraken != null) kraken.armLost(this);
            this.discard();
        }
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean shouldBeSaved() { return false; } // the Kraken makes new ones

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }
}
