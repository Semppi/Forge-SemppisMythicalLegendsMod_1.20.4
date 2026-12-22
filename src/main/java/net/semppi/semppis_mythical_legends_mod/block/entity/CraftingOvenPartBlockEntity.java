package net.semppi.semppis_mythical_legends_mod.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.semppi.semppis_mythical_legends_mod.block.custom.CraftingOvenPartBlock;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CraftingOvenPartBlockEntity
        extends BlockEntity {

    public CraftingOvenPartBlockEntity(
            BlockPos pos,
            BlockState state
    ) {
        super(
                ModBlockEntities.CRAFTING_OVEN_PART_BLOCK_ENTITY.get(),
                pos,
                state
        );
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(
            @NotNull Capability<T> cap,
            @Nullable Direction side
    ) {
        /*
         * Only the UPPER helper forwards hopper access.
         *
         * The side helper should remain inert because
         * horizontal hoppers already access the real oven
         * directly and correctly feed the fuel slot.
         */
        if (cap == ForgeCapabilities.ITEM_HANDLER
                && this.level != null
                && this.getBlockState().getValue(
                CraftingOvenPartBlock.UPPER
        )) {

            /*
             * A hopper sitting above the visible oven accesses
             * the TOP face of this upper helper.
             *
             * Do not expose this proxy from its sides or bottom.
             */
            if (side != null
                    && side != Direction.UP) {

                return LazyOptional.empty();
            }

            BlockPos mainPos =
                    this.worldPosition.below();

            BlockEntity blockEntity =
                    this.level.getBlockEntity(
                            mainPos
                    );

            if (blockEntity
                    instanceof CraftingOvenBlockEntity oven) {

                /*
                 * Forward this request to the real oven's
                 * TOP handler.
                 *
                 * The real oven already validates:
                 *
                 * - smoking recipes only;
                 * - smoker input slot only.
                 */
                return oven.getCapability(
                        cap,
                        Direction.UP
                );
            }
        }

        return super.getCapability(
                cap,
                side
        );
    }
}