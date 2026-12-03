package net.semppi.semppis_mythical_legends_mod.datagen;

import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.semppi.semppis_mythical_legends_mod.loot.AddCreatureDropModifier;
import net.minecraftforge.common.data.GlobalLootModifierProvider;
import net.minecraftforge.common.loot.LootTableIdCondition;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;
import net.semppi.semppis_mythical_legends_mod.item.ModItems;
import net.semppi.semppis_mythical_legends_mod.loot.AddItemModifier;
import net.semppi.semppis_mythical_legends_mod.loot.AddMultipleItemsModifier;

public class ModGlobalLootModifiersProvider extends GlobalLootModifierProvider {
    public ModGlobalLootModifiersProvider(PackOutput output) {
        super(output, SemppisMythicalLegendsMod.MOD_ID);
    }

    @Override
    protected void start() {
        add("edible_leaf_from_oak_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.OAK_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.EDIBLE_LEAF.get()));

        add("edible_leaf_from_dark_oak_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.DARK_OAK_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.EDIBLE_LEAF.get()));

        add("spruce_tips_from_spruce_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.SPRUCE_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.SPRUCE_TIPS.get()));

        add("edible_leaf_from_birch_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.BIRCH_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.EDIBLE_LEAF.get()));

        add("edible_leaf_from_jungle_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.JUNGLE_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.EDIBLE_LEAF.get()));

        add("edible_leaf_from_acacia_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.ACACIA_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.07f).build()}, ModItems.EDIBLE_LEAF.get()));

        add("edible_leaf_from_mangrove_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.MANGROVE_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.07f).build()}, ModItems.EDIBLE_LEAF.get()));

        add("edible_leaf_from_cherry_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.CHERRY_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.07f).build()}, ModItems.EDIBLE_LEAF.get()));

        add("tropical_leaf_from_jungle_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.JUNGLE_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.TROPICAL_LEAF.get()));

        add("tropical_leaf_from_acacia_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.ACACIA_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.TROPICAL_LEAF.get()));

        add("tropical_leaf_from_mangrove_leaves", new AddItemModifier(new LootItemCondition[] {
                LootItemBlockStatePropertyCondition.hasBlockStateProperties(Blocks.MANGROVE_LEAVES).build(),
                LootItemRandomChanceCondition.randomChance(0.11f).build()}, ModItems.TROPICAL_LEAF.get()));

        add("ghastly_teeth_from_ghast", new AddItemModifier(
                new LootItemCondition[] {
                        new LootTableIdCondition.Builder(new ResourceLocation("minecraft", "entities/ghast")).build(),
                        LootItemRandomChanceCondition.randomChance(0.7f).build()
                },
                ModItems.GHASTLY_TEETH.get()
        ));

        add("amphibian_meat_from_axolotl", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/axolotl")).build()},
                ModItems.RAW_AMPHIBIAN_PIECE.get(), ModItems.COOKED_AMPHIBIAN_PIECE.get(), 0, 2, 0.85F)
        );

        add("bushmeat_from_bat", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/bat")).build()},
                ModItems.RAW_BUSHMEAT_PIECE.get(), ModItems.COOKED_BUSHMEAT_PIECE.get(), 0, 1, 0.65F)
        );

        add("scuttle_meat_from_bee", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/bee")).build()},
                ModItems.RAW_SCUTTLE_PIECE.get(), ModItems.COOKED_SCUTTLE_PIECE.get(), 0, 1, 0.85F)
        );

        add("ungulate_meat_from_camel", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/camel")).build()},
                ModItems.RAW_UNGULATE_MEAT.get(), ModItems.COOKED_UNGULATE_MEAT.get(), 1, 3, 1.0F)
        );

        add("bushmeat_from_cat", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/cat")).build()},
                ModItems.RAW_BUSHMEAT_PIECE.get(), ModItems.COOKED_BUSHMEAT_PIECE.get(), 1, 2, 1.0F)
        );

        add("scuttle_meat_from_cave_spider", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/cave_spider")).build()},
                ModItems.RAW_SCUTTLE_PIECE.get(), ModItems.COOKED_SCUTTLE_PIECE.get(), 0, 1, 0.2F)
        );

        add("aquatic_meat_from_dolphin", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/dolphin")).build()},
                ModItems.RAW_AQUATIC_MEAT.get(), ModItems.COOKED_AQUATIC_MEAT.get(), 0, 2, 1.0F)
        );

        add("ungulate_meat_from_donkey", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/donkey")).build()},
                ModItems.RAW_UNGULATE_MEAT.get(), ModItems.COOKED_UNGULATE_MEAT.get(), 1, 3, 1.0F)
        );

        add("fish_meat_from_elder_guardian", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/elder_guardian")).build()},
                ModItems.RAW_FISH_CHUNK.get(), ModItems.COOKED_FISH_CHUNK.get(), 3, 11, 1.0F)
        );

        add("draconic_flesh_from_ender_dragon", new AddMultipleItemsModifier(
                        new LootItemCondition[] {new LootTableIdCondition.Builder(
                                new ResourceLocation("minecraft", "entities/ender_dragon")).build()},
                        ModItems.DRACONIC_FLESH.get(), 6, 14)
        );

        add("aberrant_flesh_from_enderman", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/enderman")).build()},
                ModItems.ABERRANT_FLESH.get(), ModItems.COOKED_ABERRANT_MEAT.get(), 0, 2, 0.15F)
        );

        add("scuttle_meat_from_endermite", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/endermite")).build()},
                ModItems.RAW_SCUTTLE_PIECE.get(), ModItems.COOKED_SCUTTLE_PIECE.get(), 0, 1, 0.85F)
        );

        add("humanoid_flesh_from_evoker", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/evoker")).build()},
                ModItems.HUMANOID_FLESH.get(), ModItems.HUMANOID_STEAK.get(), 0, 1, 0.35F)
        );

        add("bushmeat_from_fox", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/fox")).build()},
                ModItems.RAW_BUSHMEAT.get(), ModItems.COOKED_BUSHMEAT.get(), 0, 1, 1.0F)
        );

        add("amphibian_meat_from_frog", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/frog")).build()},
                ModItems.RAW_AMPHIBIAN_MEAT.get(), ModItems.COOKED_AMPHIBIAN_MEAT.get(), 0, 1, 1.0F)
        );

        add("fiend_flesh_from_ghast", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/ghast")).build()},
                ModItems.FIEND_FLESH.get(), ModItems.COOKED_FIEND_MEAT.get(), 0, 3, 0.5F)
        );

        add("mollusc_meat_from_glow_squid", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/glow_squid")).build()},
                ModItems.RAW_MOLLUSC_MEAT.get(), ModItems.COOKED_MOLLUSC_MEAT.get(), 0, 2, 0.65F)
        );

        add("mutton_from_goat", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/goat")).build()},
                (Items.MUTTON), (Items.COOKED_MUTTON), 1, 2, 1.0F)
        );

        add("fish_meat_from_guardian", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/guardian")).build()},
                ModItems.RAW_FISH_MEAT.get(), ModItems.COOKED_FISH_MEAT.get(), 1, 2, 0.55F)
        );

        add("ungulate_meat_from_horse", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/horse")).build()},
                ModItems.RAW_UNGULATE_MEAT.get(), ModItems.COOKED_UNGULATE_MEAT.get(), 1, 3, 1.0F)
        );

        add("ungulate_meat_from_llama", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/llama")).build()},
                ModItems.RAW_UNGULATE_MEAT.get(), ModItems.COOKED_UNGULATE_MEAT.get(), 1, 2, 1.0F)
        );

        add("ungulate_meat_from_mule", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/mule")).build()},
                ModItems.RAW_UNGULATE_MEAT.get(), ModItems.COOKED_UNGULATE_MEAT.get(), 1, 3, 1.0F)
        );

        add("bushmeat_from_ocelot", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/ocelot")).build()},
                ModItems.RAW_BUSHMEAT.get(), ModItems.COOKED_BUSHMEAT.get(), 0, 2, 1.0F)
        );

        add("bushmeat_from_panda", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/panda")).build()},
                ModItems.RAW_BUSHMEAT.get(), ModItems.COOKED_BUSHMEAT.get(), 1, 3, 0.65F)
        );

        add("avian_meat_from_parrot", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/parrot")).build()},
                ModItems.RAW_AVIAN_PIECE.get(), ModItems.COOKED_AVIAN_PIECE.get(), 0, 1, 1.0F)
        );

        add("aberrant_flesh_from_phantom", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/phantom")).build()},
                ModItems.ABERRANT_FLESH_PIECE.get(), ModItems.COOKED_ABERRANT_PIECE.get(), 0, 2, 0.45F)
        );

        add("humanoid_flesh_from_piglin", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/piglin")).build()},
                ModItems.HUMANOID_FLESH_PIECE.get(), ModItems.HUMANOID_STEAK_PIECE.get(), 0, 3, 0.2F)
        );

        add("humanoid_flesh_from_piglin_brute", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/piglin_brute")).build()},
                ModItems.HUMANOID_FLESH_PIECE.get(), ModItems.HUMANOID_STEAK_PIECE.get(), 0, 3, 0.4F)
        );

        add("humanoid_flesh_from_pillager", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/pillager")).build()},
                ModItems.HUMANOID_FLESH.get(), ModItems.HUMANOID_STEAK.get(), 0, 1, 0.35F)
        );

        add("bushmeat_from_polar_bear", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/polar_bear")).build()},
                ModItems.RAW_BUSHMEAT.get(), ModItems.COOKED_BUSHMEAT.get(), 1, 3, 0.85F)
        );

        add("beast_meat_from_ravager", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/ravager")).build()},
                ModItems.RAW_BEAST_MEAT.get(), ModItems.COOKED_BEAST_MEAT.get(), 1, 4, 0.65F)
        );

        add("aberrant_flesh_from_shulker", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/shulker")).build()},
                ModItems.ABERRANT_FLESH_PIECE.get(), ModItems.COOKED_ABERRANT_PIECE.get(), 0, 1, 0.45F)
        );

        add("scuttle_meat_from_silverfish", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/silverfish")).build()},
                ModItems.RAW_SCUTTLE_PIECE.get(), ModItems.COOKED_SCUTTLE_PIECE.get(), 0, 1, 0.85F)
        );

        add("reptilian_meat_from_sniffer", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/sniffer")).build()},
                ModItems.RAW_REPTILIAN_MEAT.get(), ModItems.COOKED_REPTILIAN_MEAT.get(), 1, 3, 1.0F)
        );

        add("scuttle_meat_from_spider", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/spider")).build()},
                ModItems.RAW_SCUTTLE_PIECE.get(), ModItems.COOKED_SCUTTLE_PIECE.get(), 0, 2, 0.2F)
        );

        add("mollusc_meat_from_squid", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                                Builder(new ResourceLocation("minecraft", "entities/squid")).build()},
                ModItems.RAW_MOLLUSC_MEAT.get(), ModItems.COOKED_MOLLUSC_MEAT.get(), 0, 2, 0.65F)
        );

        add("fiend_flesh_from_strider", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/strider")).build()},
                ModItems.FIEND_FLESH_PIECE.get(), ModItems.COOKED_FIEND_PIECE.get(), 1, 3, 1.0F)
        );

        add("amphibian_meat_from_tadpole", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/tadpole")).build()},
                ModItems.RAW_AMPHIBIAN_PIECE.get(), ModItems.COOKED_AMPHIBIAN_PIECE.get(), 0, 1, 0.65F)
        );

        add("ungulate_meat_from_trader_llama", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/trader_llama")).build()},
                ModItems.RAW_UNGULATE_MEAT.get(), ModItems.COOKED_UNGULATE_MEAT.get(), 1, 2, 1.0F)
        );

        add("reptilian_meat_from_turtle", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/turtle")).build()},
                ModItems.RAW_REPTILIAN_MEAT.get(), ModItems.COOKED_REPTILIAN_MEAT.get(), 1, 2, 1.0F)
        );

        add("humanoid_flesh_from_villager", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/villager")).build()},
                ModItems.HUMANOID_FLESH.get(), ModItems.HUMANOID_STEAK.get(), 1, 2, 0.45F)
        );

        add("humanoid_flesh_from_vindicator", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/vindicator")).build()},
                ModItems.HUMANOID_FLESH.get(), ModItems.HUMANOID_STEAK.get(), 0, 1, 0.35F)
        );

        add("humanoid_flesh_from_wandering_trader", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/wandering_trader")).build()},
                ModItems.HUMANOID_FLESH.get(), ModItems.HUMANOID_STEAK.get(), 1, 2, 0.45F)
        );

        add("aberrant_flesh_from_warden", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/warden")).build()},
                ModItems.ABERRANT_FLESH.get(), ModItems.COOKED_ABERRANT_MEAT.get(), 0, 3, 0.75F)
        );

        add("humanoid_flesh_from_witch", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/witch")).build()},
                ModItems.HUMANOID_FLESH.get(), ModItems.HUMANOID_STEAK.get(), 0, 1, 0.35F)
        );

        add("bushmeat_from_wolf", new AddCreatureDropModifier(
                new LootItemCondition[] {new LootTableIdCondition.
                        Builder(new ResourceLocation("minecraft", "entities/wolf")).build()},
                ModItems.RAW_BUSHMEAT.get(), ModItems.COOKED_BUSHMEAT.get(), 0, 2, 1.0F)
        );
    }
}