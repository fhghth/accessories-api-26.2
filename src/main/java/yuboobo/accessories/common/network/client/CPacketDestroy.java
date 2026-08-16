package yuboobo.accessories.common.network.client;

import javax.annotation.Nonnull;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import yuboobo.accessories.api.AccessoriesConstants;

public record CPacketDestroy() implements CustomPacketPayload {

	public static final Type<CPacketDestroy> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(AccessoriesConstants.MOD_ID, "destroy"));

	public static final StreamCodec<RegistryFriendlyByteBuf, CPacketDestroy> STREAM_CODEC =
		new StreamCodec<>() {

			@Nonnull
			@Override
			public CPacketDestroy decode(@Nonnull RegistryFriendlyByteBuf buf) {
				return new CPacketDestroy();
			}

			@Override
			public void encode(@Nonnull RegistryFriendlyByteBuf buf, @Nonnull CPacketDestroy packet) {

			}
		};

	@Nonnull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
