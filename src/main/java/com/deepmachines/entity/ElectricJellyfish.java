package com.deepmachines.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** It glows brighter and brighter, and then everything around it gets a shock. Submarines lose power too. */
public class ElectricJellyfish extends SeaMonster {
    public static final int FLOAT = 0, CHARGE = 1, SHOCK = 2;
    public static final double RANGE = 5.0;
    private int time, rest = 40;
    private Vec3 way = Vec3.ZERO;

    public ElectricJellyfish(EntityType<? extends ElectricJellyfish> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22.0).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!this.isInWater()) return;
        if (this.tickCount % 10 == 0) this.setTarget(this.findFoe(level, 18.0));
        LivingEntity foe = this.getTarget();
        this.time++;
        if (this.rest > 0) this.rest--;
        Vec3 c = this.getBoundingBox().getCenter();
        if (this.getMobPose() == CHARGE) {
            if (this.time % 3 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 3 + this.time / 4, RANGE * 0.4, RANGE * 0.4, RANGE * 0.4, 0.05);
            if (this.time % 10 == 0) this.sound(level, SoundEvents.CONDUIT_AMBIENT_SHORT, 1.5F, 1.0F + this.time * 0.03F);
            if (this.time < 32) return;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(RANGE), e -> isFoe(e) && body(e).isInWater() && body(e).distanceTo(this) < RANGE + 0.8)) {
                this.hit(level, e, 9.0);
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
                if (body(e) instanceof Submarine sub) sub.drain(1500);
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 120, RANGE * 0.45, RANGE * 0.45, RANGE * 0.45, 0.3);
            this.sound(level, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.6F);
            this.setMobPose(SHOCK);
            this.time = 0;
            this.rest = 70;
            return;
        }
        if (this.getMobPose() == SHOCK && this.time > 10) this.setMobPose(FLOAT);
        boolean pulse = this.tickCount % 24 < 8; // it swims in little pushes
        if (foe != null && isFoe(foe)) {
            Vec3 to = body(foe).getBoundingBox().getCenter().subtract(c);
            if (pulse) this.push(to.normalize().scale(0.022));
            if (this.rest == 0 && to.length() < 4.5) {
                this.setMobPose(CHARGE);
                this.time = 0;
            }
        } else {
            if (this.time % 70 == 1) this.way = new Vec3(this.random.nextGaussian() * 0.5, this.random.nextGaussian(), this.random.nextGaussian() * 0.5).normalize();
            if (pulse) this.push(this.way.scale(0.012));
        }
        if (!this.isWater(this.position().add(0.0, 1.8, 0.0))) this.push(new Vec3(0.0, -0.03, 0.0));
    }
}
