package net.semppi.semppis_mythical_legends_mod.loot;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public class AddCreatureDropModifier extends LootModifier {

    public static final Supplier<Codec<AddCreatureDropModifier>> CODEC =
            Suppliers.memoize(
                    () -> RecordCodecBuilder.create(
                            instance ->
                                    codecStart(instance).and(
                                            instance.group(

                                                    ForgeRegistries.ITEMS
                                                            .getCodec()
                                                            .fieldOf("raw_item")
                                                            .forGetter(
                                                                    modifier ->
                                                                            modifier.rawItem
                                                            ),

                                                    ForgeRegistries.ITEMS
                                                            .getCodec()
                                                            .fieldOf("cooked_item")
                                                            .forGetter(
                                                                    modifier ->
                                                                            modifier.cookedItem
                                                            ),

                                                    Codec.INT
                                                            .fieldOf("min_count")
                                                            .forGetter(
                                                                    modifier ->
                                                                            modifier.minCount
                                                            ),

                                                    Codec.INT
                                                            .fieldOf("max_count")
                                                            .forGetter(
                                                                    modifier ->
                                                                            modifier.maxCount
                                                            ),

                                                    Codec.FLOAT
                                                            .fieldOf("chance")
                                                            .forGetter(
                                                                    modifier ->
                                                                            modifier.chance
                                                            )

                                            )
                                    ).apply(
                                            instance,
                                            AddCreatureDropModifier::new
                                    )
                    )
            );

    private final Item rawItem;
    private final Item cookedItem;
    private final int minCount;
    private final int maxCount;
    private final float chance;

    public AddCreatureDropModifier(
            LootItemCondition[] conditions,
            Item rawItem,
            Item cookedItem,
            int minCount,
            int maxCount,
            float chance
    ) {
        super(conditions);

        this.rawItem = rawItem;
        this.cookedItem = cookedItem;
        this.minCount = minCount;
        this.maxCount = maxCount;
        this.chance = chance;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(
            ObjectArrayList<ItemStack> generatedLoot,
            LootContext context
    ) {

        /*
         * Roll the creature-drop chance.
         */
        if (context.getRandom().nextFloat()
                >= this.chance) {

            return generatedLoot;
        }

        int count =
                context.getRandom()
                        .nextInt(
                                this.maxCount
                                        - this.minCount
                                        + 1
                        )
                        + this.minCount;

        if (count <= 0) {
            return generatedLoot;
        }

        /*
         * Find the entity whose loot table is being used.
         */
        Entity entity =
                context.getParamOrNull(
                        LootContextParams.THIS_ENTITY
                );

        /*
         * Burning mobs drop the cooked variant.
         */
        Item itemToDrop =
                entity != null
                        && entity.isOnFire()
                        ? this.cookedItem
                        : this.rawItem;

        generatedLoot.add(
                new ItemStack(
                        itemToDrop,
                        count
                )
        );

        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}