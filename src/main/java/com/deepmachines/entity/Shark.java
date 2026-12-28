package com.deepmachines.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Swims around you in circles, and then it comes very fast. If you go to the side at the right moment, it misses you. */
public class Shark extends SeaMonster {
    public static final int SWIM = 0, ATTACK = 1;
    private int time, circleFor = 70;
    private boolean left, bitten;
    private Vec3 way = Vec3.ZERO;

    public Shark(EntityType<? extends Shark> type, Level level) {
        super(type, level);
        this.xpReward = 12;
        this.left = this.random.nextBoolean();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 50.0).add(Attributes.ARMOR, 4.0).add(Attributes.FOLLOW_RANGE, 32.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (!this.isInWater()) return;
        if (this.tickCount % 10 == 0) this.setTarget(this.findFoe(level, 30.0));
        LivingEntity foe = this.getTarget();
        this.time++;
        if (foe == null || !isFoe(foe)) {
            this.setMobPose(SWIM);
            if (this.time % 60 == 1 || this.horizontalCollision) this.way = new Vec3(this.random.nextGaussian(), this.random.nextGaussian() * 0.2, this.random.nextGaussian());
            this.swim(this.way, 0.16, 0.06);
            return;
        }
        Vec3 at = body(foe).getBoundingBox().getCenter(), to = at.subtract(this.getBoundingBox().getCenter());
        if (this.getMobPose() == ATTACK) {
            if (this.time < 8) { // it aims
                this.way = to.normalize();
                this.face(this.way, 30.0F);
            } else if (this.time < 34) {
                this.swim(this.way.lerp(to.normalize(), 0.05), 0.85, 0.5);
                level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 0.5, this.getZ(), 3, 0.3, 0.3, 0.3, 0.0);
                if (!this.bitten && this.getBoundingBox().inflate(0.35).intersects(body(foe).getBoundingBox())) {
                    this.bitten = true;
                    this.hit(level, foe, 10.0);
                    push(foe, this.way.scale(0.7));
                    this.sound(level, SoundEvents.PHANTOM_BITE, 1.2F, 0.7F);
                }
            } else {
                this.setMobPose(SWIM);
                this.time = 0;
                this.circleFor = 50 + this.random.nextInt(50);
                this.left = this.random.nextBoolean();
            }
            return;
        }
        // around the player, 7 blocks away
        Vec3 flat = new Vec3(to.x, 0.0, to.z);
        double distance = Math.max(0.1, flat.length());
        Vec3 side = new Vec3(-flat.z, 0.0, flat.x).scale((this.left ? 1.0 : -1.0) / distance);
        Vec3 go = side.add(flat.scale((distance - 7.0) * 0.25 / distance)).add(0.0, Math.clamp(to.y * 0.3, -0.6, 0.6), 0.0);
        this.swim(go, 0.34, 0.16);
        if (distance > 12.0) this.time = Math.min(this.time, this.circleFor - 20);
        if (this.time >= this.circleFor && this.hasLineOfSight(foe)) {
            this.setMobPose(ATTACK);
            this.time = 0;
            this.bitten = false;
            this.sound(level, SoundEvents.WARDEN_TENDRIL_CLICKS, 1.5F, 0.6F);
        }
    }
}
