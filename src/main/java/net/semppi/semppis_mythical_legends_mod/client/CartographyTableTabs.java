package net.semppi.semppis_mythical_legends_mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;
import net.semppi.semppis_mythical_legends_mod.item.ModItems;

@Mod.EventBusSubscriber(modid = SemppisMythicalLegendsMod.MOD_ID, value = Dist.CLIENT)
public final class CartographyTableTabs {
    private static final ResourceLocation PANEL = new ResourceLocation(
            SemppisMythicalLegendsMod.MOD_ID, "textures/gui/sml_map_table_menu_start.png");
    private static final ResourceLocation VANILLA_PANEL =
            new ResourceLocation("minecraft", "textures/gui/container/cartography_table.png");
    private static final ResourceLocation TABLE_ON = tab("selected_1");
    private static final ResourceLocation TABLE_OFF = tab("unselected_1");
    private static final ResourceLocation STAMP_ON = tab("selected_2");
    private static final ResourceLocation STAMP_OFF = tab("unselected_2");
    private static final int WIDTH = 26;
    private static final int HEIGHT = 32;
    private static final int ABOVE_PANEL = 28;
    private static final int STAMP_X = WIDTH + 1;

    private CartographyTableTabs() {}

    private static ResourceLocation tab(String name) {
        return new ResourceLocation("minecraft", "container/creative_inventory/tab_top_" + name);
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof CartographyTableScreen table
                && table.getClass() == CartographyTableScreen.class) {
            var player = Minecraft.getInstance().player;
            if (player != null) {
                event.setNewScreen(new TabbedScreen(table, player.getInventory()));
            }
        }
    }

    // Keep the original synchronized menu open for the entire visit.
    private static final class TabbedScreen extends CartographyTableScreen {
        private final Inventory inventory;
        private boolean stamping;
        private boolean hasPanel;
        private int tabButton = -1;

        TabbedScreen(CartographyTableScreen table, Inventory inventory) {
            super(table.getMenu(), inventory, table.getTitle());
            this.inventory = inventory;
        }

        @Override
        protected void init() {
            super.init();
            hasPanel = minecraft.getResourceManager().getResource(PANEL).isPresent();
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
            if (!stamping) {
                super.renderBg(graphics, partialTick, mouseX, mouseY);
            } else if (hasPanel) {
                graphics.blit(PANEL, leftPos, topPos, 0, 0, 176, 166, 176, 166);
            } else {
                // Preserve the vanilla frame and inventory if the custom texture is missing.
                graphics.blit(VANILLA_PANEL, leftPos, topPos, 0, 0, 176, 166);
                graphics.fill(leftPos + 4, topPos + 4, leftPos + 172, topPos + 82, 0xFFC6C6C6);
            }

            int y = topPos - ABOVE_PANEL;
            int stampX = leftPos + STAMP_X;
            graphics.blitSprite(stamping ? STAMP_ON : TABLE_ON,
                    stamping ? stampX : leftPos, y, WIDTH, HEIGHT);
            graphics.blitSprite(stamping ? TABLE_OFF : STAMP_OFF, WIDTH, HEIGHT, 0, 0,
                    stamping ? leftPos : stampX, y, WIDTH, ABOVE_PANEL);
            graphics.renderItem(Items.CARTOGRAPHY_TABLE.getDefaultInstance(), leftPos + 5, y + 8);
            graphics.renderItem(ModItems.STAMP.get().getDefaultInstance(), stampX + 5, y + 8);
        }

        @Override
        protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
            if (!stamping) {
                super.renderLabels(graphics, mouseX, mouseY);
            }
        }

        @Override
        protected void renderSlot(GuiGraphics graphics, Slot slot) {
            if (!stamping || slot.container == inventory) {
                super.renderSlot(graphics, slot);
            }
        }

        @Override
        protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
            // The first player slot starts at local Y 84 on both panels.
            return (!stamping || y >= 84) && super.isHovering(x, y, width, height, mouseX, mouseY);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            double x = mouseX - leftPos;
            double y = mouseY - topPos;
            boolean table = x >= 0 && x < WIDTH;
            boolean stamp = x >= STAMP_X && x < STAMP_X + WIDTH;
            if (y >= -ABOVE_PANEL && y < 0 && (table || stamp)) {
                // Consume tab clicks before vanilla treats them as outside drops.
                tabButton = button;
                if (button == 0) {
                    stamping = stamp;
                    hoveredSlot = null;
                }
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (button == tabButton) {
                tabButton = -1;
                return true;
            }
            return super.mouseReleased(mouseX, mouseY, button);
        }

        @Override
        protected void slotClicked(Slot slot, int slotId, int button, ClickType type) {
            // These bulk actions can reach hidden table slots even from a player slot.
            if (stamping && ((slot != null && slot.container != inventory)
                    || type == ClickType.QUICK_MOVE || type == ClickType.PICKUP_ALL)) {
                return;
            }
            super.slotClicked(slot, slotId, button, type);
        }
    }
}
