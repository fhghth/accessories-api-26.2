package yuboobo.accessories.common.network.server.sync;

import javax.annotation.Nonnull;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import yuboobo.accessories.api.AccessoriesResources;
import yuboobo.accessories.common.data.AccessoriesSlotResources;

public record SPacketSyncData(AccessoriesSlotResources slotResources)
	implements CustomPacketPayload {

	public static final Type<SPacketSyncData> TYPE =
		new Type<>(AccessoriesResources.resource("sync_data"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SPacketSyncData> STREAM_CODEC =
		StreamCodec.composite(
			AccessoriesSlotResources.STREAM_CODEC,
			SPacketSyncData::slotResources,
			SPacketSyncData::new);

	public static void send(ServerPlayer player) {
		ServerPlayNetworking.send(player, new SPacketSyncData(AccessoriesSlotResources.SERVER));
	}

	@Nonnull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
