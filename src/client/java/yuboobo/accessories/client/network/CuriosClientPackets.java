package yuboobo.accessories.client.network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.type.ICuriosMenu;
import yuboobo.accessories.api.type.capability.ICurio;
import yuboobo.accessories.api.type.inventory.ICurioStacksHandler;
import yuboobo.accessories.client.screen.CuriosScreen;
import yuboobo.accessories.common.capability.CurioInventory;
import yuboobo.accessories.common.capability.CurioInventoryCapability;
import yuboobo.accessories.common.data.AccessoriesSlotResources;
import yuboobo.accessories.common.inventory.CurioStacksHandler;
import yuboobo.accessories.common.inventory.container.CuriosMenu;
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

public class CuriosClientPackets {

	public static void handle(final SPacketQuickMove data) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer clientPlayer = mc.player;

		if (clientPlayer != null
			&& clientPlayer.containerMenu instanceof CuriosMenu container) {
			container.quickMoveStack(clientPlayer, data.moveIndex());
		}
	}

	public static void handle(final SPacketPage data) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer clientPlayer = mc.player;
		Screen screen = mc.gui.screen();

		if (clientPlayer != null) {
			AbstractContainerMenu container = clientPlayer.containerMenu;

			if (container instanceof CuriosMenu && container.containerId == data.windowId()) {
				((CuriosMenu) container).setPage(data.page());
			}
		}

		if (screen instanceof CuriosScreen) {
			((CuriosScreen) screen).updateRenderButtons();
		}
	}

	public static void handle(final SPacketBreak data) {
		ClientLevel world = Minecraft.getInstance().level;

		if (world != null) {
			Entity entity = world.getEntity(data.entityId());

			if (entity instanceof LivingEntity livingEntity) {
				AccessoriesAPI.getCuriosInventory(livingEntity)
					.flatMap(handler -> handler.getStacksHandler(data.curioId())).ifPresent(stacks -> {
						ItemStack stack = stacks.getStacks().getStackInSlot(data.slotId());
						Optional<ICurio> possibleCurio = AccessoriesAPI.getCurio(stack);
						NonNullList<Boolean> renderStates = stacks.getRenders();
						possibleCurio.ifPresent(curio -> curio.curioBreak(
							new SlotContext(data.curioId(), livingEntity, data.slotId(), false,
								renderStates.size() > data.slotId() && renderStates.get(
									data.slotId()))));

						if (possibleCurio.isEmpty()) {
							ICurio.playBreakAnimation(stack, livingEntity);
						}
					});
			}
		}
	}

	public static void handle(final SPacketSyncRender data) {
		ClientLevel world = Minecraft.getInstance().level;

		if (world != null) {
			Entity entity = world.getEntity(data.entityId());

			if (entity instanceof LivingEntity) {
				AccessoriesAPI.getCuriosInventory((LivingEntity) entity)
					.flatMap(handler -> handler.getStacksHandler(data.curioId()))
					.ifPresent(stacksHandler -> {
						int index = data.slotId();
						NonNullList<Boolean> renderStatuses = stacksHandler.getRenders();

						if (renderStatuses.size() > index) {
							renderStatuses.set(index, data.value());
						}
					});
			}
		}
	}

	public static void handle(final SPacketSyncModifiers data) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel world = mc.level;

		if (world != null) {
			Entity entity = world.getEntity(data.entityId);

			if (entity instanceof LivingEntity livingEntity) {
				AccessoriesAPI.getCuriosInventory(livingEntity)
					.ifPresent(handler -> {
						Map<String, ICurioStacksHandler> curios = handler.getCurios();

						for (Map.Entry<String, CompoundTag> entry : data.updates.entrySet()) {
							String id = entry.getKey();
							ICurioStacksHandler stacksHandler = curios.get(id);

							if (stacksHandler != null) {
								stacksHandler.applySyncTag(entry.getValue());
							}
						}

						if (entity instanceof LocalPlayer localPlayer) {

							if (localPlayer.containerMenu instanceof ICuriosMenu curiosMenu) {
								curiosMenu.resetSlots();
							}

							if (mc.gui.screen() instanceof CuriosScreen screen) {
								screen.updateRenderButtons();
							}
						}
					});
			}
		}
	}

	public static void handle(final SPacketSyncData data) {
		AccessoriesSlotResources.CLIENT.setSlots(data.slotResources().getSlots());
		AccessoriesSlotResources.CLIENT.setAllEntitySlots(data.slotResources().getAllEntitySlots());
	}

	public static void handle(final SPacketSyncCurios data) {
		ClientLevel world = Minecraft.getInstance().level;

		if (world != null) {
			Entity entity = world.getEntity(data.entityId);

			if (entity instanceof LivingEntity livingEntity) {
				AccessoriesAPI.getCuriosInventory(livingEntity)
					.ifPresent(handler -> {
						Map<String, ICurioStacksHandler> stacks = new LinkedHashMap<>();

						if (handler instanceof CurioInventoryCapability capability) {
							CurioInventory inventory = capability.getCurioInventory();

							for (Map.Entry<String, CompoundTag> entry : data.map.entrySet()) {
								ICurioStacksHandler stacksHandler =
									new CurioStacksHandler(inventory, entry.getKey());
								stacksHandler.applySyncTag(entry.getValue());
								stacks.put(entry.getKey(), stacksHandler);
							}
						}
						handler.setCurios(stacks);

						if (entity instanceof LocalPlayer localPlayer
							&& localPlayer.containerMenu instanceof ICuriosMenu curiosContainer) {
							curiosContainer.resetSlots();
						}
					});
			}
		}
	}

	public static void handle(final SPacketGrabbedItem data) {
		LocalPlayer clientPlayer = Minecraft.getInstance().player;

		if (clientPlayer != null) {
			clientPlayer.containerMenu.setCarried(data.stack().copy());
		}
	}

	public static void handle(final SPacketSyncStack data) {
		ClientLevel world = Minecraft.getInstance().level;

		if (world != null) {
			Entity entity = world.getEntity(data.entityId());

			if (entity instanceof LivingEntity livingEntity) {
				AccessoriesAPI.getCuriosInventory(livingEntity)
					.flatMap(handler -> handler.getStacksHandler(data.curioId()))
					.ifPresent(stacksHandler -> {
						ItemStack stack = data.stack().copy();
						CompoundTag compoundNBT = data.compoundTag();
						int slot = data.slotId();
						boolean cosmetic = SPacketSyncStack.HandlerType.fromValue(data.handlerType())
							== SPacketSyncStack.HandlerType.COSMETIC;

						if (!compoundNBT.isEmpty()) {
							NonNullList<Boolean> renderStates = stacksHandler.getRenders();
							AccessoriesAPI.getCurio(stack).ifPresent(curio -> curio.readSyncData(
								new SlotContext(data.curioId(), livingEntity, slot, cosmetic,
									renderStates.size() > slot && renderStates.get(slot)),
								compoundNBT));
						}

						if (cosmetic) {
							stacksHandler.getCosmeticStacks().setStackInSlot(slot, stack);
						} else {
							stacksHandler.getStacks().setStackInSlot(slot, stack);
						}
					});
			}
		}
	}

	public static void handle(SPacketSyncActiveState data) {
		ClientLevel world = Minecraft.getInstance().level;

		if (world != null) {
			Entity entity = world.getEntity(data.entityId());

			if (entity instanceof LivingEntity) {
				AccessoriesAPI.getCuriosInventory((LivingEntity) entity)
					.flatMap(handler -> handler.getStacksHandler(data.curioId()))
					.ifPresent(
						stacksHandler -> {
							int index = data.slotId();
							NonNullList<Boolean> functionStatuses = stacksHandler.getActiveStates();

							if (functionStatuses.size() > index) {
								functionStatuses.set(index, data.value());
							}
						});
			}
		}
	}
}
