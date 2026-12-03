package net.semppi.semppis_mythical_legends_mod.item.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

public class BabyTurtleBucketItem extends BucketItem {

    public static final String STORED_MOB_TAG =
            "StoredBabyTurtle";

    public BabyTurtleBucketItem(
            Properties properties
    ) {
        super(
                () -> Fluids.WATER,
                properties
        );
    }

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

        Turtle turtle =
                EntityType.TURTLE.create(
                        serverLevel
                );

        if (turtle == null) {
            return;
        }

        if (stack.hasTag()
                && stack.getTag().contains(STORED_MOB_TAG)) {

            CompoundTag turtleData =
                    stack.getTag()
                            .getCompound(
                                    STORED_MOB_TAG
                            )
                            .copy();

            turtle.load(
                    turtleData
            );
        }

        /*
         * This bucket is specifically a BABY turtle
         * bucket, so enforce baby status even if its
         * stored data was somehow damaged.
         */
        turtle.setBaby(
                true
        );

        turtle.moveTo(
                pos.getX() + 0.5D,
                pos.getY(),
                pos.getZ() + 0.5D,
                0.0F,
                0.0F
        );

        turtle.setDeltaMovement(
                0.0D,
                0.0D,
                0.0D
        );

        serverLevel.addFreshEntity(
                turtle
        );
    }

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