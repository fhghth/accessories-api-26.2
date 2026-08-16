package yuboobo.accessories.api.mixin;

import java.util.Map;

import com.mojang.datafixers.util.Pair;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.type.capability.ICurio;
import yuboobo.accessories.api.type.inventory.ICurioStacksHandler;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

	@Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
	private static void accessories$useItem(ServerPlayer player, Level level, ItemStack stack,
											InteractionHand hand,
											CallbackInfoReturnable<InteractionResult> cir) {
		AccessoriesAPI.getCurio(stack).ifPresent(curio ->
			AccessoriesAPI.getCuriosInventory(player).ifPresent(handler -> {
				Map<String, ICurioStacksHandler> curios = handler.getCurios();
				Pair<IDynamicStackHandler, SlotContext> firstSlot = null;

				for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {
					IDynamicStackHandler stackHandler = entry.getValue().getStacks();
					NonNullList<Boolean> activeStates = entry.getValue().getActiveStates();

					for (int i = 0; i < stackHandler.getSlots(); i++) {
						boolean active = activeStates.size() > i && activeStates.get(i);

						if (!active) {
							continue;
						}
						String id = entry.getKey();
						NonNullList<Boolean> renderStates = entry.getValue().getRenders();
						SlotContext slotContext = new SlotContext(id, player, i, false,
							renderStates.size() > i && renderStates.get(i));

						if (stackHandler.isItemValid(i, stack) && curio.canEquipFromUse(slotContext)) {
							ItemStack present = stackHandler.getStackInSlot(i);

							if (present.isEmpty()) {
								stackHandler.setStackInSlot(i, stack.copy());
								curio.onEquipFromUse(slotContext);

								if (!player.isCreative()) {
									stack.shrink(stack.getCount());
								}
								cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
								return;
							} else if (firstSlot == null) {

								if (stackHandler.extractItem(i, stack.getMaxStackSize(), true)
									.getCount() == stack.getCount()) {
									firstSlot = new Pair<>(stackHandler, slotContext);
								}
							}
						}
					}
				}

				if (firstSlot != null) {
					IDynamicStackHandler stackHandler = firstSlot.getFirst();
					SlotContext slotContext = firstSlot.getSecond();
					int i = slotContext.index();
					ItemStack present = stackHandler.getStackInSlot(i);
					stackHandler.setStackInSlot(i, stack.copy());
					curio.onEquipFromUse(slotContext);
					player.setItemInHand(hand, present.copy());
					cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
				}
			}));
	}
}
