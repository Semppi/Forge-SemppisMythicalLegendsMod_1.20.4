package net.semppi.semppis_mythical_legends_mod.item.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

public class FrogBucketItem extends BucketItem {

    public static final String STORED_MOB_TAG =
            "StoredFrog";

    public FrogBucketItem(Properties properties) {
        super(
                () -> Fluids.WATER,
                properties
        );
    }

    /*
     * BucketItem calls this after successfully placing
     * the water contained in the bucket.
     *
     * We then spawn the frog into that water.
     */
    @Override
    public void checkExtraContent(
            @Nullable Player player,
            Level level,
            ItemStack stack,
            BlockPos pos
    ) {

        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Frog frog =
                EntityType.FROG.create(
                        serverLevel
                );

        if (frog == null) {
            return;
        }

        /*
         * Restore the exact frog data that was saved
         * when the player put it into the bucket.
         *
         * This includes its frog variant.
         */
        if (stack.hasTag()
                && stack.getTag().contains(STORED_MOB_TAG)) {

            CompoundTag frogData =
                    stack.getTag()
                            .getCompound(
                                    STORED_MOB_TAG
                            )
                            .copy();

            frog.load(
                    frogData
            );
        }

        /*
         * Make sure the old entity position stored in
         * its data cannot affect the new placement.
         */
        frog.moveTo(
                pos.getX() + 0.5D,
                pos.getY(),
                pos.getZ() + 0.5D,
                0.0F,
                0.0F
        );

        frog.setDeltaMovement(
                0.0D,
                0.0D,
                0.0D
        );

        serverLevel.addFreshEntity(
                frog
        );
    }

    /*
     * Use the same sort of emptying sound as
     * vanilla fish buckets.
     */
    @Override
    protected void playEmptySound(
            @Nullable Player player,
            LevelAccessor level,
            BlockPos pos
    ) {

        level.playSound(
                player,
                pos,
                SoundEvents.BUCKET_EMPTY_FISH,
                SoundSource.NEUTRAL,
                1.0F,
                1.0F
        );
    }
}