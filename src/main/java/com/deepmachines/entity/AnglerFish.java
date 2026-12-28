package com.deepmachines.entity;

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

/** Far away you only see its nice little light. Then you see the teeth. */
public class AnglerFish extends SeaMonster {
    public static final int HIDE = 0, HUNT = 1;
    private int time, rest;
    private Vec3 way = Vec3.ZERO;

    public AnglerFish(EntityType<? extends AnglerFish> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 36.0).add(Attributes.ARMOR, 6.0).add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!this.isInWater()) return;
        if (this.tickCount % 10 == 0) this.setTarget(this.findFoe(level, 22.0));
        LivingEntity foe = this.getTarget();
        this.time++;
        if (this.rest > 0) this.rest--;
        if (foe == null || !isFoe(foe)) {
            this.setMobPose(HIDE);
            if (this.time % 80 == 1 || this.horizontalCollision) this.way = new Vec3(this.random.nextGaussian(), this.random.nextGaussian() * 0.3, this.random.nextGaussian());
            this.swim(this.way, 0.12, 0.05);
            return;
        }
        Vec3 to = body(foe).getBoundingBox().getCenter().subtract(this.getBoundingBox().getCenter());
        double distance = to.length();
        if (this.getMobPose() == HIDE) {
            this.swim(distance > 7.0 ? to : this.way, 0.22, 0.06); // it comes closer, very slowly
            if (distance < 8.0 && this.rest == 0 || this.hurtTime > 0) {
                this.setMobPose(HUNT);
                this.time = 0;
                this.sound(level, SoundEvents.RAVAGER_ROAR, 1.0F, 1.6F);
            }
            return;
        }
        this.swim(to, this.time < 14 ? 0.75 : 0.36, this.time < 14 ? 0.5 : 0.18);
        if (this.rest == 0 && this.getBoundingBox().inflate(0.4).intersects(body(foe).getBoundingBox())) {
            this.rest = 45;
            this.hit(level, foe, 10.0);
            foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0)); // it eats your light
            this.sound(level, SoundEvents.EVOKER_FANGS_ATTACK, 1.2F, 0.7F);
        }
        if (this.time > 160) { // it hides again
            this.setMobPose(HIDE);
            this.way = to.scale(-1.0);
            this.rest = 80;
        }
    }
}
