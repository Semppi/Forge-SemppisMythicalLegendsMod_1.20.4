package net.semppi.semppis_mythical_legends_mod.world;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;
import net.semppi.semppis_mythical_legends_mod.network.MapRegionCode;
import net.semppi.semppis_mythical_legends_mod.network.MapSnapshotPayload;
import net.semppi.semppis_mythical_legends_mod.network.SMLNetwork;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.semppi.semppis_mythical_legends_mod.network.MapSnapshotPayload.SIZE;
import static net.semppi.semppis_mythical_legends_mod.world.RegionSurfaceClassifier.DiagnosticStage.RAW;

/** Rebuildable per-session overlay. Saved discovery is the only source of visible pixels. */
@Mod.EventBusSubscriber(modid = SemppisMythicalLegendsMod.MOD_ID)
public final class PersonalMapOverlay {
    private static final Map<ServerPlayer, PersonalMapOverlay> ACTIVE = new HashMap<>();
    private static final ArrayDeque<PersonalMapOverlay> WORK = new ArrayDeque<>();
    private static final int TILE = RegionBoundaryRouter.TILE_QUARTS * 4;

    private final ServerPlayer player;
    private final ServerLevel level;
    private final MapSnapshotPayload page;
    private final int span;
    private final int[] pixels;
    private final List<Holder.Reference<Biome>> biomes;
    private final byte[] raw = new byte[SIZE * SIZE];
    private final byte[] attracted = new byte[SIZE * SIZE];
    private final byte[] routed = new byte[SIZE * SIZE];
    private final Map<Long, Region> owners = new HashMap<>();
    private final Map<Long, Integer> boundaries = new HashMap<>();
    private int cursor;
    private boolean queued;
    private boolean refresh;
    private boolean changed;
    private boolean prepared;
    private MapSnapshotPayload latest;

    private PersonalMapOverlay(ServerPlayer player, MapSnapshotPayload page, int span) {
        this.player = player;
        this.level = player.serverLevel().getServer().overworld();
        this.page = latest = page;
        this.span = span;
        pixels = page.biomePixels();
        var registry = level.registryAccess().registryOrThrow(Registries.BIOME);
        biomes = page.biomePalette().stream()
                .map(id -> registry.getHolder(ResourceKey.create(Registries.BIOME, id)).orElse(null))
                .toList();
    }

    public static void open(ServerPlayer player, MapSnapshotPayload page, int span) {
        if (!page.dimension().equals(Level.OVERWORLD.location())) {
            ACTIVE.remove(player);
            SMLNetwork.sendTo(player, page);
            return;
        }
        var job = ACTIVE.get(player);
        if (job == null || job.span != span || job.page.originX() != page.originX()
                || job.page.originZ() != page.originZ()
                || !job.page.biomePalette().equals(page.biomePalette())
                || !Arrays.equals(job.pixels, page.biomePixels())) {
            job = new PersonalMapOverlay(player, page, span);
            ACTIVE.put(player, job);
            job.enqueue();
        }
        // Render terrain immediately while the first diagnostic pass runs.
        SMLNetwork.sendTo(player, job.latest);
    }

    private void enqueue() {
        if (!queued && ACTIVE.get(player) == this) {
            queued = true;
            WORK.addLast(this);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent.Post event) {
        if (WORK.isEmpty()) return;
        long deadline = System.nanoTime() + 1_500_000L;
        do {
            var job = WORK.removeFirst();
            job.queued = false;
            if (ACTIVE.get(job.player) != job) continue;
            if (job.player.isRemoved()) {
                ACTIVE.remove(job.player);
                continue;
            }
            try {
                job.advance(deadline);
            } catch (RuntimeException error) {
                ACTIVE.remove(job.player);
                LogUtils.getLogger().error("Failed to build personal map overlay", error);
            }
        } while (!WORK.isEmpty() && System.nanoTime() < deadline);
    }

    private void advance(long deadline) {
        // Each imported 128x128 source pixel occupies a 2x2 square in the viewer.
        int side = SIZE / 2;
        do {
            int x = (cursor % side) * 2;
            int z = (cursor / side) * 2;
            int index = z * SIZE + x;
            int biome = pixels[index];
            if (biome > 0) {
                var holder = biomes.get(biome - 1);
                if (holder != null) sample(index, page.originX() + (x + 1) * span / SIZE,
                        page.originZ() + (z + 1) * span / SIZE, holder);
            }
            cursor++;
        } while (cursor < side * side && System.nanoTime() < deadline);
        if (cursor < side * side) {
            enqueue();
            return;
        }
        cursor = 0;
        if (!prepared || changed) {
            latest = new MapSnapshotPayload(page.dimension(), page.originX(), page.originZ(),
                    page.biomePalette(), pixels, page.surfacePixels(), raw, attracted, routed);
            SMLNetwork.sendTo(player, latest);
            changed = false;
        }
        if (!prepared) {
            prepared = true;
            // Prepare only tiles with evidence of a boundary, via the existing budgeted router.
            for (int index : boundaries.values()) {
                int x = page.originX() + (index % SIZE + 1) * span / SIZE;
                int z = page.originZ() + (index / SIZE + 1) * span / SIZE;
                RegionBoundaryRouter.prepareForMap(level, x, z, () -> {
                    if (cursor != 0) refresh = true;
                    enqueue();
                });
            }
        } else if (refresh) {
            refresh = false;
            enqueue();
        }
    }

    private void sample(int index, int x, int z, Holder<Biome> biome) {
        if (prepared) {
            var kind = RegionSurfaceClassifier.classify(biome);
            if (kind != RegionSurfaceClassifier.SurfaceKind.LAND
                    && kind != RegionSurfaceClassifier.SurfaceKind.RIVER) return;
        }
        var base = RegionSurfaceClassifier.sampleBiome(level, x, z, biome, RAW, false);
        Region owner = base.region();
        Region pulled = owner;
        Region result = owner;
        if (base.kind() == RegionSurfaceClassifier.SurfaceKind.LAND
                || base.kind() == RegionSurfaceClassifier.SurfaceKind.RIVER) {
            if (!prepared && base.kind() == RegionSurfaceClassifier.SurfaceKind.LAND) {
                pulled = RegionSurfaceClassifier.resolveLandBeforeVacuum(level, level.getSeed(), x, z, biome);
            }
            if (!prepared) {
                long tile = ((long) Math.floorDiv(x, TILE) << 32)
                        | (Math.floorDiv(z, TILE) & 0xffffffffL);
                Region first = owners.computeIfAbsent(tile, key -> owner);
                if (!first.equals(owner) || !pulled.equals(owner)) boundaries.put(tile, index);
            }
            result = RegionBoundaryRouter.resolvePreparedOrRaw(level, x, z, biome, owner);
        }
        if (!prepared) {
            fill(raw, index, MapRegionCode.encode(owner));
            fill(attracted, index, MapRegionCode.encode(pulled));
        }
        byte code = MapRegionCode.encode(result);
        if (routed[index] != code) {
            fill(routed, index, code);
            changed = true;
        }
    }

    private static void fill(byte[] layer, int index, byte code) {
        layer[index] = layer[index + 1] = layer[index + SIZE] = layer[index + SIZE + 1] = code;
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        ACTIVE.remove(event.getOriginal());
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity());
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        ACTIVE.clear();
        WORK.clear();
    }
}
