package net.semppi.semppis_mythical_legends_mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ContainerScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;
import net.semppi.semppis_mythical_legends_mod.item.ModItems;

@Mod.EventBusSubscriber(modid = SemppisMythicalLegendsMod.MOD_ID, value = Dist.CLIENT)
public final class CartographyTableTabs {
    private static final ResourceLocation TABLE_TAB =
            new ResourceLocation("minecraft", "container/creative_inventory/tab_top_selected_1");
    private static final ResourceLocation STAMP_TAB =
            new ResourceLocation("minecraft", "container/creative_inventory/tab_top_unselected_2");
    private static final int TAB_WIDTH = 26;
    private static final int TAB_HEIGHT = 32;
    private static final int ABOVE_PANEL = 28;

    private CartographyTableTabs() {}

    @SubscribeEvent
    public static void renderTabs(ContainerScreenEvent.Render.Background event) {
        if (!(event.getContainerScreen() instanceof CartographyTableScreen screen)) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop() - ABOVE_PANEL;
        int stampLeft = left + TAB_WIDTH + 1;

        // Only the selected tab overlaps the panel's top border.
        graphics.blitSprite(TABLE_TAB, left, top, TAB_WIDTH, TAB_HEIGHT);
        graphics.blitSprite(STAMP_TAB, TAB_WIDTH, TAB_HEIGHT, 0, 0,
                stampLeft, top, TAB_WIDTH, ABOVE_PANEL);

        graphics.renderItem(Items.CARTOGRAPHY_TABLE.getDefaultInstance(), left + 5, top + 8);
        graphics.renderItem(ModItems.STAMP.get().getDefaultInstance(), stampLeft + 5, top + 8);
    }
}
