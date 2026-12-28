package com.deepmachines.entity;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The boss of the deep. You can't hurt its head while it has arms: cut them all off, and it is weak for a while.
 * It grows new arms two times, more of them each time, and learns new attacks.
 * Every attack shows first what will happen, so there is always a way out.
 */
public class Kraken extends SeaMonster {
    // poses for the look
    public static final int CALM = 0, ROAR = 1, WEAK = 2, SUCK = 3, DASH = 4;
    private static final int SLAM = 1, GRAB = 2, SWEEP = 3, INK = 4, WHIRL = 5, CHARGE = 6, ROCKS = 7, CALL = 8;
    private static final int[] ARMS = {6, 7, 8};
    private static final int WEAK_TICKS = 260;
    private static final double HEALTH = 420.0, RANGE = 60.0;

    private static final EntityDataAccessor<Float> DATA_SPIN = SynchedEntityData.defineId(Kraken.class, EntityDataSerializers.FLOAT);

    private final ServerBossEvent bar;
    private final List<KrakenArm> arms = new ArrayList<>();
    private Vec3 home;
    /** 0, 1, 2: it gets stronger. */
    private int stage;
    private int weak, attack, time, last, pause = 80, alone;
    private boolean started;
    private float spinBefore;
    // what the attack needs
    private final List<KrakenArm> using = new ArrayList<>();
    private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO;
    private LivingEntity held;
    private final List<LivingEntity> done = new ArrayList<>();

    public Kraken(EntityType<? extends Kraken> type, Level level) {
        super(type, level);
        this.bar = new ServerBossEvent(Mth.createInsecureUUID(this.random), this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_6);
        this.bar.setDarkenScreen(true);
        this.xpReward = 500;
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPIN, 0.0F);
    }

    /** The arms turn around the body. */
    double getSpin(float partialTick) { return Mth.lerp(partialTick, this.spinBefore, this.entityData.get(DATA_SPIN)); }

    public void begin(Vec3 home, int players) {
        this.home = home;
        AttributeInstance max = this.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) max.setBaseValue(HEALTH * Config.KRAKEN_HEALTH.get() * (1.0 + 0.5 * (Math.max(1, players) - 1)));
        this.setHealth(this.getMaxHealth());
    }

    // ------------------------------------------------------------------ every tick

    @Override
    public void tick() {
        this.spinBefore = this.entityData.get(DATA_SPIN);
        super.tick();
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.home == null) this.home = this.position();
        this.updateBar(level);
        this.arms.removeIf(Entity::isRemoved);
        if (!this.started) {
            this.started = true;
            if (this.weak <= 0) this.growArms(level);
            this.setMobPose(ROAR);
            this.sound(level, SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.5F);
        }
        if (this.tickCount % 10 == 0 || this.getTarget() == null || !isFoe(this.getTarget())) this.setTarget(this.findPrey(level));
        LivingEntity foe = this.getTarget();
        if (foe == null) {
            this.stopAttack();
            this.restArms();
            if (++this.alone > 900) this.leave(level); // everybody is dead or gone
            return;
        }
        this.alone = 0;
        if (this.weak > 0) {
            this.beWeak(level);
            return;
        }
        this.setSpin(this.entityData.get(DATA_SPIN) + (this.attack == SWEEP && this.time > 26 ? 0.0F : 0.006F));
        Vec3 to = body(foe).getBoundingBox().getCenter().subtract(this.center());
        if (this.attack != CHARGE) {
            this.face(new Vec3(to.x, 0.0, to.z), 5.0F);
            this.setXRot(0.0F);
            this.hover(level, body(foe), to);
        }
        this.restArms();
        if (this.attack != 0) {
            if (this.attack(level, foe, to)) this.stopAttack();
            else this.time++;
            return;
        }
        if (--this.pause > 0) {
            if (this.pause < 15) this.setMobPose(CALM);
            return;
        }
        this.attack = this.choose(to.length());
        this.last = this.attack;
        this.time = 0;
        this.using.clear();
        this.done.clear();
    }

    private void setSpin(float spin) { this.entityData.set(DATA_SPIN, spin); }

    private Vec3 center() { return this.getBoundingBox().getCenter(); }

    /** Goes to a good place: near the player, but not too close, and in the middle of the water. */
    private void hover(ServerLevel level, LivingEntity foe, Vec3 to) {
        double distance = to.horizontalDistance(), best = this.stage == 0 ? 11.0 : 9.0;
        Vec3 go = Vec3.ZERO;
        if (distance > best + 2.0) go = new Vec3(to.x, 0.0, to.z).normalize().scale(0.012 + this.stage * 0.004);
        else if (distance < best - 4.0) go = new Vec3(-to.x, 0.0, -to.z).normalize().scale(0.008);
        Vec3 back = this.home.subtract(this.position());
        if (back.horizontalDistance() > 32.0 && go.dot(back) <= 0.0) go = new Vec3(back.x, 0.0, back.z).normalize().scale(0.012); // it doesn't leave its place
        double top = level.getSeaLevel() - 7.0, low = this.home.y - 2.0, y = Math.clamp(foe.getY(), Math.min(low, top), Math.max(low, top));
        go = go.add(0.0, Math.clamp((y - this.getY()) * 0.004, -0.02, 0.02), 0.0);
        // not into walls
        if (go.horizontalDistanceSqr() > 0.0 && !this.isWater(this.center().add(new Vec3(go.x, 0.0, go.z).normalize().scale(3.5)))) go = new Vec3(0.0, go.y, 0.0);
        this.setDeltaMovement(this.getDeltaMovement().add(go));
    }

    private LivingEntity findPrey(ServerLevel level) {
        ServerPlayer best = null;
        for (ServerPlayer p : level.players()) {
            if (isFoe(p) && p.distanceTo(this) < RANGE && (best == null || p.distanceToSqr(this) < best.distanceToSqr(this))) best = p;
        }
        return best;
    }

    private List<LivingEntity> prey(ServerLevel level, double range) {
        List<LivingEntity> list = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (isFoe(p) && p.distanceTo(this) < range) list.add(p);
        return list;
    }

    /** One hit for each body: two players in one submarine are one. */
    private boolean first(LivingEntity e) {
        if (this.done.contains(body(e))) return false;
        this.done.add(body(e));
        return true;
    }

    private void leave(ServerLevel level) {
        Vec3 c = this.center();
        level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 200, 3.0, 3.0, 3.0, 0.1);
        this.discard();
    }

    // ------------------------------------------------------------------ arms

    private void growArms(ServerLevel level) {
        int count = ARMS[Math.min(this.stage, 2)];
        for (int i = 0; i < count; i++) {
            KrakenArm arm = new KrakenArm(DeepMachines.KRAKEN_ARM.get(), level);
            arm.belongTo(this, (float) (Math.PI * 2.0 * i / count));
            arm.snapTo(this.getX(), this.getY(), this.getZ(), 0.0F, 0.0F);
            AttributeInstance max = arm.getAttribute(Attributes.MAX_HEALTH);
            if (max != null) max.setBaseValue(max.getBaseValue() * Config.KRAKEN_HEALTH.get());
            arm.setHealth(arm.getMaxHealth());
            level.addFreshEntity(arm);
            this.arms.add(arm);
        }
    }

    /** Arms without a job wave around the body. */
    private void restArms() {
        for (KrakenArm arm : this.arms) {
            if (arm.busy) continue;
            double a = arm.angle() + this.entityData.get(DATA_SPIN), t = this.tickCount * 0.05 + arm.angle() * 2.0;
            double r = 7.5 + Math.sin(t) * 1.5;
            arm.goal = this.position().add(Math.cos(a) * r, -1.5 + Math.sin(t * 1.3) * 2.5, Math.sin(a) * r);
            arm.speed = 0.35;
        }
    }

    void armLost(KrakenArm arm) {
        this.arms.remove(arm);
        if (this.using.remove(arm) && this.attack == GRAB) this.held = null;
        if (!this.arms.isEmpty() || !(this.level() instanceof ServerLevel level) || this.weak > 0) return;
        // the last one is gone
        this.stopAttack();
        this.weak = WEAK_TICKS;
        this.setMobPose(WEAK);
        this.sound(level, SoundEvents.ENDER_DRAGON_HURT, 4.0F, 0.5F);
        this.tell(level, "message.deepmachines.kraken_weak");
    }

    private void tell(ServerLevel level, String message) { for (LivingEntity p : this.prey(level, RANGE)) ((ServerPlayer) p).sendOverlayMessage(Component.translatable(message)); }

    private void beWeak(ServerLevel level) {
        this.setMobPose(WEAK);
        if (this.tickCount % 8 == 0) {
            Vec3 c = this.center();
            level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y - 1.5, c.z, 6, 1.0, 0.4, 1.0, 0.02);
        }
        if (--this.weak == 0) this.growBack(level);
    }

    private void growBack(ServerLevel level) {
        this.weak = 0;
        this.growArms(level);
        this.setMobPose(ROAR);
        this.pause = 50;
        this.sound(level, SoundEvents.ENDER_DRAGON_GROWL, 4.0F, 0.6F + this.stage * 0.1F);
        for (LivingEntity e : this.prey(level, 9.0)) push(e, body(e).position().subtract(this.position()).normalize().scale(1.6));
        this.tell(level, "message.deepmachines.kraken_grows");
    }

    /** It gets stronger at 2/3 and at 1/3 of its health. */
    private float gate() { return this.stage >= 2 ? 0.0F : this.getMaxHealth() * (2 - this.stage) / 3.0F; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        if (!(source.getEntity() instanceof ServerPlayer player)) return false;
        if (this.weak <= 0) {
            player.sendOverlayMessage(Component.translatable("message.deepmachines.kraken_arms", this.arms.size()));
            if (this.tickCount % 3 == 0) this.sound(level, SoundEvents.SHIELD_BLOCK.value(), 1.0F, 0.6F);
            return false;
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (this.isAlive() && this.stage < 2 && this.getHealth() <= this.gate()) {
            this.setHealth(Math.max(1.0F, this.gate()));
            this.stage++;
            this.growBack(level);
        }
        return hurt;
    }

    // ------------------------------------------------------------------ attacks

    private int choose(double distance) {
        List<Integer> can = new ArrayList<>(List.of(SLAM, SLAM, GRAB, SWEEP, INK));
        if (distance > 7.0) can.add(WHIRL);
        if (this.stage >= 1) can.addAll(List.of(CHARGE, ROCKS));
        if (this.stage >= 2) can.addAll(List.of(CALL, WHIRL));
        if (distance > 17.0) can.removeAll(List.of(SLAM, GRAB, SWEEP)); // too far for the arms
        if (can.stream().allMatch(a -> a == INK)) can.add(WHIRL);
        for (int i = 0; i < 8; i++) {
            int a = can.get(this.random.nextInt(can.size()));
            if (a != this.last) return a;
        }
        return can.getFirst();
    }

    private void stopAttack() {
        for (KrakenArm arm : this.arms) arm.busy = false;
        this.using.clear();
        this.held = null;
        if (this.attack == 0) return;
        this.attack = 0;
        this.pause = 34 - this.stage * 9;
        this.setMobPose(CALM);
    }

    /** Free arms, the nearest ones first. */
    private void take(int count, Vec3 near) {
        this.arms.stream().filter(a -> !a.busy).sorted(java.util.Comparator.comparingDouble(a -> a.position().distanceToSqr(near))).limit(count).forEach(a -> {
            a.busy = true;
            a.hurtSince = 0.0F;
            this.using.add(a);
        });
    }

    /** True = it is over. */
    private boolean attack(ServerLevel level, LivingEntity foe, Vec3 to) {
        return switch (this.attack) {
            case SLAM -> this.slam(level, foe);
            case GRAB -> this.grab(level, foe);
            case SWEEP -> this.sweep(level, foe);
            case INK -> this.ink(level, foe);
            case WHIRL -> this.whirl(level);
            case CHARGE -> this.charge(level, to);
            case ROCKS -> this.rocks(level, foe);
            case CALL -> this.call(level);
            default -> true;
        };
    }

    private static DustParticleOptions red(float size) { return new DustParticleOptions(0xFF3A2A, size); }

    /** A red line in the water: get away from it. */
    private void line(ServerLevel level, Vec3 a, Vec3 b, double wide) {
        int steps = (int) (a.distanceTo(b) * 1.6);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = a.lerp(b, i / (double) Math.max(1, steps));
            level.sendParticles(red(1.6F), p.x, p.y, p.z, 1, wide * 0.3, wide * 0.3, wide * 0.3, 0.0);
        }
    }

    private static double distance(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 way = b.subtract(a);
        double t = Math.clamp(p.subtract(a).dot(way) / Math.max(1.0E-4, way.lengthSqr()), 0.0, 1.0);
        return p.distanceTo(a.add(way.scale(t)));
    }

    private boolean slam(ServerLevel level, LivingEntity foe) {
        int ready = 24 - this.stage * 3;
        if (this.time == 0) {
            this.take(1 + this.stage, foe.position());
            this.from = this.center();
            Vec3 at = body(foe).getBoundingBox().getCenter();
            this.aim = this.from.add(at.subtract(this.from).normalize().scale(16.0));
            this.sound(level, SoundEvents.RAVAGER_ROAR, 2.5F, 0.5F);
        }
        if (this.using.isEmpty()) return true;
        for (int i = 0; i < this.using.size(); i++) {
            KrakenArm arm = this.using.get(i);
            Vec3 end = this.end(i);
            if (this.time < ready) { // it lifts the arm
                arm.goal = this.from.lerp(end, 0.35).add(0.0, 7.0, 0.0);
                arm.speed = 0.7;
                if (this.time % 4 == 0) this.line(level, this.from, end, 1.0);
            } else {
                arm.goal = end;
                arm.speed = 3.2;
            }
        }
        if (this.time >= ready + 2 && this.time <= ready + 6) {
            for (LivingEntity e : this.prey(level, 24.0)) {
                for (int i = 0; i < this.using.size(); i++) {
                    if (distance(body(e).getBoundingBox().getCenter(), this.from, this.end(i)) > 1.7 + body(e).getBbWidth() * 0.5 || !this.first(e)) continue;
                    this.hit(level, e, 16.0);
                    push(e, this.end(i).subtract(this.from).normalize().scale(1.0));
                }
            }
        }
        if (this.time == ready + 2) {
            this.sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
            for (int i = 0; i < this.using.size(); i++) {
                for (double d = 0.0; d <= 1.0; d += 0.08) {
                    Vec3 p = this.from.lerp(this.end(i), d);
                    level.sendParticles(ParticleTypes.BUBBLE, p.x, p.y, p.z, 8, 0.6, 0.6, 0.6, 0.1);
                }
            }
        }
        return this.time > ready + 16;
    }

    /** More arms go to the left and to the right of the first one. */
    private Vec3 end(int i) {
        double a = i == 0 ? 0.0 : i == 1 ? 0.5 : -0.5;
        return this.from.add(this.aim.subtract(this.from).yRot((float) a));
    }

    private boolean grab(ServerLevel level, LivingEntity foe) {
        if (this.time == 0) {
            this.take(1, foe.position());
            this.held = null;
            this.sound(level, SoundEvents.WARDEN_TENDRIL_CLICKS, 3.0F, 0.5F);
        }
        if (this.using.isEmpty()) return true;
        KrakenArm arm = this.using.getFirst();
        LivingEntity body = body(foe);
        Vec3 at = body.getBoundingBox().getCenter().subtract(0.0, arm.getBbHeight() * 0.5, 0.0);
        if (this.held == null) {
            arm.goal = at;
            arm.speed = this.time < 16 ? 0.2 : 0.62 + this.stage * 0.06;
            if (this.time % 3 == 0) level.sendParticles(red(1.3F), arm.getX(), arm.getY() + 0.7, arm.getZ(), 4, 0.5, 0.5, 0.5, 0.0);
            if (this.time > 16 && arm.position().distanceTo(at) < 1.2 + body.getBbWidth() * 0.4) {
                this.held = foe;
                this.time = 200;
                arm.hurtSince = 0.0F;
                this.sound(level, SoundEvents.SLIME_ATTACK, 2.0F, 0.5F);
                if (foe instanceof ServerPlayer p) p.sendOverlayMessage(Component.translatable("message.deepmachines.kraken_grab"));
            }
            return this.time > 80 || arm.position().distanceTo(this.position()) > 20.0;
        }
        if (!isFoe(this.held) || arm.hurtSince >= 15.0F) return true;
        LivingEntity caught = body(this.held);
        Vec3 mouth = this.center().add(this.getViewVector(1.0F).scale(5.5));
        arm.goal = mouth;
        arm.speed = 0.3;
        Vec3 pull = arm.position().add(0.0, arm.getBbHeight() * 0.5, 0.0).subtract(caught.getBoundingBox().getCenter());
        if (caught instanceof Submarine sub) {
            sub.pull(pull.scale(0.2));
        } else {
            caught.setDeltaMovement(pull.scale(0.35));
            caught.hurtMarked = true;
        }
        if ((this.time - 200) % 16 == 15) {
            this.hit(level, this.held, 4.0);
            this.sound(level, SoundEvents.SLIME_SQUISH, 1.5F, 0.5F);
        }
        if (this.time < 300) return false;
        push(this.held, caught.position().subtract(this.position()).normalize().scale(1.8)); // it throws you away
        return true;
    }

    private boolean sweep(ServerLevel level, LivingEntity foe) {
        if (this.time == 0) {
            this.take(this.arms.size(), foe.position());
            this.aim = body(foe).getBoundingBox().getCenter(); // only the height
            this.sound(level, SoundEvents.RAVAGER_ROAR, 2.5F, 0.7F);
        }
        double radius = 13.0, turn = this.time < 30 ? 0.0 : (this.time - 30) * 0.13;
        if (this.time < 30 && this.time % 5 == 0) {
            for (int i = 0; i < 70; i++) {
                double a = Math.PI * 2.0 * i / 70.0, r = 3.0 + (i % 5) * 2.5;
                level.sendParticles(red(1.6F), this.getX() + Math.cos(a) * r, this.aim.y, this.getZ() + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        for (KrakenArm arm : this.using) {
            double a = arm.angle() + this.entityData.get(DATA_SPIN) + turn;
            arm.goal = new Vec3(this.getX() + Math.cos(a) * radius, this.aim.y - 0.7, this.getZ() + Math.sin(a) * radius);
            arm.speed = this.time < 30 ? 0.8 : 2.5;
        }
        if (this.time >= 30) {
            if (this.time % 8 == 0) this.sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.5F);
            for (LivingEntity e : this.prey(level, 24.0)) {
                Vec3 at = body(e).getBoundingBox().getCenter();
                if (Math.abs(at.y - this.aim.y) > 1.2 + body(e).getBbHeight() * 0.5 || Math.hypot(at.x - this.getX(), at.z - this.getZ()) > radius + 0.8 || !this.first(e)) continue;
                this.hit(level, e, 13.0);
                push(e, at.subtract(this.center()).normalize().scale(1.1));
            }
        }
        return this.using.isEmpty() || this.time > 62;
    }

    private boolean ink(ServerLevel level, LivingEntity foe) {
        if (this.time == 0) {
            this.aim = body(foe).getBoundingBox().getCenter();
            this.sound(level, SoundEvents.SQUID_SQUIRT, 3.0F, 0.5F);
        }
        Vec3 from = this.center();
        if (this.time < 12) { // the cloud flies to you
            Vec3 p = from.lerp(this.aim, this.time / 12.0);
            level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 25, 0.8, 0.8, 0.8, 0.02);
            return false;
        }
        if (this.time % 4 == 0) level.sendParticles(ParticleTypes.SQUID_INK, this.aim.x, this.aim.y, this.aim.z, 60, 2.4, 2.0, 2.4, 0.01);
        for (LivingEntity e : this.prey(level, 40.0)) {
            if (body(e).getBoundingBox().getCenter().distanceTo(this.aim) > 5.5 || !this.first(e)) continue;
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 65, 0));
            this.hit(level, e, 5.0);
        }
        return this.time > 50;
    }

    private boolean whirl(ServerLevel level) {
        int ready = 25, end = 115;
        this.setMobPose(SUCK);
        if (this.time == 0) this.sound(level, SoundEvents.WARDEN_SONIC_CHARGE, 4.0F, 0.6F);
        Vec3 mouth = this.center();
        if (this.time % 2 == 0) {
            for (int i = 0; i < 10; i++) {
                double a = this.time * 0.25 + i * Math.PI / 5.0, r = 14.0 - (this.time * 0.6 + i * 1.7) % 12.0;
                level.sendParticles(ParticleTypes.BUBBLE, mouth.x + Math.cos(a) * r, mouth.y + Math.sin(a * 0.7) * r * 0.4, mouth.z + Math.sin(a) * r, 2, 0.2, 0.2, 0.2, 0.0);
            }
        }
        if (this.time < ready) return false;
        if (this.time % 25 == 0) this.sound(level, SoundEvents.CONDUIT_AMBIENT, 3.0F, 0.5F);
        for (LivingEntity e : this.prey(level, 26.0)) {
            LivingEntity body = body(e);
            Vec3 to = mouth.subtract(body.getBoundingBox().getCenter());
            if (to.length() < 4.6) { // too close
                if (this.first(e)) {
                    this.hit(level, e, 20.0);
                    this.sound(level, SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.4F);
                    push(e, to.normalize().scale(-2.0));
                }
                continue;
            }
            if (this.done.contains(body)) continue;
            push(e, to.normalize().scale(body instanceof Submarine ? 0.09 : 0.04)); // swim away as fast as you can
        }
        return this.time > end || this.done.size() >= this.prey(level, 26.0).size() && !this.done.isEmpty();
    }

    private boolean charge(ServerLevel level, Vec3 to) {
        int ready = 26;
        if (this.time == 0) {
            this.from = this.center();
            this.aim = this.from.add(to.normalize().scale(Math.min(24.0, to.length() + 7.0)));
            this.sound(level, SoundEvents.ENDER_DRAGON_GROWL, 3.0F, 0.8F);
        }
        Vec3 way = this.aim.subtract(this.from).normalize();
        this.setMobPose(DASH);
        this.face(way, 12.0F);
        if (this.time < ready) {
            if (this.time % 4 == 0) this.line(level, this.from, this.aim, 4.0);
            this.setDeltaMovement(way.scale(-0.05));
            return false;
        }
        double left = this.aim.subtract(this.center()).dot(way);
        if (left < 1.0 || this.time > ready + 30 || !this.isWater(this.center().add(way.scale(2.5)))) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.3));
            return true;
        }
        this.setDeltaMovement(way.scale(1.0));
        level.sendParticles(ParticleTypes.BUBBLE, this.getX(), this.getY() + 2.0, this.getZ(), 20, 1.5, 1.5, 1.5, 0.1);
        for (LivingEntity e : this.prey(level, 10.0)) {
            if (!this.getBoundingBox().inflate(0.7).intersects(body(e).getBoundingBox()) || !this.first(e)) continue;
            this.hit(level, e, 18.0);
            push(e, way.scale(1.5));
        }
        return false;
    }

    private boolean rocks(ServerLevel level, LivingEntity foe) {
        this.setMobPose(ROAR);
        if (this.time == 0) this.sound(level, SoundEvents.RAVAGER_ROAR, 2.5F, 0.9F);
        if (this.time >= 20 && this.time % 8 == 4) {
            Vec3 from = this.center().add(this.getViewVector(1.0F).scale(3.0)), way = body(foe).getBoundingBox().getCenter().subtract(from).normalize();
            for (int i = -1; i <= 1; i++) SeaShot.shoot(level, this, SeaShot.ROCK, from, way.yRot(i * 0.2F), 0.85, 11.0 * Config.MONSTER_DAMAGE.get());
            this.sound(level, SoundEvents.STONE_BREAK, 3.0F, 0.5F);
        }
        return this.time > 55;
    }

    private boolean call(ServerLevel level) {
        this.setMobPose(ROAR);
        if (this.time == 0) this.sound(level, SoundEvents.CONDUIT_ACTIVATE, 4.0F, 0.6F);
        if (this.time == 20 && level.getEntitiesOfClass(ElectricJellyfish.class, this.getBoundingBox().inflate(30.0)).size() < 6) {
            for (int i = 0; i < 3; i++) {
                double a = this.random.nextDouble() * Math.PI * 2.0;
                ElectricJellyfish jelly = new ElectricJellyfish(DeepMachines.JELLYFISH.get(), level);
                Vec3 at = this.position().add(Math.cos(a) * 6.0, 1.0, Math.sin(a) * 6.0);
                if (!this.isWater(at)) continue;
                jelly.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
                level.addFreshEntity(jelly);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.5, at.z, 25, 0.5, 0.5, 0.5, 0.1);
            }
        }
        return this.time > 35;
    }

    // ------------------------------------------------------------------ weapons of the players

    /** Does something that flies from a to b hit an arm? Gives back the arm and the place. */
    static KrakenArm armHit(ServerLevel level, Vec3 a, Vec3 b, double wide) {
        for (KrakenArm arm : level.getEntitiesOfClass(KrakenArm.class, new AABB(a, b).inflate(22.0), Entity::isAlive)) {
            for (Vec3 p : arm.curve(22, 1.0F)) if (distance(p, a, b) < wide) return arm;
        }
        return null;
    }

    // ------------------------------------------------------------------ the end

    @Override
    protected void tickDeath() {
        this.deathTime++;
        if (!(this.level() instanceof ServerLevel level)) return;
        Vec3 c = this.center();
        this.setDeltaMovement(0.0, -0.05, 0.0);
        if (this.deathTime % 4 == 0) level.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 40, 1.8, 1.8, 1.8, 0.05);
        if (this.deathTime % 12 == 0) level.sendParticles(ParticleTypes.EXPLOSION, c.x + this.random.nextGaussian() * 2.0, c.y + this.random.nextGaussian() * 2.0, c.z + this.random.nextGaussian() * 2.0, 1, 0.0, 0.0, 0.0, 0.0);
        if (this.deathTime == 1) this.sound(level, SoundEvents.ENDER_DRAGON_DEATH, 4.0F, 0.7F);
        if (this.deathTime < 70) return;
        // everybody who was there gets a core, so it can't get lost in the deep
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.distanceTo(this) > RANGE) continue;
            p.getInventory().placeItemBackInInventory(new ItemStack(DeepMachines.KRAKEN_CORE.get()));
            p.getInventory().placeItemBackInInventory(new ItemStack(DeepMachines.TITANIUM_INGOT.get(), 12));
            p.sendSystemMessage(Component.translatable("message.deepmachines.kraken_dead"));
            DeepMachines.award(p, "kraken");
        }
        net.minecraft.world.entity.ExperienceOrb.award(level, c, this.xpReward);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 12, 2.0, 2.0, 2.0, 0.0);
        this.remove(RemovalReason.KILLED);
    }

    @Override
    public void die(DamageSource source) {
        for (KrakenArm arm : List.copyOf(this.arms)) arm.discard();
        this.arms.clear();
        super.die(source);
        this.setMobPose(WEAK);
    }

    @Override
    public void remove(RemovalReason reason) {
        for (KrakenArm arm : List.copyOf(this.arms)) arm.discard();
        this.arms.clear();
        this.bar.removeAllPlayers();
        super.remove(reason);
    }

    private void updateBar(ServerLevel level) {
        this.bar.setProgress(this.getHealth() / this.getMaxHealth());
        this.bar.setColor(this.weak > 0 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
        if (this.tickCount % 10 != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.distanceTo(this) < RANGE) this.bar.addPlayer(p);
            else this.bar.removePlayer(p);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bar.removePlayer(player);
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Stage", this.stage);
        out.putInt("Weak", this.weak);
        if (this.home != null) out.store("Home", BlockPos.CODEC, BlockPos.containing(this.home));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        this.stage = Math.clamp(in.getIntOr("Stage", 0), 0, 2);
        this.weak = in.getIntOr("Weak", 0);
        this.home = in.read("Home", BlockPos.CODEC).map(Vec3::atBottomCenterOf).orElse(null);
    }
}
