package yuboobo.accessories.api.type.inventory;

import javax.annotation.Nonnull;

import net.minecraft.world.item.ItemStack;

public interface IItemHandler {

	/**
	 * Returns the number of slots available.
	 *
	 * @return The number of slots available
	 */
	int getSlots();

	/**
	 * Returns the ItemStack in a given slot.
	 *
	 * <p>
	 * The result's stack size may be greater than the item's max size or the slot's max size, but it
	 * will not be empty.
	 *
	 * @param slot The slot to query
	 * @return The ItemStack in the given slot
	 */
	@Nonnull
	ItemStack getStackInSlot(int slot);

	/**
	 * Inserts an ItemStack into the given slot and return the remainder.
	 *
	 * <p>
	 * The ItemStack should not be modified in this function!
	 *
	 * @param slot     The slot to insert into
	 * @param stack    The ItemStack to insert
	 * @param simulate If true, the insertion is only simulated
	 * @return The remaining ItemStack that was not inserted. If the insertion is successful, the
	 *     return value should be ItemStack.EMPTY. If the insertion is unsuccessful, the return value
	 *     should be the original ItemStack.
	 */
	@Nonnull
	ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate);

	/**
	 * Extracts an ItemStack from the given slot.
	 *
	 * <p>
	 * The returned ItemStack may be empty if the slot is empty.
	 *
	 * @param slot     The slot to extract from
	 * @param amount   Amount to extract (may be greater than the current stack's max limit)
	 * @param simulate If true, the extraction is only simulated
	 * @return An ItemStack extracted from the slot
	 */
	@Nonnull
	ItemStack extractItem(int slot, int amount, boolean simulate);

	/**
	 * Retrieves the maximum stack size allowed in a given slot.
	 *
	 * @param slot The slot to query
	 * @return The maximum stack size allowed in the given slot
	 */
	int getSlotLimit(int slot);

	/**
	 * Determines whether the given ItemStack can be placed in the given slot.
	 *
	 * @param slot  The slot to query
	 * @param stack The ItemStack to test
	 * @return True if the ItemStack can be placed in the given slot, false otherwise
	 */
	boolean isItemValid(int slot, @Nonnull ItemStack stack);
}
