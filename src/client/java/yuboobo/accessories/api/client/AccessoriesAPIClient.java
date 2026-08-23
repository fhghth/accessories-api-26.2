package yuboobo.accessories.api.client;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.item.ItemStack;

import yuboobo.accessories.api.AccessoriesConstants;
import yuboobo.accessories.api.config.AccessoriesClientConfig;
import yuboobo.accessories.client.CuriosItemTooltip;
import yuboobo.accessories.client.CuriosKeyMappings;
import yuboobo.accessories.client.network.CuriosClientPayloadHandler;
import yuboobo.accessories.client.screen.CuriosScreen;
import yuboobo.accessories.client.screen.CuriosScreenEvents;
import yuboobo.accessories.common.inventory.container.CuriosMenu;
import yuboobo.accessories.common.inventory.container.CuriosMenuType;
import yuboobo.accessories.common.network.AccessoriesNetworking;
import yuboobo.accessories.common.network.client.CPacketOpenAccessories;

public class AccessoriesAPIClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		AccessoriesConstants.LOGGER.info("Initializing Accessories API client");
		AccessoriesClientConfig.init();
		KeyMappingHelper.registerKeyMapping(CuriosKeyMappings.OPEN_CURIOS_INVENTORY);
		CuriosItemTooltip.register();
		ClientTickEvents.END_CLIENT_TICK.register(AccessoriesAPIClient::onClientTick);
		AccessoriesNetworking.registerS2C();
		CuriosClientPayloadHandler.register();
		CuriosScreenEvents.register();
		MenuScreens.<CuriosMenu, CuriosScreen>register(CuriosMenuType.CURIO_MENU,
			(menu, inventory, title) -> new CuriosScreen(menu, inventory, title));
	}

	private static void onClientTick(Minecraft client) {

		if (CuriosKeyMappings.OPEN_CURIOS_INVENTORY.consumeClick() && client.isWindowActive()) {
			ClientPlayNetworking.send(new CPacketOpenAccessories(ItemStack.EMPTY));
		}
	}
}
