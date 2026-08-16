package yuboobo.accessories.common.network.server.sync;

import javax.annotation.Nonnull;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import yuboobo.accessories.api.AccessoriesConstants;

public record SPacketSyncStack(int entityId, String curioId, int slotId, net.minecraft.world.item.ItemStack stack,
							   int handlerType, net.minecraft.nbt.CompoundTag compoundTag)
	implements CustomPacketPayload {

	public static final Type<SPacketSyncStack> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(AccessoriesConstants.MOD_ID, "sync_stack"));

	public static final StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, SPacketSyncStack> STREAM_CODEC =
		StreamCodec.composite(
			ByteBufCodecs.INT,
			SPacketSyncStack::entityId,
			ByteBufCodecs.STRING_UTF8,
			SPacketSyncStack::curioId,
			ByteBufCodecs.INT,
			SPacketSyncStack::slotId,
			net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC,
			SPacketSyncStack::stack,
			ByteBufCodecs.INT,
			SPacketSyncStack::handlerType,
			ByteBufCodecs.COMPOUND_TAG,
			SPacketSyncStack::compoundTag,
			SPacketSyncStack::new);

	@Nonnull
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public enum HandlerType {
		EQUIPMENT, COSMETIC;

		public static HandlerType fromValue(int value) {
			try {
				return HandlerType.values()[value];
			} catch (ArrayIndexOutOfBoundsException e) {
				throw new IllegalArgumentException("Unknown handler value: " + value);
			}
		}
	}
}
