package yuboobo.accessories.client.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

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

public class CuriosClientPayloadHandler {

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SPacketQuickMove.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketPage.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketBreak.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketSyncRender.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketSyncModifiers.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketSyncData.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketSyncActiveState.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketSyncCurios.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketGrabbedItem.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
		ClientPlayNetworking.registerGlobalReceiver(SPacketSyncStack.TYPE,
			(payload, context) -> context.client().execute(() -> CuriosClientPackets.handle(payload)));
	}
}
