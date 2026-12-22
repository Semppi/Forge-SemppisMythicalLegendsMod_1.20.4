package net.semppi.semppis_mythical_legends_mod.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.semppi.semppis_mythical_legends_mod.SemppisMythicalLegendsMod;

@Mod.EventBusSubscriber(modid = SemppisMythicalLegendsMod.MOD_ID)
public record PersonalMapRequest(int container, int mapId, boolean apply) {
    public void write(FriendlyByteBuf buf) {
        buf.writeInt(container).writeInt(mapId).writeBoolean(apply);
    }

    public static PersonalMapRequest decode(FriendlyByteBuf buf) {
        return new PersonalMapRequest(buf.readInt(), buf.readInt(), buf.readBoolean());
    }

    public static void handle(PersonalMapRequest request, CustomPayloadEvent.Context ctx) {
        ServerPlayer player = ctx.getSender();
        if (player == null || !(player.containerMenu instanceof CartographyTableMenu menu)
                || menu.containerId != request.container || !menu.stillValid(player)) return;

        int validId = -1;
        var stack = menu.getSlot(0).getItem();
        Integer id = stack.is(Items.FILLED_MAP) ? MapItem.getMapId(stack) : null;
        if (PersonalMap.span(player) == 0 && id != null && id >= 0 && id == request.mapId) {
            var data = MapItem.getSavedData(id, player.serverLevel());
            if (PersonalMap.explored(data)) {
                validId = id;
                if (request.apply) {
                    PersonalMap.copy(player, data);
                    // Use vanilla's input-to-inventory transfer. Any remainder stays in the
                    // original slot and is returned by vanilla when the table closes.
                    menu.quickMoveStack(player, 0);
                    menu.broadcastChanges();
                }
            }
        }
        sync(player, menu.containerId, validId);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player, -1, -1);
    }

    private static void sync(ServerPlayer player, int container, int validId) {
        SMLNetwork.CHANNEL.send(new Status(PersonalMap.span(player), container, validId),
                PacketDistributor.PLAYER.with(player));
    }

    public record Status(int span, int container, int validId) {
        public void write(FriendlyByteBuf buf) {
            buf.writeInt(span).writeInt(container).writeInt(validId);
        }

        public static Status decode(FriendlyByteBuf buf) {
            return new Status(buf.readInt(), buf.readInt(), buf.readInt());
        }
    }
}
