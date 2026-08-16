package yuboobo.accessories;

import net.fabricmc.api.ModInitializer;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.AccessoriesConstants;
import yuboobo.accessories.api.CuriosDataComponents;
import yuboobo.accessories.api.config.AccessoriesConfig;
import yuboobo.accessories.api.config.AccessoriesServerConfig;
import yuboobo.accessories.api.type.ICuriosMenu;
import yuboobo.accessories.api.type.capability.ICuriosItemHandler;
import yuboobo.accessories.common.data.AccessoriesSlotResources;
import yuboobo.accessories.common.inventory.container.CuriosMenuType;
import yuboobo.accessories.common.network.AccessoriesNetworking;
import yuboobo.accessories.common.network.server.sync.SPacketSyncCurios;
import yuboobo.accessories.common.network.server.sync.SPacketSyncData;

public class AccessoriesMod implements ModInitializer {

	@Override
	public void onInitialize() {
		AccessoriesConstants.LOGGER.info("Initializing Accessories API");

		CuriosMenuType.init();
		AccessoriesNetworking.registerC2S();
		AccessoriesConfig.init();
		AccessoriesServerConfig.init();

		// Force the data component registration to run during mod initialization, while
		// registries are still writable. Lazy class-loading of CuriosDataComponents at
		// runtime (e.g. when a worn accessory is ticked) would hit a frozen registry.
		CuriosDataComponents.ATTRIBUTE_MODIFIERS.hashCode();

		// Register the slot data reload listener before any server exists so that the
		// integrated/dedicated server's initial data pack reload can populate it.
		AccessoriesSlotResources.SERVER = new AccessoriesSlotResources();
		ResourceManagerHelper.get(PackType.SERVER_DATA)
			.registerReloadListener(AccessoriesSlotResources.SERVER);

		ServerLifecycleEvents.SERVER_STARTING.register(AccessoriesMod::onServerStarting);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success) {
				populateDatapackData(server);
			}
		});
		ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> {
			SPacketSyncData.send(player);
			ICuriosItemHandler inventory = AccessoriesAPI.getCuriosInventoryOrNull(player);

			if (inventory != null) {
				inventory.loadDatapacks();
				ServerPlayNetworking.send(player,
					new SPacketSyncCurios(player.getId(), inventory.getCurios()));

				if (player.containerMenu instanceof ICuriosMenu curiosContainer) {
					curiosContainer.resetSlots();
				}
			}
		});
	}

	private static void onServerStarting(MinecraftServer server) {
		AccessoriesSlotResources.SERVER.setRegistryAccess(server.registryAccess());
		populateDatapackData(server);
	}

	private static void populateDatapackData(MinecraftServer server) {
		AccessoriesSlotResources resources = AccessoriesSlotResources.SERVER;

		if (resources != null) {
			resources.populateData();
		}
	}
}
