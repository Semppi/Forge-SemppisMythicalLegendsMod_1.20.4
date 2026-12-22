package net.semppi.semppis_mythical_legends_mod.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class SMLFieldGuideScreen extends Screen {

    private static final ResourceLocation MENU_TEXTURE =
            new ResourceLocation(
                    "semppis_mythical_legends_mod",
                    "textures/gui/field_guide/field_guide_menu.png"
            );

    // Original Paint.NET canvas dimensions.
    private static final int TEXTURE_WIDTH = 1920;
    private static final int TEXTURE_HEIGHT = 1080;

    // Darkness of the visible Minecraft world.
    // 0xB0 is approximately 69% opacity.
    private static final int BACKGROUND_DARKNESS = 0xB0000000;

    public SMLFieldGuideScreen() {
        super(Component.literal("SML Field Guide"));
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        /*
         * Darken the world behind the interface.
         *
         * The game world is still visible, but
         * inventory slots and item tooltips are gone
         * because this is now a separate Screen.
         */
        graphics.fill(
                0,
                0,
                this.width,
                this.height,
                BACKGROUND_DARKNESS
        );

        /*
         * Scale the PNG to fit inside the entire
         * available GUI area without distorting it.
         *
         * On unusual aspect ratios, the remaining
         * area retains the dark world background.
         */
        float scale = Math.min(
                (float) this.width / TEXTURE_WIDTH,
                (float) this.height / TEXTURE_HEIGHT
        );

        int drawWidth = Math.round(TEXTURE_WIDTH * scale);
        int drawHeight = Math.round(TEXTURE_HEIGHT * scale);

        int drawX = (this.width - drawWidth) / 2;
        int drawY = (this.height - drawHeight) / 2;

        graphics.blit(
                MENU_TEXTURE,
                drawX,
                drawY,
                drawWidth,
                drawHeight,
                0.0F,
                0.0F,
                TEXTURE_WIDTH,
                TEXTURE_HEIGHT,
                TEXTURE_WIDTH,
                TEXTURE_HEIGHT
        );
    }

    @Override
    public void renderBackground(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        // Background darkening is handled by our own render() method.
    }

    @Override
    public boolean isPauseScreen() {
        // Behaves like the normal survival inventory.
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}