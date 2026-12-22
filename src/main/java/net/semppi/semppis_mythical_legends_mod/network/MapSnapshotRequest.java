package net.semppi.semppis_mythical_legends_mod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.semppi.semppis_mythical_legends_mod.world.PersonalMapOverlay;

/** P always reads the saved copy, regardless of the player's current location. */
public record MapSnapshotRequest() {
    public void write(FriendlyByteBuf buffer) {}

    public static MapSnapshotRequest decode(FriendlyByteBuf buffer) {
        return new MapSnapshotRequest();
    }

    public static void handle(MapSnapshotRequest request, CustomPayloadEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && PersonalMap.span(player) > 0) {
            PersonalMapOverlay.open(player, PersonalMap.snapshot(player), PersonalMap.span(player));
        }
    }
}
