package net.semppi.semppis_mythical_legends_mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.MapItem;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.semppi.semppis_mythical_legends_mod.network.PersonalMapRequest;
import net.semppi.semppis_mythical_legends_mod.network.SMLNetwork;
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
    private static final ResourceLocation START = new ResourceLocation(
            SemppisMythicalLegendsMod.MOD_ID, "textures/gui/sml_map_table_menu_start.png");
    private static final ResourceLocation EDIT = new ResourceLocation(
            SemppisMythicalLegendsMod.MOD_ID, "textures/gui/sml_map_table_menu_edit.png");
    private static final ResourceLocation EDIT_PARCHMENT =
            new ResourceLocation("minecraft", "container/cartography_table/map_background");
    private static final int PAPER_SIZE = 66;
    private static final int PAPER_X = (176 - PAPER_SIZE) / 2;
    private static final int PAPER_Y = 14;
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

    private static int span;

    private CartographyTableTabs() {}

    public static int mapSpan() {
        return span;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        span = 0;
    }

    public static void receive(PersonalMapRequest.Status status) {
        span = status.span();
        if (Minecraft.getInstance().screen instanceof TabbedScreen screen
                && status.container() == screen.getMenu().containerId) {
            screen.validId = status.validId();
            screen.updateButton();
        }
    }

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
        private boolean hasStart;
        private boolean hasEdit;
        private Button apply;
        private int checkedId = -1;
        private int validId = -1;
        private int tabButton = -1;

        TabbedScreen(CartographyTableScreen table, Inventory inventory) {
            super(table.getMenu(), inventory, table.getTitle());
            this.inventory = inventory;
        }

        @Override
        protected void init() {
            super.init();
            var resources = minecraft.getResourceManager();
            hasStart = resources.getResource(START).isPresent();
            hasEdit = resources.getResource(EDIT).isPresent();
            apply = addRenderableWidget(Button.builder(Component.literal("Apply"), button -> {
                if (starting() && validId >= 0 && validId == inputId()) {
                    SMLNetwork.checkMap(menu.containerId, validId, true);
                    validId = -1;
                    updateButton();
                }
            }).bounds(leftPos + 103, topPos + 47, 42, 18).build());
            updateButton();
        }

        private boolean starting() {
            return stamping && span == 0;
        }

        private int inputId() {
            var stack = menu.getSlot(0).getItem();
            Integer id = stack.is(Items.FILLED_MAP) ? MapItem.getMapId(stack) : null;
            return id == null ? -1 : id;
        }

        private void updateButton() {
            apply.active = apply.visible = starting() && validId >= 0 && validId == inputId()
                    && menu.getCarried().isEmpty();
        }

        @Override
        protected void containerTick() {
            super.containerTick();
            int id = starting() ? inputId() : -1;
            if (id != checkedId) {
                checkedId = id;
                validId = -1;
                if (id >= 0) SMLNetwork.checkMap(menu.containerId, id, false);
            }
            updateButton();
        }

        @Override
        protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
            if (!stamping) {
                super.renderBg(graphics, partialTick, mouseX, mouseY);
            } else if (starting() ? hasStart : hasEdit) {
                graphics.blit(starting() ? START : EDIT, leftPos, topPos, 0, 0, 176, 166, 176, 166);
            } else {
                // Preserve the vanilla frame and inventory if the custom texture is missing.
                graphics.blit(VANILLA_PANEL, leftPos, topPos, 0, 0, 176, 166);
                graphics.fill(leftPos + 4, topPos + 4, leftPos + 172, topPos + 82, 0xFFC6C6C6);
            }

            if (starting()) {
                if (!hasStart) {
                    graphics.blit(VANILLA_PANEL, leftPos + 79, topPos + 47, 7, 83, 18, 18);
                }
                var stack = menu.getSlot(0).getItem();
                graphics.renderItem(stack, leftPos + 80, topPos + 48);
                graphics.renderItemDecorations(font, stack, leftPos + 80, topPos + 48);
            } else if (stamping) {
                graphics.blitSprite(EDIT_PARCHMENT, leftPos + PAPER_X, topPos + PAPER_Y,
                        PAPER_SIZE, PAPER_SIZE);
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
            if (stamping && !starting()) {
                // Keep the inventory label in the left margin, including longer translations.
                graphics.drawString(font, getTitle(), titleLabelX, titleLabelY, 0x404040, false);
                int labelX = 5;
                int available = PAPER_X - labelX - 1;
                float scale = Math.min(1.0F, (float) available / Math.max(1, font.width(playerInventoryTitle)));
                graphics.pose().pushPose();
                graphics.pose().translate(labelX, inventoryLabelY, 0);
                graphics.pose().scale(scale, scale, 1.0F);
                graphics.drawString(font, playerInventoryTitle, 0, 0, 0x404040, false);
                graphics.pose().popPose();
                return;
            }
            super.renderLabels(graphics, mouseX, mouseY);
            if (starting()) {
                centered(graphics, "Place a filled map here", 22);
                centered(graphics, "to start your personal map.", 33);
            }
        }

        private void centered(GuiGraphics graphics, String line, int y) {
            graphics.drawString(font, line, (176 - font.width(line)) / 2, y, 0x404040, false);
        }

        private boolean inMapSlot(double x, double y) {
            return starting() && x >= 79 && x < 97 && y >= 47 && y < 65;
        }

        @Override
        protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
            super.renderTooltip(graphics, mouseX, mouseY);
            if (inMapSlot(mouseX - leftPos, mouseY - topPos) && menu.getCarried().isEmpty()
                    && menu.getSlot(0).hasItem()) {
                graphics.renderTooltip(font, menu.getSlot(0).getItem(), mouseX, mouseY);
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
            // Present vanilla's synchronized filled-map input at the artwork's center.
            if (inMapSlot(x, y)) {
                tabButton = button;
                if ((button == 0 || button == 1) && (menu.getCarried().isEmpty()
                        || menu.getCarried().is(Items.FILLED_MAP))) {
                    super.slotClicked(menu.getSlot(0), 0, button, ClickType.PICKUP);
                    updateButton();
                }
                return true;
            }
            boolean table = x >= 0 && x < WIDTH;
            boolean stamp = x >= STAMP_X && x < STAMP_X + WIDTH;
            if (y >= -ABOVE_PANEL && y < 0 && (table || stamp)) {
                // Consume tab clicks before vanilla treats them as outside drops.
                tabButton = button;
                if (button == 0) {
                    stamping = stamp;
                    updateButton();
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
