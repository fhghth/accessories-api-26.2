package yuboobo.accessories.common.network.server;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.SlotAttribute;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.type.capability.ICurioItem;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;
import yuboobo.accessories.common.inventory.container.CuriosMenu;
import yuboobo.accessories.common.inventory.container.CuriosMenuProvider;
import yuboobo.accessories.common.network.client.CPacketDestroy;
import yuboobo.accessories.common.network.client.CPacketOpenAccessories;
import yuboobo.accessories.common.network.client.CPacketOpenVanilla;
import yuboobo.accessories.common.network.client.CPacketPage;
import yuboobo.accessories.common.network.client.CPacketToggleCosmetics;
import yuboobo.accessories.common.network.client.CPacketToggleRender;
import yuboobo.accessories.common.network.server.sync.SPacketSyncRender;
import yuboobo.accessories.common.network.server.sync.SPacketSyncStack;

public class AccessoriesServerPayloadHandler {

	private static final AccessoriesServerPayloadHandler INSTANCE =
		new AccessoriesServerPayloadHandler();

	public static AccessoriesServerPayloadHandler getInstance() {
		return INSTANCE;
	}

	public void handlerToggleRender(final CPacketToggleRender data,
									final ServerPlayNetworking.Context ctx) {
		Player player = ctx.player();
		AccessoriesAPI.getCuriosInventory(player)
			.flatMap(handler -> handler.getStacksHandler(data.identifier()))
			.ifPresent(stacksHandler -> {
				NonNullList<Boolean> renderStatuses = stacksHandler.getRenders();

				if (renderStatuses.size() > data.index()) {
					boolean value = !renderStatuses.get(data.index());
					renderStatuses.set(data.index(), value);
					sendToTrackingAndSelf(player,
						new SPacketSyncRender(player.getId(), data.identifier(), data.index(),
							value));
				}
			});
	}

	public void handlePage(final CPacketPage data, final ServerPlayNetworking.Context ctx) {
		Player player = ctx.player();
		AbstractContainerMenu container = player.containerMenu;

		if (container instanceof CuriosMenu && container.containerId == data.windowId()) {

			if (data.next()) {
				((CuriosMenu) container).nextPage();
			} else {
				((CuriosMenu) container).prevPage();
			}
		}
	}

	public void handlerToggleCosmetics(final CPacketToggleCosmetics data,
									   final ServerPlayNetworking.Context ctx) {
		Player player = ctx.player();
		AbstractContainerMenu container = player.containerMenu;

		if (container instanceof CuriosMenu && container.containerId == data.windowId()) {
			((CuriosMenu) container).toggleCosmetics();
		}
	}

	public void handleOpenVanilla(final CPacketOpenVanilla data,
								  final ServerPlayNetworking.Context ctx) {
		Player player = ctx.player();

		if (player instanceof ServerPlayer serverPlayer) {
			ItemStack stack =
				player.isCreative() ? data.carried() : player.containerMenu.getCarried();
			player.containerMenu.setCarried(ItemStack.EMPTY);
			serverPlayer.doCloseContainer();

			if (!stack.isEmpty()) {
				player.inventoryMenu.setCarried(stack);
				ServerPlayNetworking.send(serverPlayer, new SPacketGrabbedItem(stack));
			}
		}
	}

	public void handleOpenAccessories(final CPacketOpenAccessories data,
									  final ServerPlayNetworking.Context ctx) {
		Player player = ctx.player();

		if (player instanceof ServerPlayer serverPlayer) {
			ItemStack stack =
				player.isCreative() ? data.carried() : player.containerMenu.getCarried();
			player.containerMenu.setCarried(ItemStack.EMPTY);
			player.openMenu(new CuriosMenuProvider());

			if (!stack.isEmpty()) {
				player.containerMenu.setCarried(stack);
				ServerPlayNetworking.send(serverPlayer, new SPacketGrabbedItem(stack));
			}
		}
	}

	public void handleDestroyPacket(final CPacketDestroy data,
									final ServerPlayNetworking.Context ctx) {
		Player player = ctx.player();
		AccessoriesAPI.getCuriosInventory(player)
			.ifPresent(handler -> handler.getCurios().values().forEach(stacksHandler -> {
				IDynamicStackHandler stackHandler = stacksHandler.getStacks();
				IDynamicStackHandler cosmeticStackHandler = stacksHandler.getCosmeticStacks();
				String id = stacksHandler.getIdentifier();

				for (int i = stackHandler.getSlots() - 1; i >= 0; i--) {
					NonNullList<Boolean> renderStates = stacksHandler.getRenders();
					SlotContext slotContext = new SlotContext(id, player, i, false,
						renderStates.size() > i && renderStates.get(i));
					ItemStack stack = stackHandler.getStackInSlot(i);
					ICurioItem.forEachModifier(stack, slotContext,
						(attributeHolder, attributeModifier) -> {
							if (attributeHolder.value() instanceof SlotAttribute slotAttribute) {
								handler.removeSlotModifier(slotAttribute.id(),
									attributeModifier.id());
							} else {
								AttributeInstance instance =
									player.getAttributes().getInstance(attributeHolder);

								if (instance != null) {
									instance.removeModifier(attributeModifier);
								}
							}
						});
					AccessoriesAPI.getCurio(stack)
						.ifPresent(curio -> curio.onUnequip(slotContext, stack));
					stackHandler.setStackInSlot(i, ItemStack.EMPTY);
					sendToTrackingAndSelf(player,
						new SPacketSyncStack(player.getId(), id, i, ItemStack.EMPTY,
							SPacketSyncStack.HandlerType.EQUIPMENT.ordinal(), new CompoundTag()));
					cosmeticStackHandler.setStackInSlot(i, ItemStack.EMPTY);
					sendToTrackingAndSelf(player,
						new SPacketSyncStack(player.getId(), id, i, ItemStack.EMPTY,
							SPacketSyncStack.HandlerType.COSMETIC.ordinal(), new CompoundTag()));
				}
			}));
	}

	private static <T extends CustomPacketPayload> void sendToTrackingAndSelf(Player player,
																			  T payload) {
		PlayerLookup.tracking(player).forEach(
			trackingPlayer -> ServerPlayNetworking.send(trackingPlayer, payload));

		if (player instanceof ServerPlayer serverPlayer) {
			ServerPlayNetworking.send(serverPlayer, payload);
		}
	}
}
