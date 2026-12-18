package net.semppi.semppis_mythical_legends_mod.entity.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.GoalUtils;
import net.semppi.semppis_mythical_legends_mod.entity.variant.PukisColorPalette;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import net.minecraftforge.event.ForgeEventFactory;
import net.semppi.semppis_mythical_legends_mod.entity.ModEntities;
import net.semppi.semppis_mythical_legends_mod.item.ModItems;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.instance.SingletonAnimatableInstanceCache;
import software.bernie.geckolib.core.animation.*;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.PlayState;

public class PukisEntity extends TamableAnimal implements GeoEntity {
    public static final int GOLD_CAPACITY = 64;
    private final SimpleContainer goldInventory = new SimpleContainer(1);

    private final AnimatableInstanceCache cache = new SingletonAnimatableInstanceCache(this);

    private static final EntityDataAccessor<Integer> REGION_1_COLOR =
            SynchedEntityData.defineId(PukisEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> REGION_2_COLOR =
            SynchedEntityData.defineId(PukisEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> REGION_3_COLOR =
            SynchedEntityData.defineId(PukisEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> GOLD_COUNT =
            SynchedEntityData.defineId(PukisEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> SITTING =
            SynchedEntityData.defineId(PukisEntity.class, EntityDataSerializers.BOOLEAN);

    public PukisEntity(EntityType<? extends TamableAnimal> entityType, Level level) {
        super(entityType, level);
        this.navigation = new GroundPathNavigation(this, level);
    }

    public static AttributeSupplier setAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10D)
                .add(Attributes.ATTACK_DAMAGE, 1.0f)
                .add(Attributes.ATTACK_SPEED, 1.5f)
                .add(Attributes.MOVEMENT_SPEED, 0.4f)
                .add(Attributes.FLYING_SPEED, 0.3F)
                .build();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, false));
        this.goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.0D, 10.0F, 2.0F, false));
        this.goalSelector.addGoal(4, new CollectGoldGoal());
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        applyOpenDoorsAbility();

        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Chicken.class, true));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Rabbit.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Sheep.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Tadpole.class, true));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Bat.class, true));
    }

    public int getStoredGoldCount() {
        return level().isClientSide ? entityData.get(GOLD_COUNT) : goldInventory.getItem(0).getCount();
    }

    private boolean canPursueGold(ItemEntity item) {
        ItemStack stack = item.getItem();
        ItemStack stored = goldInventory.getItem(0);
        return item.isAlive() && stack.is(Items.GOLD_INGOT)
                && stored.getCount() < GOLD_CAPACITY
                && (stored.isEmpty() || ItemStack.isSameItemSameTags(stored, stack));
    }

    private void collectGold(ItemEntity item) {
        if (level().isClientSide || item.hasPickUpDelay() || !canPursueGold(item)) {
            return;
        }

        ItemStack stack = item.getItem();
        int amount = Math.min(stack.getCount(), GOLD_CAPACITY - getStoredGoldCount());
        onItemPickup(item);
        take(item, amount);
        ItemStack pickedUp = stack.split(amount);
        if (goldInventory.isEmpty()) {
            goldInventory.setItem(0, pickedUp);
        } else {
            goldInventory.getItem(0).grow(amount);
        }

        entityData.set(GOLD_COUNT, getStoredGoldCount());
        if (stack.isEmpty()) {
            item.discard();
        } else {
            item.setItem(stack.copy());
        }
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (!goldInventory.isEmpty()) {
            spawnAtLocation(goldInventory.removeItemNoUpdate(0));
        }
    }

    private class CollectGoldGoal extends Goal {
        private ItemEntity target;
        private static final double CHASE_SPEED = 1.35D;
        private int nextPath;
        private int deadline;

        CollectGoldGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean ready() {
            return !isSitting() && !isOrderedToSit() && getTarget() == null
                    && getStoredGoldCount() < GOLD_CAPACITY;
        }

        @Override
        public boolean canUse() {
            if (!ready()) {
                return false;
            }
            // Approach freshly thrown gold while its pickup delay counts down.
            var candidates = level().getEntitiesOfClass(ItemEntity.class,
                    getBoundingBox().inflate(12, 4, 12), PukisEntity.this::canPursueGold);
            candidates.sort(Comparator.comparingDouble(item -> distanceToSqr(item)));
            for (ItemEntity item : candidates) {
                if (!hasLineOfSight(item)) {
                    continue;
                }
                if (!withinReach(item) && !canStepTo(item)) {
                    var path = getNavigation().createPath(item, 0);
                    if (path == null || !path.canReach()) {
                        continue;
                    }
                }
                target = item;
                return true;
            }
            return false;
        }

        private boolean withinReach(ItemEntity item) {
            return getBoundingBox().inflate(0.75, 0.5, 0.75).intersects(item.getBoundingBox());
        }

        private boolean canStepTo(ItemEntity item) {
            return distanceToSqr(item) <= 2.0D * 2.0D && Math.abs(getY() - item.getY()) <= 0.5D;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            deadline = tickCount + 100;
            nextPath = tickCount;
        }

        @Override
        public boolean canContinueToUse() {
            return ready() && tickCount < deadline && canPursueGold(target)
                    && distanceToSqr(target) <= 16 * 16;
        }

        @Override
        public void tick() {
            if (!canContinueToUse()) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            boolean visible = hasLineOfSight(target);
            if (visible && withinReach(target)) {
                getNavigation().stop();
                if (!target.hasPickUpDelay()) {
                    collectGold(target);
                    deadline = tickCount;
                }
            } else if (visible && canStepTo(target)) {
                // A path can finish at the block centre before the ingot is in reach.
                getNavigation().stop();
                getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), CHASE_SPEED);
                nextPath = tickCount;
            } else if (tickCount >= nextPath) {
                getNavigation().moveTo(target, CHASE_SPEED);
                nextPath = tickCount + 4;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            target = null;
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean didHurt = super.doHurtTarget(target);

        if (didHurt && !this.level().isClientSide) {
            this.triggerAnim("attackController", "attack");
        }

        return didHurt;
    }

    private void applyOpenDoorsAbility() {
        if (GoalUtils.hasGroundPathNavigation(this)) {
            ((GroundPathNavigation) this.getNavigation()).setCanOpenDoors(true);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float damageMultiplier, DamageSource source) {
        // Prevent fall damage entirely
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob mob) {
        PukisEntity baby = ModEntities.PUKIS.get().create(serverLevel);

        if (baby == null) {
            return null;
        }

        baby.setRegion1Color(this.getRegion1Color());
        baby.setRegion2Color(this.getRegion2Color());
        baby.setRegion3Color(this.getRegion3Color());

        return baby;
    }

    private static final RawAnimation BLAZING = RawAnimation.begin()
            .then("animation.pukis.blazing", Animation.LoopType.LOOP);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<>(this, "blazing", 0, state -> {
            state.getController().setAnimation(BLAZING);
            return PlayState.CONTINUE;
        }));

        controllerRegistrar.add(
                new AnimationController<>(this, "controller", 0, this::walkingPredicate)
        );

        controllerRegistrar.add(
                new AnimationController<>(this, "sitController", 0, this::sitPredicate)
        );

        controllerRegistrar.add(
                new AnimationController<>(this, "attackController", 0, state -> PlayState.STOP)
                        .triggerableAnim(
                                "attack",
                                RawAnimation.begin()
                                        .then("animation.pukis.bite", Animation.LoopType.PLAY_ONCE)
                        )
        );
    }

    private <T extends GeoAnimatable> PlayState walkingPredicate(AnimationState<T> tAnimationState) {
        if (tAnimationState.isMoving()) {
            tAnimationState.getController().setAnimation(RawAnimation.begin().then("animation.pukis.walk", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }

        tAnimationState.getController().setAnimation(RawAnimation.begin().then("animation.pukis.idle", Animation.LoopType.LOOP));
        return PlayState.CONTINUE;
    }

    private <T extends GeoAnimatable> PlayState sitPredicate(AnimationState<T> tAnimationState) {
        if (this.isSitting()) {
            tAnimationState.getController().setAnimation(RawAnimation.begin().then("animation.pukis.sleep", Animation.LoopType.LOOP));
            return PlayState.CONTINUE;
        }
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    protected void playStepSound(BlockPos pos, BlockState blockIn) {
        this.playSound(SoundEvents.WOLF_STEP, 0.15F, 1.0F);
    }

    protected SoundEvent getAmbientSound() {
        return SoundEvents.FOX_AMBIENT;
    }

    protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
        return SoundEvents.PANDA_AGGRESSIVE_AMBIENT;
    }

    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    protected float getSoundVolume() {
        return 0.2F;
    }

    @Override
    protected void dropFromLootTable(DamageSource source, boolean causedByPlayer) {
        // Drop draconic meat
        int dropCount = this.random.nextInt(1) + 0; // Randomly generate a number between 0 and 1
        for (int i = 0; i < dropCount; i++) {
            this.spawnAtLocation(new ItemStack(ModItems.DRACONIC_FLESH_PIECE.get()));
        }

        super.dropFromLootTable(source, causedByPlayer);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemstack = player.getItemInHand(hand);
        Item item = itemstack.getItem();

        Item itemForTaming = ModItems.HONEYED_PORRIDGE.get();

        if (item == itemForTaming && !isTame()) {
            if (this.level().isClientSide) {
                return InteractionResult.CONSUME;
            } else {
                if (!player.getAbilities().instabuild) {
                    itemstack.shrink(1);
                }

                if (!ForgeEventFactory.onAnimalTame(this, player)) {
                    if (!this.level().isClientSide) {
                        super.tame(player);
                        this.navigation.recomputePath();
                        this.setTarget(null);
                        this.level().broadcastEntityEvent(this, (byte)7);
                        setSitting(true);
                    }
                }

                return InteractionResult.SUCCESS;
            }
        }

        if (isTame() && !this.level().isClientSide && hand == InteractionHand.MAIN_HAND) {
            setSitting(!isSitting());
            return InteractionResult.SUCCESS;
        }

        if (itemstack.getItem() == itemForTaming) {
            return InteractionResult.PASS;
        }

        return super.mobInteract(player, hand);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ItemStack stored = ItemStack.of(tag.getCompound("PukisGold"));
        goldInventory.setItem(0, stored.is(Items.GOLD_INGOT) ? stored : ItemStack.EMPTY);
        entityData.set(GOLD_COUNT, getStoredGoldCount());

        setSitting(tag.getBoolean("isSitting"));

        if (tag.contains("PukisRegion1")) {
            setRegion1Color(tag.getInt("PukisRegion1"));
        }

        if (tag.contains("PukisRegion2")) {
            setRegion2Color(tag.getInt("PukisRegion2"));
        }

        if (tag.contains("PukisRegion3")) {
            setRegion3Color(tag.getInt("PukisRegion3"));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!goldInventory.isEmpty()) {
            tag.put("PukisGold", goldInventory.getItem(0).save(new CompoundTag()));
        }

        tag.putBoolean("isSitting", this.isSitting());

        tag.putInt("PukisRegion1", this.getRegion1Color());
        tag.putInt("PukisRegion2", this.getRegion2Color());
        tag.putInt("PukisRegion3", this.getRegion3Color());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();

        this.entityData.define(GOLD_COUNT, 0);
        this.entityData.define(SITTING, false);

        this.entityData.define(REGION_1_COLOR, 0xFFFFFF);
        this.entityData.define(REGION_2_COLOR, 0xFFFFFF);
        this.entityData.define(REGION_3_COLOR, 0xFFFFFF);
    }

    public void setSitting(boolean sitting) {
        this.entityData.set(SITTING, sitting);
        this.setOrderedToSit(sitting);
    }

    public int getRegion1Color() {
        return this.entityData.get(REGION_1_COLOR);
    }

    public int getRegion2Color() {
        return this.entityData.get(REGION_2_COLOR);
    }

    public int getRegion3Color() {
        return this.entityData.get(REGION_3_COLOR);
    }

    public void setRegion1Color(int color) {
        this.entityData.set(REGION_1_COLOR, color & 0xFFFFFF);
    }

    public void setRegion2Color(int color) {
        this.entityData.set(REGION_2_COLOR, color & 0xFFFFFF);
    }

    public void setRegion3Color(int color) {
        this.entityData.set(REGION_3_COLOR, color & 0xFFFFFF);
    }

    private static int randomColor(int[] colors, RandomSource random) {
        return colors[random.nextInt(colors.length)];
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor serverLevelAccessor,
                                        DifficultyInstance difficultyInstance,
                                        MobSpawnType mobSpawnType,
                                        @Nullable SpawnGroupData spawnGroupData,
                                        @Nullable CompoundTag compoundTag) {

        setRegion1Color(
                randomColor(
                        PukisColorPalette.REGION_1_COLORS,
                        this.getRandom()
                )
        );

        setRegion2Color(
                randomColor(
                        PukisColorPalette.REGION_2_COLORS,
                        this.getRandom()
                )
        );

        setRegion3Color(
                randomColor(
                        PukisColorPalette.REGION_3_COLORS,
                        this.getRandom()
                )
        );

        return super.finalizeSpawn(
                serverLevelAccessor,
                difficultyInstance,
                mobSpawnType,
                spawnGroupData,
                compoundTag
        );
    }

    public boolean isSitting() {
        return this.entityData.get(SITTING);
    }

    @Override
    @Nullable
    public PlayerTeam getTeam() {
        return (PlayerTeam) super.getTeam();
    }
}