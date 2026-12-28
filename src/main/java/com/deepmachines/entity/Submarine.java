package com.deepmachines.entity;

import com.deepmachines.Config;
import com.deepmachines.DeepMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import java.util.function.Predicate;

/** You steer it with your eyes. It has air, light, a chest and a battery, and room for two. */
public class Submarine extends Mob implements HasCustomInventoryScreen {
    public static final int MAX_ENERGY = 24000, BIG_ENERGY = 60000;
    public static final int DRILL_ARM = 1, LAUNCHER = 2, PLATES = 4, BATTERY = 8, CORE = 16;
    private static final int COAL_ENERGY = 1600, MOVE_POWER = 2, DRILL_POWER = 12, TORPEDO_POWER = 200, TORPEDO_TICKS = 25;
    private static final double HEALTH = 80.0, PLATES_HEALTH = 160.0, ARMOR = 6.0, PLATES_ARMOR = 16.0;

    private static final EntityDataAccessor<Integer> DATA_ENERGY = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_UPGRADES = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TORPEDOES = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_PULL_X = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PULL_Y = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_PULL_Z = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_DRILLING = SynchedEntityData.defineId(Submarine.class, EntityDataSerializers.BOOLEAN);

    private final SimpleContainer chest = new SimpleContainer(27) {
        @Override
        public boolean stillValid(Player player) { return Submarine.this.isAlive() && player.distanceToSqr(Submarine.this) < 64.0; }
    };
    private int energy, reload;
    /** How far the screw has turned (only for the look). */
    public float screw, screwBefore;

    public Submarine(EntityType<? extends Submarine> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ARMOR, ARMOR).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.MOVEMENT_SPEED, 0.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ENERGY, 0);
        builder.define(DATA_UPGRADES, 0);
        builder.define(DATA_TORPEDOES, 0);
        builder.define(DATA_DRILLING, false);
        builder.define(DATA_PULL_X, 0.0F);
        builder.define(DATA_PULL_Y, 0.0F);
        builder.define(DATA_PULL_Z, 0.0F);
    }

    public int getEnergy() { return this.level().isClientSide() ? this.entityData.get(DATA_ENERGY) : this.energy; }

    public int getMaxEnergy() { return this.has(BATTERY) ? BIG_ENERGY : MAX_ENERGY; }

    public boolean has(int upgrade) { return (this.entityData.get(DATA_UPGRADES) & upgrade) != 0; }

    public int getTorpedoes() { return this.entityData.get(DATA_TORPEDOES); }

    public boolean isDrilling() { return this.entityData.get(DATA_DRILLING); }

    public int charge(int amount) {
        int taken = Math.max(0, Math.min(amount, this.getMaxEnergy() - this.energy));
        this.energy += taken;
        return taken;
    }

    /** A shock. */
    public void drain(int amount) { this.energy = Math.max(0, this.energy - amount); }

    // Only the computer of the driver moves the submarine. So when something pulls it, everybody has to know.
    private Vec3 pull = Vec3.ZERO;

    /** Pulls or pushes the submarine in this tick. A big push goes on for some ticks. */
    public void pull(Vec3 way) { this.pull = this.pull.add(way); }

    private void sendPull() {
        this.entityData.set(DATA_PULL_X, (float) this.pull.x);
        this.entityData.set(DATA_PULL_Y, (float) this.pull.y);
        this.entityData.set(DATA_PULL_Z, (float) this.pull.z);
        if (!(this.getControllingPassenger() instanceof Player)) this.setDeltaMovement(this.getDeltaMovement().add(this.pull.scale(0.5)));
        this.pull = this.pull.lengthSqr() < 0.01 ? Vec3.ZERO : this.pull.scale(0.5);
    }

    // ------------------------------------------------------------------ driving (on the computer of the driver)

    @Override
    public LivingEntity getControllingPassenger() { return this.getFirstPassenger() instanceof Player player ? player : null; }

    @Override
    protected boolean canAddPassenger(Entity passenger) { return this.getPassengers().size() < 2; }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float side = player.xxa * 0.6F, forward = 0.0F, up = 0.0F;
        if (player.zza != 0.0F) {
            float pitch = player.getXRot() * ((float) Math.PI / 180.0F), way = player.zza > 0.0F ? 1.0F : -0.5F;
            forward = (float) Math.cos(pitch) * way;
            up = (float) -Math.sin(pitch) * way;
        }
        if (player.isJumping()) up += 0.7F;
        return new Vec3(side, up, forward);
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        float turn = net.minecraft.util.Mth.wrapDegrees(player.getYRot() - this.getYRot()) * 0.25F;
        this.setRot(this.getYRot() + turn, player.getXRot() * 0.5F);
        this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
    }

    @Override
    public void travel(Vec3 input) {
        if (this.isInWater()) {
            float speed = this.getEnergy() > 0 ? 0.095F : 0.02F; // without power it is very slow, but you can always come up
            if (this.getControllingPassenger() != null) {
                Vec3 pulled = new Vec3(this.entityData.get(DATA_PULL_X), this.entityData.get(DATA_PULL_Y), this.entityData.get(DATA_PULL_Z));
                if (pulled.lengthSqr() > 1.0E-5) this.setDeltaMovement(this.getDeltaMovement().add(pulled.scale(0.5)));
            }
            this.travelFlying(input, speed, speed, speed);
        } else {
            super.travel(Vec3.ZERO); // it falls and lies on the ground
        }
    }

    @Override
    public boolean onClimbable() { return false; }

    // ------------------------------------------------------------------ every tick

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            this.serverTick(level);
            return;
        }
        this.screwBefore = this.screw;
        double speed = this.position().distanceTo(new Vec3(this.xo, this.yo, this.zo));
        this.screw += (float) Math.min(1.2, speed * 3.0);
        if (this.isInWater() && speed > 0.08) {
            Vec3 back = this.position().add(0.0, 1.0, 0.0).subtract(this.look().scale(1.9));
            for (int i = 0; i < 2; i++) this.level().addParticle(ParticleTypes.BUBBLE, back.x + this.random.nextGaussian() * 0.2, back.y + this.random.nextGaussian() * 0.2, back.z + this.random.nextGaussian() * 0.2, 0.0, 0.05, 0.0);
        }
    }

    private Vec3 look() { return this.getViewVector(1.0F); }

    private void serverTick(ServerLevel level) {
        if (this.reload > 0) this.reload--;
        if (this.has(CORE)) this.energy = this.getMaxEnergy();
        this.sendPull();
        for (Entity e : this.getPassengers()) {
            if (!(e instanceof LivingEntity rider)) continue;
            rider.setAirSupply(rider.getMaxAirSupply());
            if (this.energy > 0 && this.isUnderWater()) rider.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
        if (this.getControllingPassenger() instanceof ServerPlayer driver) {
            Input keys = driver.getLastClientInput();
            if (this.isInWater() && (keys.forward() || keys.backward() || keys.left() || keys.right() || keys.jump())) this.energy = Math.max(0, this.energy - Config.use(MOVE_POWER));
            if (this.isDrilling()) this.drill(level, driver);
        } else if (this.isDrilling()) {
            this.entityData.set(DATA_DRILLING, false);
        }
        if (this.tickCount % 5 == 0) {
            this.entityData.set(DATA_ENERGY, this.energy);
            this.entityData.set(DATA_TORPEDOES, this.count(DeepMachines.TORPEDO.get()));
        }
    }

    private int count(Item item) {
        int count = 0;
        for (int i = 0; i < this.chest.getContainerSize(); i++) if (this.chest.getItem(i).is(item)) count += this.chest.getItem(i).getCount();
        return count;
    }

    // ------------------------------------------------------------------ the drill arm

    public void toggleDrill() {
        if (!this.has(DRILL_ARM)) return;
        boolean on = !this.isDrilling() && this.energy > 0;
        this.entityData.set(DATA_DRILLING, on);
        this.playSound(on ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 0.7F, 0.8F);
    }

    /** Digs a way that is big enough for the submarine. What it finds goes into the chest. */
    private void drill(ServerLevel level, ServerPlayer driver) {
        if (this.energy <= 0) {
            this.entityData.set(DATA_DRILLING, false);
            return;
        }
        if (this.tickCount % 10 == 0) { // it also hurts monsters in front of it
            Vec3 tip = this.position().add(0.0, 1.0, 0.0).add(driver.getLookAngle().scale(2.6));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(tip, tip).inflate(1.4), e -> e != this && !this.hasPassenger(e) && !(e instanceof Player))) {
                e.hurtServer(level, level.damageSources().playerAttack(driver), 7.0F);
            }
        }
        if (this.tickCount % 3 != 0) return;
        Vec3 look = driver.getLookAngle(), from = this.position().add(0.0, 1.0, 0.0);
        BlockPos best = null;
        double near = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(from.x - 4.0, from.y - 4.0, from.z - 4.0), BlockPos.containing(from.x + 4.0, from.y + 4.0, from.z + 4.0))) {
            Vec3 way = Vec3.atCenterOf(pos).subtract(from);
            double front = way.dot(look);
            if (front < 0.4 || front > 3.4 || way.subtract(look.scale(front)).lengthSqr() > 1.75 * 1.75 || front >= near) continue;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.hasBlockEntity()) continue;
            float hard = state.getDestroySpeed(level, pos);
            if (hard < 0.0F || hard > 40.0F || !level.mayInteract(driver, pos)) continue;
            best = pos.immutable();
            near = front;
        }
        if (best == null) return;
        this.energy = Math.max(0, this.energy - Config.use(DRILL_POWER));
        BlockState state = level.getBlockState(best);
        for (ItemStack drop : Block.getDrops(state, level, best, null, driver, new ItemStack(Items.DIAMOND_PICKAXE))) {
            ItemStack left = this.chest.addItem(drop);
            if (!left.isEmpty()) Block.popResource(level, best, left);
        }
        level.destroyBlock(best, false);
    }

    // ------------------------------------------------------------------ torpedoes

    public void fire(ServerPlayer driver) {
        if (!this.has(LAUNCHER) || this.reload > 0 || !(this.level() instanceof ServerLevel level)) return;
        ItemStack ammo = ItemStack.EMPTY;
        for (int i = 0; i < this.chest.getContainerSize() && ammo.isEmpty(); i++) if (this.chest.getItem(i).is(DeepMachines.TORPEDO.get())) ammo = this.chest.getItem(i);
        for (int i = 0; i < driver.getInventory().getContainerSize() && ammo.isEmpty(); i++) if (driver.getInventory().getItem(i).is(DeepMachines.TORPEDO.get())) ammo = driver.getInventory().getItem(i);
        boolean free = driver.isCreative();
        if (!free && ammo.isEmpty()) {
            driver.sendOverlayMessage(Component.translatable("message.deepmachines.no_torpedoes"));
            return;
        }
        if (!free && this.energy < TORPEDO_POWER) {
            driver.sendOverlayMessage(Component.translatable("message.deepmachines.no_power"));
            return;
        }
        if (!free) {
            ammo.shrink(1);
            this.chest.setChanged();
            this.energy -= TORPEDO_POWER;
        }
        this.reload = TORPEDO_TICKS;
        Vec3 look = driver.getLookAngle();
        SeaShot.shoot(level, driver, SeaShot.TORPEDO, this.position().add(0.0, 0.8, 0.0).add(look.scale(1.8)), look, 1.1, 26.0);
        level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.2F, 0.5F);
    }

    // ------------------------------------------------------------------ clicking on it

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int upgrade = stack.is(DeepMachines.DRILL_ARM.get()) ? DRILL_ARM : stack.is(DeepMachines.TORPEDO_LAUNCHER.get()) ? LAUNCHER : stack.is(DeepMachines.ARMOR_PLATES.get()) ? PLATES : stack.is(DeepMachines.BIG_BATTERY.get()) ? BATTERY : stack.is(DeepMachines.KRAKEN_CORE.get()) ? CORE : 0;
        if (upgrade != 0 && !this.has(upgrade)) {
            if (!this.level().isClientSide()) {
                this.setUpgrades(this.entityData.get(DATA_UPGRADES) | upgrade);
                if (upgrade == PLATES) this.heal((float) (PLATES_HEALTH - HEALTH));
                stack.consume(1, player);
                this.playSound(SoundEvents.ANVIL_USE, 0.7F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(ItemTags.COALS) && this.getEnergy() <= this.getMaxEnergy() - COAL_ENERGY) {
            if (!this.level().isClientSide()) {
                this.charge(COAL_ENERGY);
                stack.consume(1, player);
                this.playSound(SoundEvents.FIRECHARGE_USE, 0.5F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if ((stack.is(Items.IRON_INGOT) || stack.is(DeepMachines.TITANIUM_INGOT.get())) && this.getHealth() < this.getMaxHealth()) {
            if (!this.level().isClientSide()) {
                this.heal(stack.is(Items.IRON_INGOT) ? 10.0F : 30.0F);
                stack.consume(1, player);
                this.playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            if (stack.isEmpty() && !this.isVehicle() && player instanceof ServerPlayer server) this.pickUp(server);
            return InteractionResult.SUCCESS;
        }
        if (player.isPassenger() || !this.canAddPassenger(player)) return InteractionResult.PASS;
        if (!this.level().isClientSide()) player.startRiding(this);
        return InteractionResult.SUCCESS;
    }

    private void setUpgrades(int upgrades) {
        this.entityData.set(DATA_UPGRADES, upgrades);
        boolean plates = (upgrades & PLATES) != 0;
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH), armor = this.getAttribute(Attributes.ARMOR);
        if (health != null) health.setBaseValue(plates ? PLATES_HEALTH : HEALTH);
        if (armor != null) armor.setBaseValue(plates ? PLATES_ARMOR : ARMOR);
    }

    private void pickUp(ServerPlayer player) {
        if (!this.chest.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("message.deepmachines.chest_not_empty"));
            return;
        }
        player.getInventory().placeItemBackInInventory(this.asItem());
        this.playSound(SoundEvents.ITEM_PICKUP, 0.6F, 0.8F);
        this.discard();
    }

    /** The item remembers the battery, the upgrades and the damage. */
    private ItemStack asItem() {
        ItemStack stack = new ItemStack(DeepMachines.SUBMARINE_ITEM.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt("Energy", this.energy);
            tag.putInt("Upgrades", this.entityData.get(DATA_UPGRADES));
            tag.putInt("Health", Math.round(this.getHealth()));
        });
        if (this.hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, this.getCustomName());
        return stack;
    }

    public void fromItem(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        this.setUpgrades(tag.getIntOr("Upgrades", 0));
        this.energy = Math.clamp(tag.getIntOr("Energy", 0), 0, this.getMaxEnergy());
        this.setHealth(Math.max(1.0F, tag.getIntOr("Health", (int) HEALTH)));
        this.entityData.set(DATA_ENERGY, this.energy);
        if (stack.has(DataComponents.CUSTOM_NAME)) this.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
    }

    /** E while you sit in it. */
    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!this.level().isClientSide()) player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, this.chest), this.getDisplayName()));
    }

    // ------------------------------------------------------------------ damage

    public static void registerEvents() {
        LivingAttackEvent.BUS.addListener((Predicate<LivingAttackEvent>) Submarine::onAttack);
    }

    /** Whoever sits inside is safe: the submarine takes the hit. True = no damage. */
    private static boolean onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (!(victim.getVehicle() instanceof Submarine sub) || !(sub.level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (source.getEntity() != null) sub.hurtServer(level, source, event.getAmount());
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FREEZING) || source.getMsgId().equals("inWall") || source.getMsgId().equals("cramming")) return false;
        if (source.getEntity() != null && this.hasPassenger(source.getEntity())) return false;
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            this.ejectPassengers();
            Containers.dropContents(level, this, this.chest);
            this.drop(level, new ItemStack(DeepMachines.MACHINE_FRAME.get(), 2));
            this.drop(level, new ItemStack(Items.IRON_INGOT, 12));
            if (this.has(DRILL_ARM)) this.drop(level, new ItemStack(DeepMachines.DRILL_ARM.get()));
            if (this.has(LAUNCHER)) this.drop(level, new ItemStack(DeepMachines.TORPEDO_LAUNCHER.get()));
            if (this.has(PLATES)) this.drop(level, new ItemStack(DeepMachines.ARMOR_PLATES.get()));
            if (this.has(BATTERY)) this.drop(level, new ItemStack(DeepMachines.BIG_BATTERY.get()));
            if (this.has(CORE)) this.drop(level, new ItemStack(DeepMachines.KRAKEN_CORE.get()));
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 1.0, this.getZ(), 6, 1.0, 0.6, 1.0, 0.0);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
            this.discard();
            return;
        }
        super.die(source);
    }

    private void drop(ServerLevel level, ItemStack stack) { Containers.dropItemStack(level, this.getX(), this.getY() + 0.5, this.getZ(), stack); }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }

    @Override
    public boolean removeWhenFarAway(double distance) { return false; }

    @Override
    public boolean requiresCustomPersistence() { return true; }

    @Override
    public boolean canBeLeashed() { return true; }

    @Override
    public boolean isPushable() { return !this.isVehicle(); }

    @Override
    public boolean showVehicleHealth() { return false; } // our own bar shows it

    // ------------------------------------------------------------------ saving

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Energy", this.energy);
        out.putInt("Upgrades", this.entityData.get(DATA_UPGRADES));
        for (int i = 0; i < this.chest.getContainerSize(); i++) {
            if (!this.chest.getItem(i).isEmpty()) out.store("Slot" + i, ItemStack.CODEC, this.chest.getItem(i));
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        float health = this.getHealth();
        this.energy = in.getIntOr("Energy", 0);
        this.setUpgrades(in.getIntOr("Upgrades", 0));
        this.setHealth(Math.max(health, in.getFloatOr("Health", health)));
        for (int i = 0; i < this.chest.getContainerSize(); i++) this.chest.setItem(i, in.read("Slot" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY));
        this.entityData.set(DATA_ENERGY, this.energy);
    }
}
