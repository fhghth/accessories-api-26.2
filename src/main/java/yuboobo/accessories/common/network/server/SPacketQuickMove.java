package yuboobo.accessories.common.network.server;

import javax.annotation.Nonnull;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import yuboobo.accessories.api.AccessoriesConstants;

public record SPacketQuickMove(int windowId, int moveIndex) implements CustomPacketPayload {

	public static final Type<SPacketQuickMove> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(AccessoriesConstants.MOD_ID, "quick_move"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SPacketQuickMove> STREAM_CODEC =
		StreamCodec.composite(
			ByteBufCodecs.INT,
			SPacketQuickMove::windowId,
			ByteBufCodecs.INT,
			SPacketQuickMove::moveIndex,
			SPacketQuickMove::new);

	@Nonnull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
