package yuboobo.accessories.api;

import javax.annotation.Nullable;

import yuboobo.accessories.api.type.capability.ICuriosItemHandler;

/**
 * Interface mixed into {@link net.minecraft.world.entity.LivingEntity} to store the accessories
 * inventory. Implemented via {@code AccessoriesEntityMixin}.
 */
public interface AccessoriesEntityExtras {

	/**
	 * Gets the accessories inventory attached to this entity, if any.
	 *
	 * @return The accessories inventory, or null if none exist
	 */
	@Nullable
	ICuriosItemHandler accessories$getCuriosInventory();

	/**
	 * Sets the accessories inventory attached to this entity.
	 *
	 * @param curiosInventory The accessories inventory to attach, or null to remove it
	 */
	void accessories$setCuriosInventory(@Nullable ICuriosItemHandler curiosInventory);
}
