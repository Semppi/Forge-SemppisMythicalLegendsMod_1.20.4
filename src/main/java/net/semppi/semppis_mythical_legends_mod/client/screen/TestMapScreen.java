package net.semppi.semppis_mythical_legends_mod.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.semppi.semppis_mythical_legends_mod.client.CartographyTableTabs;
import net.semppi.semppis_mythical_legends_mod.client.ModKeyMappings;
import net.semppi.semppis_mythical_legends_mod.client.map.BiomeMapColorResolver;
import net.semppi.semppis_mythical_legends_mod.client.map.ClientMapSnapshotState;
import net.semppi.semppis_mythical_legends_mod.network.MapSnapshotPayload;
import net.semppi.semppis_mythical_legends_mod.network.MapRegionCode;
import net.semppi.semppis_mythical_legends_mod.network.SMLNetwork;
import net.semppi.semppis_mythical_legends_mod.world.Continent;
import net.semppi.semppis_mythical_legends_mod.world.Ocean;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Early test-map screen with a fixed biome canvas and continental overlay.
 */
public final class TestMapScreen extends Screen {

    /** Texture resolution is independent of the imported map scale. */
    private static final int MAP_CANVAS_SIZE = 256;

    private static final int MAX_FRAME_DISPLAY_SIZE = 240;
    private static final int SCREEN_MARGIN = 12;
    private static final int FRAME_INSET = 10;
    private static final int SIDE_PANEL_GAP = 8;
    private static final int MAX_SIDE_PANEL_WIDTH = 88;
    private static final int MIN_SIDE_PANEL_WIDTH = 28;
    private static final int SIDE_PANEL_BORDER = 2;
    private static final int PANEL_BUTTON_MARGIN = 5;
    private static final int PANEL_BUTTON_HEIGHT = 18;
    private static final int MIN_BUTTON_PANEL_WIDTH = 64;

    private static final int VANILLA_MAP_TEXTURE_SIZE = 128;

    private static final ResourceLocation EMPTY_MAP_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    "minecraft",
                    "textures/map/map_background.png"
            );

    private static final int MAP_BORDER_COLOR = 0xFF2B241A;
    private static final int MAP_SHADOW_COLOR = 0x66000000;
    private static final int MAP_FOREGROUND_WASH = 0x55FFF1C1;
    private static final int NO_PAPER = 0xFF30251D;
    private static final int BLANK_PAPER = 0xFFE2CFA2;

    private final MapCamera camera = new MapCamera();
    private boolean panning;
    private static final int BIOME_EDGE_COLOR = 0x2B2924;
    private static final int CONTINENT_STRIPE_SPACING = 6;
    private static final int CONTINENT_STRIPE_WIDTH = 2;
    private static final int CONTINENT_STRIPE_ALPHA = 112;

    private static final int[] LAND_OVERLAY_COLORS = {
            0xD29A43, // Africa
            0xE7EEF4, // Frozen Pole
            0x9A63C7, // Asia
            0x4C9B63, // Europe
            0xD75A4A, // North America
            0x43A89B, // South America
            0xD8B643  // Australia
    };

    private static final int[] OCEAN_OVERLAY_COLORS = {
            0xA8DDF0, // Arctic
            0x438FD0, // North Atlantic
            0x2C809C, // South Atlantic
            0x596FB6, // Indian
            0x5EA8E5, // North Pacific
            0x397F7C, // South Pacific
            0xC08AA4  // Southern
    };
    private static final int PANEL_BORDER_COLOR = 0xFF514532;
    private static final int PANEL_BACKGROUND_COLOR = 0xFFE3CC99;
    private static final int PANEL_INNER_EDGE_COLOR = 0xFFC2A978;
    private static final int PANEL_HIGHLIGHT_COLOR = 0xFFF0DCAD;
    private static final int MARKER_OUTLINE = 0xFF1B1B1B;
    private static final int MARKER_FILL = 0xFFF5F5F5;

    private MapSnapshotPayload displayedSnapshot;
    private ResourceLocation mapTextureLocation;
    private Button continentalToggleButton;
    private Button rawLayerButton;
    private Button attractedLayerButton;
    private Button finalLayerButton;
    private boolean mapTextureDirty = true;

    /** Remember the display preference while Minecraft remains open. */
    private static boolean continentalOverlayEnabled = true;
    private static DiagnosticLayer diagnosticLayer = DiagnosticLayer.FINAL;

    private enum DiagnosticLayer {
        RAW,
        ATTRACTED,
        FINAL
    }

    private static final Component TITLE =
            Component.translatable(
                    "screen.semppis_mythical_legends_mod.test_map"
            );

    public TestMapScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        super.init();
        panning = false;
        camera.size = 0;
        this.displayedSnapshot = null;
        this.continentalToggleButton = null;
        this.rawLayerButton = null;
        this.attractedLayerButton = null;
        this.finalLayerButton = null;
        this.mapTextureDirty = true;
        releaseMapTexture();
        ClientMapSnapshotState.clear();
        addMapControls();
        SMLNetwork.requestMapSnapshot();
    }

    private void addMapControls() {
        int availableSize = Math.min(this.width, this.height)
                - SCREEN_MARGIN * 2;
        int frameSize = Math.min(MAX_FRAME_DISPLAY_SIZE, availableSize);
        if (frameSize <= FRAME_INSET * 2) {
            return;
        }

        int frameLeft = (this.width - frameSize) / 2;
        int frameTop = (this.height - frameSize) / 2;
        int availablePerSide = frameLeft
                - SCREEN_MARGIN
                - SIDE_PANEL_GAP;
        int panelWidth = Math.min(MAX_SIDE_PANEL_WIDTH, availablePerSide);
        if (panelWidth < MIN_BUTTON_PANEL_WIDTH) {
            return;
        }

        int rightPanelRight = this.width - SCREEN_MARGIN;
        int rightPanelLeft = rightPanelRight - panelWidth;
        int buttonWidth = panelWidth - PANEL_BUTTON_MARGIN * 2;

        this.continentalToggleButton = addRenderableWidget(
                Button.builder(
                                continentalToggleLabel(),
                                button -> toggleContinentalOverlay(button)
                        )
                        .bounds(
                                rightPanelLeft + PANEL_BUTTON_MARGIN,
                                frameTop + PANEL_BUTTON_MARGIN,
                                buttonWidth,
                                PANEL_BUTTON_HEIGHT
                        )
                        .build()
        );

        int layerTop = frameTop + PANEL_BUTTON_MARGIN
                + PANEL_BUTTON_HEIGHT + PANEL_BUTTON_MARGIN;
        this.rawLayerButton = addLayerButton(
                DiagnosticLayer.RAW,
                rightPanelLeft + PANEL_BUTTON_MARGIN,
                layerTop,
                buttonWidth
        );
        this.attractedLayerButton = addLayerButton(
                DiagnosticLayer.ATTRACTED,
                rightPanelLeft + PANEL_BUTTON_MARGIN,
                layerTop + PANEL_BUTTON_HEIGHT + PANEL_BUTTON_MARGIN,
                buttonWidth
        );
        this.finalLayerButton = addLayerButton(
                DiagnosticLayer.FINAL,
                rightPanelLeft + PANEL_BUTTON_MARGIN,
                layerTop + (PANEL_BUTTON_HEIGHT + PANEL_BUTTON_MARGIN) * 2,
                buttonWidth
        );
        refreshLayerButtonLabels();
    }

    private Button addLayerButton(
            DiagnosticLayer layer,
            int left,
            int top,
            int width
    ) {
        return addRenderableWidget(
                Button.builder(
                                layerLabel(layer),
                                button -> selectDiagnosticLayer(layer)
                        )
                        .bounds(left, top, width, PANEL_BUTTON_HEIGHT)
                        .build()
        );
    }

    private void selectDiagnosticLayer(DiagnosticLayer layer) {
        if (diagnosticLayer == layer) {
            return;
        }
        diagnosticLayer = layer;
        refreshLayerButtonLabels();
        this.mapTextureDirty = true;
    }

    private void refreshLayerButtonLabels() {
        if (this.rawLayerButton != null) {
            this.rawLayerButton.setMessage(layerLabel(DiagnosticLayer.RAW));
        }
        if (this.attractedLayerButton != null) {
            this.attractedLayerButton.setMessage(
                    layerLabel(DiagnosticLayer.ATTRACTED)
            );
        }
        if (this.finalLayerButton != null) {
            this.finalLayerButton.setMessage(
                    layerLabel(DiagnosticLayer.FINAL)
            );
        }
    }

    private static Component layerLabel(DiagnosticLayer layer) {
        String name = switch (layer) {
            case RAW -> "raw";
            case ATTRACTED -> "attracted";
            case FINAL -> "final";
        };
        String state = diagnosticLayer == layer ? "on" : "off";
        return Component.translatable(
                "screen.semppis_mythical_legends_mod.map_layer."
                        + name + "." + state
        );
    }

    private void toggleContinentalOverlay(Button button) {
        continentalOverlayEnabled = !continentalOverlayEnabled;
        button.setMessage(continentalToggleLabel());
        this.mapTextureDirty = true;
    }

    private static Component continentalToggleLabel() {
        return Component.translatable(
                continentalOverlayEnabled
                        ? "screen.semppis_mythical_legends_mod.continents_on"
                        : "screen.semppis_mythical_legends_mod.continents_off"
        );
    }

    @Override
    public void render(
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        this.renderBackground(
                guiGraphics,
                mouseX,
                mouseY,
                partialTick
        );

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Screen rendering may add another darkened backdrop. Draw the map
        // furniture afterward so the parchment and panels remain bright.
        renderMap(guiGraphics);

        // The registered widget was underneath the foreground map pass. Draw
        // only this control again so it remains clickable and clearly visible.
        if (this.continentalToggleButton != null) {
            this.continentalToggleButton.render(
                    guiGraphics,
                    mouseX,
                    mouseY,
                    partialTick
            );
        }
        renderControl(this.rawLayerButton, guiGraphics, mouseX, mouseY,
                partialTick);
        renderControl(this.attractedLayerButton, guiGraphics, mouseX, mouseY,
                partialTick);
        renderControl(this.finalLayerButton, guiGraphics, mouseX, mouseY,
                partialTick);
    }

    private static void renderControl(
            Button button,
            GuiGraphics guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        if (button != null) {
            button.render(guiGraphics, mouseX, mouseY, partialTick);
        }
    }

    private void renderMap(GuiGraphics guiGraphics) {
        int availableSize = Math.min(this.width, this.height)
                - SCREEN_MARGIN * 2;
        int frameSize = Math.min(MAX_FRAME_DISPLAY_SIZE, availableSize);
        if (frameSize <= FRAME_INSET * 2) {
            return;
        }

        int frameLeft = (this.width - frameSize) / 2;
        int frameTop = (this.height - frameSize) / 2;
        int frameRight = frameLeft + frameSize;
        int frameBottom = frameTop + frameSize;

        renderSidePanels(
                guiGraphics,
                frameLeft,
                frameTop,
                frameRight,
                frameBottom
        );

        guiGraphics.fill(
                frameLeft + 3,
                frameTop + 3,
                frameRight + 3,
                frameBottom + 3,
                MAP_SHADOW_COLOR
        );
        guiGraphics.fill(
                frameLeft - 1,
                frameTop - 1,
                frameRight + 1,
                frameBottom + 1,
                MAP_BORDER_COLOR
        );

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(frameLeft, frameTop, 0.0F);
        float frameScale = (float) frameSize / VANILLA_MAP_TEXTURE_SIZE;
        guiGraphics.pose().scale(frameScale, frameScale, 1.0F);
        guiGraphics.blit(
                EMPTY_MAP_TEXTURE,
                0,
                0,
                0.0F,
                0.0F,
                VANILLA_MAP_TEXTURE_SIZE,
                VANILLA_MAP_TEXTURE_SIZE,
                VANILLA_MAP_TEXTURE_SIZE,
                VANILLA_MAP_TEXTURE_SIZE
        );
        guiGraphics.pose().popPose();

        // Vanilla's empty-map texture is deliberately muted. This light wash
        // keeps the test canvas readable over the darkened world backdrop.
        guiGraphics.fill(
                frameLeft,
                frameTop,
                frameRight,
                frameBottom,
                MAP_FOREGROUND_WASH
        );

        int mapLeft = frameLeft + FRAME_INSET;
        int mapTop = frameTop + FRAME_INSET;
        int mapRight = frameRight - FRAME_INSET;
        int mapBottom = frameBottom - FRAME_INSET;

        camera.left = mapLeft;
        camera.top = mapTop;
        camera.size = mapRight - mapLeft;
        refreshMapTexture();
        guiGraphics.enableScissor(mapLeft, mapTop, mapRight, mapBottom);
        try {
            guiGraphics.fill(mapLeft, mapTop, mapRight, mapBottom, NO_PAPER);
            renderBiomeLayer(guiGraphics);
            renderPlayerMarker(guiGraphics, mapLeft, mapTop, mapRight, mapBottom);
        } finally {
            guiGraphics.disableScissor();
        }
    }

    private void renderSidePanels(
            GuiGraphics guiGraphics,
            int frameLeft,
            int frameTop,
            int frameRight,
            int frameBottom
    ) {
        int availablePerSide = frameLeft
                - SCREEN_MARGIN
                - SIDE_PANEL_GAP;
        int panelWidth = Math.min(MAX_SIDE_PANEL_WIDTH, availablePerSide);
        if (panelWidth < MIN_SIDE_PANEL_WIDTH) {
            return;
        }

        // Anchor the trays outward. Any extra horizontal room becomes open
        // space around the centered map instead of unused screen-edge space.
        int leftPanelLeft = SCREEN_MARGIN;
        int leftPanelRight = leftPanelLeft + panelWidth;
        int rightPanelRight = this.width - SCREEN_MARGIN;
        int rightPanelLeft = rightPanelRight - panelWidth;

        renderSidePanel(
                guiGraphics,
                leftPanelLeft,
                frameTop,
                leftPanelRight,
                frameBottom
        );
        renderSidePanel(
                guiGraphics,
                rightPanelLeft,
                frameTop,
                rightPanelRight,
                frameBottom
        );
    }

    private static void renderSidePanel(
            GuiGraphics guiGraphics,
            int left,
            int top,
            int right,
            int bottom
    ) {
        guiGraphics.fill(
                left + 3,
                top + 3,
                right + 3,
                bottom + 3,
                MAP_SHADOW_COLOR
        );
        guiGraphics.fill(left, top, right, bottom, PANEL_BORDER_COLOR);
        guiGraphics.fill(
                left + SIDE_PANEL_BORDER,
                top + SIDE_PANEL_BORDER,
                right - SIDE_PANEL_BORDER,
                bottom - SIDE_PANEL_BORDER,
                PANEL_BACKGROUND_COLOR
        );

        // Empty inset treatment reserves a clear future control surface.
        guiGraphics.fill(
                left + SIDE_PANEL_BORDER,
                top + SIDE_PANEL_BORDER,
                right - SIDE_PANEL_BORDER,
                top + SIDE_PANEL_BORDER + 1,
                PANEL_HIGHLIGHT_COLOR
        );
        guiGraphics.fill(
                left + SIDE_PANEL_BORDER,
                top + SIDE_PANEL_BORDER,
                left + SIDE_PANEL_BORDER + 1,
                bottom - SIDE_PANEL_BORDER,
                PANEL_HIGHLIGHT_COLOR
        );
        guiGraphics.fill(
                left + SIDE_PANEL_BORDER,
                bottom - SIDE_PANEL_BORDER - 1,
                right - SIDE_PANEL_BORDER,
                bottom - SIDE_PANEL_BORDER,
                PANEL_INNER_EDGE_COLOR
        );
        guiGraphics.fill(
                right - SIDE_PANEL_BORDER - 1,
                top + SIDE_PANEL_BORDER,
                right - SIDE_PANEL_BORDER,
                bottom - SIDE_PANEL_BORDER,
                PANEL_INNER_EDGE_COLOR
        );
    }

    // Positions are fractions of the imported sheet, with (0,0) at its NW corner.
    private static final class MapCamera {
        int left, top, size;
        double centerX = 0.5, centerZ = 0.5;
        double zoom = 1.0;

        double sheetSize() {
            return size * 0.9 * zoom;
        }

        double screenX(double x) {
            return left + size * 0.5 + (x - centerX) * sheetSize();
        }

        double screenY(double z) {
            return top + size * 0.5 + (z - centerZ) * sheetSize();
        }

        boolean contains(double x, double y) {
            return x >= left && x < left + size && y >= top && y < top + size;
        }

        void zoomAt(double x, double y, double amount) {
            // Keep the same point on the sheet under the pointer.
            double oldSize = sheetSize();
            zoom = Mth.clamp(zoom * Math.pow(1.25, amount), 0.125, 8.0);
            double change = 1.0 / oldSize - 1.0 / sheetSize();
            centerX += (x - left - size * 0.5) * change;
            centerZ += (y - top - size * 0.5) * change;
        }

        void pan(double dx, double dy) {
            centerX -= dx / sheetSize();
            centerZ -= dy / sheetSize();
        }

        void reset() {
            centerX = centerZ = 0.5;
            zoom = 1.0;
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (camera.contains(x, y) && vertical != 0.0) {
            camera.zoomAt(x, y, vertical);
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (camera.contains(x, y) && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            panning = true;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (panning && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            camera.pan(dx, dy);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (panning && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            panning = false;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    private void renderBiomeLayer(GuiGraphics graphics) {
        if (displayedSnapshot == null) return;
        float scale = (float) (camera.sheetSize() / MAP_CANVAS_SIZE);
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(camera.screenX(0), camera.screenY(0), 0.0);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.fill(0, 0, MAP_CANVAS_SIZE, MAP_CANVAS_SIZE, BLANK_PAPER);
            if (mapTextureLocation != null) {
                graphics.blit(mapTextureLocation, 0, 0, 0.0F, 0.0F,
                        MAP_CANVAS_SIZE, MAP_CANVAS_SIZE, MAP_CANVAS_SIZE, MAP_CANVAS_SIZE);
            }
        } finally {
            graphics.pose().popPose();
        }
    }

    private void renderPlayerMarker(
            GuiGraphics guiGraphics,
            int mapLeft,
            int mapTop,
            int mapRight,
            int mapBottom
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        MapSnapshotPayload snapshot = this.displayedSnapshot;
        if (snapshot == null
                || minecraft.player == null
                || minecraft.level == null
                || !minecraft.level.dimension().location().equals(
                        snapshot.dimension()
                )) {
            return;
        }

        double span = Math.max(1, CartographyTableTabs.mapSpan());
        double rawX = camera.screenX((minecraft.player.getX() - snapshot.originX()) / span);
        double rawY = camera.screenY((minecraft.player.getZ() - snapshot.originZ()) / span);
        boolean inside = camera.contains(rawX, rawY);
        double markerScale = inside ? 1.0 : 0.5;
        double markerHalfSize = 4.0 * markerScale;
        double markerX = Mth.clamp(
                rawX,
                mapLeft + markerHalfSize,
                mapRight - markerHalfSize
        );
        double markerY = Mth.clamp(
                rawY,
                mapTop + markerHalfSize,
                mapBottom - markerHalfSize
        );

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(markerX, markerY, 100.0F);
        guiGraphics.pose().mulPose(Axis.ZP.rotationDegrees(
                minecraft.player.getYRot() - 180.0F
        ));
        guiGraphics.pose().scale(
                (float) markerScale,
                (float) markerScale,
                1.0F
        );

        // Small vanilla-style pixel arrow, pointing upward before rotation.
        guiGraphics.fill(-1, -4, 1, -3, MARKER_OUTLINE);
        guiGraphics.fill(-2, -3, 2, -2, MARKER_OUTLINE);
        guiGraphics.fill(-3, -2, 3, -1, MARKER_OUTLINE);
        guiGraphics.fill(-2, -1, 2, 4, MARKER_OUTLINE);
        guiGraphics.fill(-1, -3, 1, -2, MARKER_FILL);
        guiGraphics.fill(-2, -2, 2, -1, MARKER_FILL);
        guiGraphics.fill(-1, -1, 1, 3, MARKER_FILL);
        guiGraphics.pose().popPose();
    }

    private void refreshMapTexture() {
        MapSnapshotPayload snapshot = ClientMapSnapshotState.get();
        if (snapshot == null
                || (!mapTextureDirty && snapshot == displayedSnapshot)) {
            return;
        }

        displayedSnapshot = snapshot;
        mapTextureDirty = false;
        releaseMapTexture();

        int[] biomePixels = snapshot.biomePixels();
        byte[] surfacePixels = snapshot.surfacePixels();
        byte[] regionPixels = switch (diagnosticLayer) {
            case RAW -> snapshot.rawRegionPixels();
            case ATTRACTED -> snapshot.attractedRegionPixels();
            case FINAL -> snapshot.regionPixels();
        };
        List<ResourceLocation> palette = snapshot.biomePalette();
        int[] defaultPaletteColors = new int[palette.size()];
        int[] dryPaletteColors = new int[palette.size()];
        int[] wetPaletteColors = new int[palette.size()];
        boolean[] oceanBiomes = new boolean[palette.size()];
        boolean[] riverBiomes = new boolean[palette.size()];
        Minecraft minecraft = Minecraft.getInstance();

        for (int index = 0; index < palette.size(); index++) {
            ResourceLocation biome = palette.get(index);
            defaultPaletteColors[index] = BiomeMapColorResolver.color(
                    minecraft,
                    biome,
                    MapSnapshotPayload.SURFACE_UNKNOWN
            );
            dryPaletteColors[index] = BiomeMapColorResolver.color(
                    minecraft,
                    biome,
                    MapSnapshotPayload.SURFACE_DRY
            );
            wetPaletteColors[index] = BiomeMapColorResolver.color(
                    minecraft,
                    biome,
                    MapSnapshotPayload.SURFACE_WET
            );
            oceanBiomes[index] = BiomeMapColorResolver.isOcean(
                    minecraft, biome
            );
            riverBiomes[index] = BiomeMapColorResolver.isRiver(
                    minecraft, biome
            );
        }

        NativeImage image = new NativeImage(
                MAP_CANVAS_SIZE,
                MAP_CANVAS_SIZE,
                true
        );
        for (int z = 0; z < MAP_CANVAS_SIZE; z++) {
            int row = z * MAP_CANVAS_SIZE;
            for (int x = 0; x < MAP_CANVAS_SIZE; x++) {
                int encodedBiome = biomePixels[row + x];
                if (encodedBiome != 0) {
                    boolean biomeEdge = isBiomeEdge(
                            biomePixels,
                            x,
                            z,
                            encodedBiome,
                            oceanBiomes,
                            riverBiomes
                    );
                    int pixelColor = biomeEdge
                            ? BIOME_EDGE_COLOR
                            : surfaceColor(
                                    encodedBiome - 1,
                                    surfacePixels[row + x],
                                    defaultPaletteColors,
                                    dryPaletteColors,
                                    wetPaletteColors
                            );
                    byte encodedRegion = regionPixels[row + x];
                    if (continentalOverlayEnabled
                            && !biomeEdge
                            && encodedRegion != 0
                            && isContinentalStripe(
                                    snapshot.originX() + x,
                                    snapshot.originZ() + z
                            )) {
                        pixelColor = blendRgb(
                                pixelColor,
                                overlayColor(encodedRegion),
                                CONTINENT_STRIPE_ALPHA
                        );
                    }
                    image.setPixelRGBA(
                            x,
                            z,
                            rgbToAbgr(pixelColor)
                    );
                } else {
                    image.setPixelRGBA(x, z, 0x00000000);
                }
            }
        }

        DynamicTexture mapTexture = new DynamicTexture(image);
        mapTexture.upload();
        this.mapTextureLocation = minecraft.getTextureManager().register(
                "sml_test_biome_map",
                mapTexture
        );
    }

    private static int surfaceColor(
            int paletteIndex,
            byte surface,
            int[] defaultColors,
            int[] dryColors,
            int[] wetColors
    ) {
        if (surface == MapSnapshotPayload.SURFACE_WET) {
            return wetColors[paletteIndex];
        }
        if (surface == MapSnapshotPayload.SURFACE_DRY) {
            return dryColors[paletteIndex];
        }
        return defaultColors[paletteIndex];
    }

    private static boolean isBiomeEdge(
            int[] biomePixels,
            int x,
            int z,
            int encodedBiome,
            boolean[] oceanBiomes,
            boolean[] riverBiomes
    ) {
        // Right and bottom are sufficient to draw every boundary once. This
        // prevents the line from becoming two source pixels thick.
        if (x + 1 < MAP_CANVAS_SIZE) {
            int right = biomePixels[z * MAP_CANVAS_SIZE + x + 1];
            if (hasVisibleBiomeEdge(
                    encodedBiome, right, oceanBiomes, riverBiomes
            )) {
                return true;
            }
        }
        if (z + 1 < MAP_CANVAS_SIZE) {
            int below = biomePixels[(z + 1) * MAP_CANVAS_SIZE + x];
            return hasVisibleBiomeEdge(
                    encodedBiome, below, oceanBiomes, riverBiomes
            );
        }
        return false;
    }

    private static boolean hasVisibleBiomeEdge(
            int first,
            int second,
            boolean[] oceanBiomes,
            boolean[] riverBiomes
    ) {
        if (second == 0 || first == second) {
            return false;
        }

        int firstIndex = first - 1;
        int secondIndex = second - 1;
        if (riverBiomes[firstIndex] || riverBiomes[secondIndex]) {
            return false;
        }
        return !oceanBiomes[firstIndex] || !oceanBiomes[secondIndex];
    }

    private static boolean isContinentalStripe(int worldX, int worldZ) {
        // Screen Z grows downward, so x + z produces a line rising toward
        // the right: bottom-left to top-right. World coordinates keep the
        // hatch phase continuous when a neighboring map page is opened.
        return Math.floorMod(
                worldX + worldZ,
                CONTINENT_STRIPE_SPACING
        )
                < CONTINENT_STRIPE_WIDTH;
    }

    private static int overlayColor(byte encodedRegion) {
        if (MapRegionCode.isOcean(encodedRegion)) {
            Ocean ocean = MapRegionCode.ocean(encodedRegion);
            return OCEAN_OVERLAY_COLORS[ocean.ordinal()];
        }
        Continent continent = MapRegionCode.continent(encodedRegion);
        return LAND_OVERLAY_COLORS[continent.ordinal()];
    }

    private static int blendRgb(int background, int foreground, int alpha) {
        int inverseAlpha = 255 - alpha;
        int red = ((background >> 16 & 0xFF) * inverseAlpha
                + (foreground >> 16 & 0xFF) * alpha) / 255;
        int green = ((background >> 8 & 0xFF) * inverseAlpha
                + (foreground >> 8 & 0xFF) * alpha) / 255;
        int blue = ((background & 0xFF) * inverseAlpha
                + (foreground & 0xFF) * alpha) / 255;
        return red << 16 | green << 8 | blue;
    }

    private static int rgbToAbgr(int rgb) {
        int red = rgb >> 16 & 0xFF;
        int green = rgb >> 8 & 0xFF;
        int blue = rgb & 0xFF;
        return 0xFF000000 | blue << 16 | green << 8 | red;
    }

    private void releaseMapTexture() {
        if (this.mapTextureLocation == null || this.minecraft == null) {
            return;
        }

        this.minecraft.getTextureManager().release(this.mapTextureLocation);
        this.mapTextureLocation = null;
    }

    @Override
    public void removed() {
        releaseMapTexture();
        super.removed();
    }

    @Override
    public boolean keyPressed(
            int keyCode,
            int scanCode,
            int modifiers
    ) {
        if (ModKeyMappings.TEST_MAP.matches(keyCode, scanCode)
                || keyCode == GLFW.GLFW_KEY_E) {
            this.onClose();
            return true;
        }

        if (keyCode == GLFW.GLFW_KEY_HOME) {
            camera.reset();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
