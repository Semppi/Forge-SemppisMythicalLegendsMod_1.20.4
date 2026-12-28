package net.semppi.semppis_mythical_legends_mod.territory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;
import net.semppi.semppis_mythical_legends_mod.entity.ModEntities;
import net.semppi.semppis_mythical_legends_mod.entity.custom.RawheadAndBloodyBonesEntity;
import net.semppi.semppis_mythical_legends_mod.rules.SMLRules;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Shared haunts for Bloody Bones, including members whose chunks are unloaded. */
@Mod.EventBusSubscriber(modid = SemppisMythicalLegendsMod.MOD_ID)
public final class CreatureTerritories extends SavedData {
    private static final String DATA_NAME = "sml_creature_territories";

    private final Map<UUID, Brood> territories = new HashMap<>();
    private final Map<UUID, UUID> territoryByMember = new HashMap<>();

    private final Map<UUID, Specter> specters = new LinkedHashMap<>();

    private record Specter(CompoundTag snapshot, long returnAfter) {}

    private record Brood(Territory territory, Map<UUID, CompoundTag> members) {}

    public static CreatureTerritories get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CreatureTerritories::new, CreatureTerritories::load, null),
                DATA_NAME
        );
    }

    public void claim(UUID member, ServerLevel level, BlockPos center,
                      int backyardRadius, int patrolRadius, CompoundTag ownerData) {
        if (territoryByMember.containsKey(member)) {
            return;
        }

        // Join the nearest backyard in this dimension. Patrol space can overlap.
        UUID territoryId = null;
        long nearestDistance = Long.MAX_VALUE;
        for (var entry : territories.entrySet()) {
            Territory candidate = entry.getValue().territory();
            if (candidate.zoneAt(level, center) != Zone.BACKYARD) {
                continue;
            }

            UUID candidateId = entry.getKey();
            long distance = candidate.distanceSquared(center);
            if (territoryId == null || distance < nearestDistance
                    || (distance == nearestDistance && candidateId.compareTo(territoryId) < 0)) {
                territoryId = candidateId;
                nearestDistance = distance;
            }
        }

        if (territoryId == null) {
            territoryId = UUID.randomUUID();
            Territory territory = new Territory(level.dimension().location(), center.immutable(),
                    backyardRadius, patrolRadius);
            territories.put(territoryId, new Brood(territory, new HashMap<>()));
        }

        territories.get(territoryId).members().put(member, ownerData.copy());
        territoryByMember.put(member, territoryId);
        setDirty();
    }

    @Nullable
    public Territory getTerritory(UUID member) {
        Brood brood = territories.get(territoryByMember.get(member));
        return brood == null ? null : brood.territory();
    }

    public void updateOwnerData(UUID member, CompoundTag ownerData) {
        Brood brood = territories.get(territoryByMember.get(member));
        if (brood == null) {
            return;
        }

        CompoundTag existing = brood.members().get(member);
        CompoundTag merged = existing.copy();
        merged.merge(ownerData.copy());
        if (!merged.equals(existing)) {
            brood.members().put(member, merged);
            setDirty();
        }
    }

    public void remove(UUID member) {
        UUID territoryId = territoryByMember.remove(member);
        if (territoryId == null) {
            return;
        }

        specters.remove(member);
        Brood brood = territories.get(territoryId);
        brood.members().remove(member);
        if (brood.members().isEmpty()) {
            territories.remove(territoryId);
        }
        setDirty();
    }

    public boolean cacheSpecter(RawheadAndBloodyBonesEntity entity, long returnAfter) {
        UUID member = entity.getUUID();
        if (!territoryByMember.containsKey(member) || specters.containsKey(member)) {
            return false;
        }

        specters.put(member, new Specter(entity.saveWithoutId(new CompoundTag()), returnAfter));
        setDirty();
        return true;
    }

    @SubscribeEvent
    public static void tickSpecters(TickEvent.ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        long now = overworld.getGameTime();
        if (now % 20 == 0) {
            get(overworld).restoreSpecters(server, now);
        }
    }

    private void restoreSpecters(MinecraftServer server, long now) {
        int attempts = Math.min(8, specters.size());
        for (int i = 0; i < attempts; i++) {
            var iterator = specters.entrySet().iterator();
            var entry = iterator.next();
            UUID member = entry.getKey();
            Specter specter = entry.getValue();
            iterator.remove();
            if (restoreSpecter(server, member, specter, now)) {
                setDirty();
            } else {
                specters.put(member, specter);
            }
        }
    }

    private boolean restoreSpecter(MinecraftServer server, UUID member, Specter specter, long now) {
        Territory territory = getTerritory(member);
        if (territory == null) {
            return true;
        }

        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, territory.dimension()));
        if (level == null) {
            return false;
        }
        // Save recovery: the live entity wins if both records survived a shutdown.
        if (level.getEntity(member) != null) {
            return true;
        }

        boolean enabled = level.getGameRules().getBoolean(SMLRules.BLOODY_BONES_SPECTERS);
        if ((enabled && now < specter.returnAfter())
                || level.players().stream().noneMatch(player -> player.isAlive() && !player.isSpectator()
                        && territory.distanceSquared(player.blockPosition())
                        <= (long) (territory.backyardRadius() + 64) * (territory.backyardRadius() + 64))) {
            return false;
        }

        RawheadAndBloodyBonesEntity entity = null;
        int radius = territory.backyardRadius();
        for (int i = 0; i < 16; i++) {
            BlockPos column = territory.center().offset(level.getRandom().nextInt(radius * 2 + 1) - radius,
                    0, level.getRandom().nextInt(radius * 2 + 1) - radius);
            if (territory.zoneAt(level, column) != Zone.BACKYARD || !level.hasChunkAt(column)) {
                continue;
            }

            BlockPos feet = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (feet.getY() >= level.getMaxBuildHeight() || !level.canSeeSky(feet)
                    || !level.getWorldBorder().isWithinBounds(feet)
                    || !level.getFluidState(feet).isEmpty()
                    || !level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                    || !level.hasNearbyAlivePlayer(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 64)
                    || (enabled && level.hasNearbyAlivePlayer(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, 8))) {
                continue;
            }
            if (entity == null) {
                entity = ModEntities.RAWHEAD_AND_BLOODY_BONES.get().create(level);
                if (entity == null) {
                    return false;
                }
                entity.load(specter.snapshot().copy());
                entity.setUUID(member);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.fallDistance = 0;
            }
            entity.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, entity.getYRot(), 0);
            if (level.noCollision(entity, entity.getBoundingBox())
                    && !level.containsAnyLiquid(entity.getBoundingBox())
                    && level.addFreshEntity(entity)) {
                return true;
            }
        }
        return false;
    }

    private static CreatureTerritories load(CompoundTag tag) {
        CreatureTerritories result = new CreatureTerritories();
        ListTag entries = tag.getList("Territories", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            Map<UUID, CompoundTag> members = new HashMap<>();
            UUID territoryId;
            if (entry.hasUUID("Id")) {
                territoryId = entry.getUUID("Id");
                ListTag savedMembers = entry.getList("Members", Tag.TAG_COMPOUND);
                for (int j = 0; j < savedMembers.size(); j++) {
                    CompoundTag savedMember = savedMembers.getCompound(j);
                    members.put(savedMember.getUUID("Uuid"), savedMember.getCompound("Data"));
                }
            } else {
                // Older saves keyed each single-member haunt by that creature's UUID.
                territoryId = entry.getUUID("Owner");
                members.put(territoryId, entry.getCompound("OwnerData"));
                result.setDirty();
            }
            if (members.isEmpty()) {
                continue;
            }

            Territory territory = new Territory(
                    new ResourceLocation(entry.getString("Dimension")),
                    BlockPos.of(entry.getLong("Center")),
                    entry.getInt("BackyardRadius"),
                    entry.getInt("PatrolRadius")
            );
            result.territories.put(territoryId, new Brood(territory, members));
            for (UUID member : members.keySet()) {
                result.territoryByMember.put(member, territoryId);
            }
        }
        ListTag savedSpecters = tag.getList("Specters", Tag.TAG_COMPOUND);
        for (int i = 0; i < savedSpecters.size(); i++) {
            CompoundTag entry = savedSpecters.getCompound(i);
            UUID member = entry.getUUID("Uuid");
            if (result.territoryByMember.containsKey(member)) {
                result.specters.put(member, new Specter(entry.getCompound("Entity"), entry.getLong("ReturnAfter")));
            }
        }
        return result;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag entries = new ListTag();
        territories.forEach((territoryId, brood) -> {
            Territory territory = brood.territory();
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", territoryId);
            entry.putString("Dimension", territory.dimension().toString());
            entry.putLong("Center", territory.center().asLong());
            entry.putInt("BackyardRadius", territory.backyardRadius());
            entry.putInt("PatrolRadius", territory.patrolRadius());

            ListTag members = new ListTag();
            brood.members().forEach((member, data) -> {
                CompoundTag savedMember = new CompoundTag();
                savedMember.putUUID("Uuid", member);
                savedMember.put("Data", data.copy());
                members.add(savedMember);
            });
            entry.put("Members", members);
            entries.add(entry);
        });
        tag.put("Territories", entries);
        ListTag savedSpecters = new ListTag();
        specters.forEach((member, specter) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Uuid", member);
            entry.put("Entity", specter.snapshot().copy());
            entry.putLong("ReturnAfter", specter.returnAfter());
            savedSpecters.add(entry);
        });
        tag.put("Specters", savedSpecters);
        return tag;
    }

    public enum Zone {
        BACKYARD, PATROL, OUTSIDE
    }

    public record Territory(ResourceLocation dimension, BlockPos center, int backyardRadius,
                            int patrolRadius) {

        public Zone zoneAt(ServerLevel level, BlockPos pos) {
            if (!dimension.equals(level.dimension().location())) {
                return Zone.OUTSIDE;
            }

            long distanceSquared = distanceSquared(pos);
            if (distanceSquared <= (long) backyardRadius * backyardRadius) {
                return Zone.BACKYARD;
            }
            if (distanceSquared <= (long) patrolRadius * patrolRadius) {
                return Zone.PATROL;
            }
            return Zone.OUTSIDE;
        }

        private long distanceSquared(BlockPos pos) {
            long dx = (long) pos.getX() - center.getX();
            long dz = (long) pos.getZ() - center.getZ();
            return dx * dx + dz * dz;
        }
    }
}
