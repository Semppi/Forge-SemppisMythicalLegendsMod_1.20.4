package net.semppi.semppis_mythical_legends_mod.network;

import net.minecraft.core.QuartPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;

/** One independent copy of the initial map, stored in Forge's death-persistent player tag. */
public final class PersonalMap {
    private static final String KEY = "sml_personal_map";
    private static final int SIDE = 128;

    private PersonalMap() {}

    private static CompoundTag read(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(KEY);
    }

    public static int span(ServerPlayer player) {
        return read(player).getInt("Span");
    }

    static boolean explored(MapItemSavedData map) {
        if (map == null || map.colors.length != SIDE * SIDE || map.scale < 0 || map.scale > 4) {
            return false;
        }
        for (byte color : map.colors) {
            if ((color & 0xFC) != 0) return true;
        }
        return false;
    }

    static void copy(ServerPlayer player, MapItemSavedData map) {
        int step = 1 << map.scale;
        int left = map.centerX - 64 * step;
        int top = map.centerZ - 64 * step;
        ServerLevel level = player.serverLevel().getServer().getLevel(map.dimension);
        var palette = new LinkedHashMap<ResourceLocation, Integer>();
        int[] pixels = new int[SIDE * SIDE];
        byte[] surface = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int color = (map.colors[i] & 255) >>> 2;
            if (color == 0) continue;
            int x = left + (i % SIDE) * step + step / 2;
            int z = top + (i / SIDE) * step + step / 2;
            ResourceLocation biome = biomeAt(level, x, z, color);
            pixels[i] = palette.computeIfAbsent(biome, key -> palette.size() + 1);
            surface[i] = color == MapColor.WATER.id
                    ? MapSnapshotPayload.SURFACE_WET : MapSnapshotPayload.SURFACE_DRY;
        }

        ListTag names = new ListTag();
        palette.keySet().forEach(key -> names.add(StringTag.valueOf(key.toString())));
        CompoundTag data = new CompoundTag();
        data.putString("Dimension", map.dimension.location().toString());
        data.putInt("X", left);
        data.putInt("Z", top);
        data.putInt("Span", SIDE * step);
        data.put("Palette", names);
        data.putIntArray("Pixels", pixels);
        data.putByteArray("Surface", surface);
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(KEY, data);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static ResourceLocation biomeAt(ServerLevel level, int x, int z, int color) {
        // Never load distant chunks or uncover any of the blank pixels.
        LevelChunk chunk = level == null ? null : level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (chunk != null) {
            int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
            var key = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                    QuartPos.fromBlock(z)).unwrapKey();
            if (key.isPresent()) return key.get().location();
        }
        // Vanilla stores material colors, not biome IDs. Use SML's biome palette for remote land.
        String name = "plains";
        if (color == MapColor.WATER.id) name = "ocean";
        else if (color == MapColor.SAND.id) name = "desert";
        else if (color == MapColor.SNOW.id || color == MapColor.ICE.id) name = "snowy_plains";
        else if (color == MapColor.PLANT.id) name = "forest";
        else if (color == MapColor.STONE.id) name = "stony_peaks";
        return new ResourceLocation("minecraft", name);
    }

    static MapSnapshotPayload snapshot(ServerPlayer player) {
        CompoundTag data = read(player);
        var names = data.getList("Palette", Tag.TAG_STRING);
        var palette = new ArrayList<ResourceLocation>();
        for (int i = 0; i < names.size(); i++) palette.add(new ResourceLocation(names.getString(i)));
        int[] source = data.getIntArray("Pixels");
        byte[] surface = data.getByteArray("Surface");
        int size = MapSnapshotPayload.SIZE;
        int[] pixels = new int[size * size];
        byte[] surfaces = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int from = (i / size * SIDE / size) * SIDE + (i % size * SIDE / size);
            pixels[i] = source[from];
            surfaces[i] = surface[from];
        }
        byte[] noRegions = new byte[pixels.length];
        return new MapSnapshotPayload(new ResourceLocation(data.getString("Dimension")),
                data.getInt("X"), data.getInt("Z"), palette, pixels, surfaces,
                noRegions, noRegions, noRegions);
    }
}
