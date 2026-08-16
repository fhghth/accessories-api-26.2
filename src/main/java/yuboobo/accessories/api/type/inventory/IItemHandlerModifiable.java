package yuboobo.accessories.api.type.inventory;

import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.world.item.ItemStack;

public interface IItemHandlerModifiable extends IItemHandler {

	/**
	 * Overrides the stack in the given slot. This method is used by the
	 * standard Forge helper methods and is not intended for general use.
	 *
	 * @param slot  The slot to modify
	 * @param stack The new stack
	 */
	void setStackInSlot(int slot, @Nonnull ItemStack stack);

	/**
	 * Sets all stacks in the handler.
	 *
	 * @param stacks The new stacks, with size matching the number of slots in the handler
	 */
	default void setAllSlots(List<ItemStack> stacks) {
		for (int i = 0; i < stacks.size(); i++) {
			this.setStackInSlot(i, stacks.get(i));
		}
	}
}
