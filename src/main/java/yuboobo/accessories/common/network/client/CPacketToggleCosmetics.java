package yuboobo.accessories.common.network.client;

import javax.annotation.Nonnull;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import yuboobo.accessories.api.AccessoriesConstants;

public record CPacketToggleCosmetics(int windowId) implements CustomPacketPayload {

	public static final Type<CPacketToggleCosmetics> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(AccessoriesConstants.MOD_ID, "toggle_cosmetics"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CPacketToggleCosmetics> STREAM_CODEC =
		StreamCodec.composite(
			ByteBufCodecs.INT,
			CPacketToggleCosmetics::windowId,
			CPacketToggleCosmetics::new);

	@Nonnull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
