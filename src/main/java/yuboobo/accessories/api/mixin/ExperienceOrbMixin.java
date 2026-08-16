package yuboobo.accessories.api.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.type.inventory.ICurioStacksHandler;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

	@Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
	private void accessories$playerTouch(Player player, CallbackInfo ci) {

		if (player.level().isClientSide()) {
			return;
		}
		AccessoriesAPI.getCuriosInventory(player).ifPresent(handler -> {
			ExperienceOrb orb = (ExperienceOrb) (Object) this;

			for (ICurioStacksHandler stacksHandler : handler.getCurios().values()) {

				if (accessories$handleMending(player, stacksHandler.getStacks(), orb)
					|| accessories$handleMending(player, stacksHandler.getCosmeticStacks(), orb)) {
					ci.cancel();
					return;
				}
			}
		});
	}

	@Unique
	private static boolean accessories$handleMending(Player player, IDynamicStackHandler stacks,
													 ExperienceOrb orb) {
		Holder<Enchantment> mendingHolder = player.level().registryAccess()
			.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING);

		for (int i = 0; i < stacks.getSlots(); i++) {
			ItemStack stack = stacks.getStackInSlot(i);

			if (!stack.isEmpty() && stack.isDamaged()
				&& EnchantmentHelper.getItemEnchantmentLevel(mendingHolder, stack) > 0) {
				player.takeXpDelay = 2;
				player.take(orb, 1);
				int value = orb.getValue();
				int toRepair = Math.min(value * 2, stack.getDamageValue());
				value -= toRepair / 2;
				stack.setDamageValue(stack.getDamageValue() - toRepair);

				if (value > 0) {
					player.giveExperiencePoints(value);
				}
				orb.remove(Entity.RemovalReason.KILLED);
				return true;
			}
		}
		return false;
	}
}
