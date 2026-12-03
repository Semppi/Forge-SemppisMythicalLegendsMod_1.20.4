package net.semppi.semppis_mythical_legends_mod.event;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;
import net.semppi.semppis_mythical_legends_mod.item.ModItems;
import net.semppi.semppis_mythical_legends_mod.item.custom.BabyTurtleBucketItem;
import net.semppi.semppis_mythical_legends_mod.item.custom.FrogBucketItem;

@Mod.EventBusSubscriber(
        modid = SemppisMythicalLegendsMod.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class VanillaMobBucketHandler {

    @SubscribeEvent
    public static void onEntityInteract(
            PlayerInteractEvent.EntityInteract event
    ) {

        Player player =
                event.getEntity();

        ItemStack heldStack =
                event.getItemStack();

        /*
         * Only a WATER BUCKET may capture these mobs.
         */
        if (!heldStack.is(
                Items.WATER_BUCKET
        )) {
            return;
        }

        Entity target =
                event.getTarget();

        /*
         * ------------------------------------------------
         * FROG
         * ------------------------------------------------
         */
        if (target instanceof Frog frog) {

            /*
             * Tell both sides that this interaction
             * succeeded so vanilla does not continue
             * processing another interaction.
             */
            event.setCanceled(true);

            event.setCancellationResult(
                    InteractionResult.sidedSuccess(
                            event.getLevel().isClientSide
                    )
            );

            /*
             * Only the SERVER actually changes the
             * entity and inventory.
             */
            if (event.getLevel().isClientSide) {
                return;
            }

            ItemStack frogBucket =
                    new ItemStack(
                            ModItems.FROG_BUCKET.get()
                    );

            if (frog.hasCustomName()) {
                frogBucket.setHoverName(
                        frog.getCustomName()
                );
            }

            CompoundTag frogData =
                    new CompoundTag();

            frog.saveWithoutId(
                    frogData
            );

            cleanStoredEntityData(
                    frogData
            );

            frogBucket.getOrCreateTag()
                    .put(
                            FrogBucketItem.STORED_MOB_TAG,
                            frogData
                    );

            /*
             * Turn the water bucket into our filled
             * Frog Bucket.
             *
             * ItemUtils handles survival/creative
             * inventory behavior in the normal
             * Minecraft container-item style.
             */
            player.setItemInHand(
                    event.getHand(),
                    ItemUtils.createFilledResult(
                            heldStack,
                            player,
                            frogBucket
                    )
            );

            event.getLevel().playSound(
                    null,
                    frog.blockPosition(),
                    SoundEvents.BUCKET_FILL_FISH,
                    SoundSource.NEUTRAL,
                    1.0F,
                    1.0F
            );

            frog.discard();

            return;
        }

        /*
         * ------------------------------------------------
         * BABY TURTLE
         * ------------------------------------------------
         */
        if (target instanceof Turtle turtle) {

            /*
             * Adult turtles cannot be bucketed.
             */
            if (!turtle.isBaby()) {
                return;
            }

            event.setCanceled(true);

            event.setCancellationResult(
                    InteractionResult.sidedSuccess(
                            event.getLevel().isClientSide
                    )
            );

            if (event.getLevel().isClientSide) {
                return;
            }

            ItemStack turtleBucket =
                    new ItemStack(
                            ModItems.BABY_TURTLE_BUCKET.get()
                    );

            if (turtle.hasCustomName()) {
                turtleBucket.setHoverName(
                        turtle.getCustomName()
                );
            }

            CompoundTag turtleData =
                    new CompoundTag();

            turtle.saveWithoutId(
                    turtleData
            );

            cleanStoredEntityData(
                    turtleData

            );

            turtleBucket.getOrCreateTag()
                    .put(
                            BabyTurtleBucketItem.STORED_MOB_TAG,
                            turtleData
                    );

            player.setItemInHand(
                    event.getHand(),
                    ItemUtils.createFilledResult(
                            heldStack,
                            player,
                            turtleBucket
                    )
            );

            event.getLevel().playSound(
                    null,
                    turtle.blockPosition(),
                    SoundEvents.BUCKET_FILL_FISH,
                    SoundSource.NEUTRAL,
                    1.0F,
                    1.0F
            );

            turtle.discard();
        }
    }

    /*
     * saveWithoutId() stores a large amount of the
     * mob's state.
     *
     * We WANT things such as:
     *
     * - frog variant
     * - turtle age
     * - health
     * - custom name
     *
     * But we do NOT want its old world position or
     * movement to come back when the bucket is emptied.
     */
    private static void cleanStoredEntityData(
            CompoundTag tag
    ) {

        tag.remove("Pos");
        tag.remove("Motion");
        tag.remove("Rotation");
        tag.remove("UUID");
        tag.remove("Passengers");
        tag.remove("Leash");
        tag.remove("Fire");
    }
}