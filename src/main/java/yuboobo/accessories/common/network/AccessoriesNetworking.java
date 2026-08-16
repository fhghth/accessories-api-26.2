package yuboobo.accessories.common.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import yuboobo.accessories.common.network.client.CPacketDestroy;
import yuboobo.accessories.common.network.client.CPacketOpenAccessories;
import yuboobo.accessories.common.network.client.CPacketOpenVanilla;
import yuboobo.accessories.common.network.client.CPacketPage;
import yuboobo.accessories.common.network.client.CPacketToggleCosmetics;
import yuboobo.accessories.common.network.client.CPacketToggleRender;
import yuboobo.accessories.common.network.server.AccessoriesServerPayloadHandler;
import yuboobo.accessories.common.network.server.SPacketBreak;
import yuboobo.accessories.common.network.server.SPacketGrabbedItem;
import yuboobo.accessories.common.network.server.SPacketPage;
import yuboobo.accessories.common.network.server.SPacketQuickMove;
import yuboobo.accessories.common.network.server.sync.SPacketSyncActiveState;
import yuboobo.accessories.common.network.server.sync.SPacketSyncCurios;
import yuboobo.accessories.common.network.server.sync.SPacketSyncData;
import yuboobo.accessories.common.network.server.sync.SPacketSyncModifiers;
import yuboobo.accessories.common.network.server.sync.SPacketSyncRender;
import yuboobo.accessories.common.network.server.sync.SPacketSyncStack;

/**
 * Registers all accessories payload types and their receivers.
 *
 * <p>The client-to-server receivers are registered here on the common side; the server-to-client
 * receivers are registered in the client source set.
 */
public final class AccessoriesNetworking {

	private AccessoriesNetworking() {
	}

	public static void registerC2S() {
		PayloadTypeRegistry.serverboundPlay().register(CPacketDestroy.TYPE,
			CPacketDestroy.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CPacketOpenAccessories.TYPE,
			CPacketOpenAccessories.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CPacketOpenVanilla.TYPE,
			CPacketOpenVanilla.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CPacketPage.TYPE, CPacketPage.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CPacketToggleRender.TYPE,
			CPacketToggleRender.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CPacketToggleCosmetics.TYPE,
			CPacketToggleCosmetics.STREAM_CODEC);

		AccessoriesServerPayloadHandler handler = AccessoriesServerPayloadHandler.getInstance();
		ServerPlayNetworking.registerGlobalReceiver(CPacketDestroy.TYPE, handler::handleDestroyPacket);
		ServerPlayNetworking.registerGlobalReceiver(CPacketOpenAccessories.TYPE,
			handler::handleOpenAccessories);
		ServerPlayNetworking.registerGlobalReceiver(CPacketOpenVanilla.TYPE,
			handler::handleOpenVanilla);
		ServerPlayNetworking.registerGlobalReceiver(CPacketPage.TYPE, handler::handlePage);
		ServerPlayNetworking.registerGlobalReceiver(CPacketToggleRender.TYPE,
			handler::handlerToggleRender);
		ServerPlayNetworking.registerGlobalReceiver(CPacketToggleCosmetics.TYPE,
			handler::handlerToggleCosmetics);
	}

	public static void registerS2C() {
		PayloadTypeRegistry.clientboundPlay().register(SPacketSyncStack.TYPE,
			SPacketSyncStack.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketGrabbedItem.TYPE,
			SPacketGrabbedItem.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketSyncCurios.TYPE,
			SPacketSyncCurios.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketSyncData.TYPE,
			SPacketSyncData.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketSyncModifiers.TYPE,
			SPacketSyncModifiers.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketSyncRender.TYPE,
			SPacketSyncRender.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketSyncActiveState.TYPE,
			SPacketSyncActiveState.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketBreak.TYPE, SPacketBreak.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketPage.TYPE, SPacketPage.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(SPacketQuickMove.TYPE,
			SPacketQuickMove.STREAM_CODEC);
	}
}
