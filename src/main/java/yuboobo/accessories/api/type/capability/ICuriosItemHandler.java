package yuboobo.accessories.api.type.capability;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.google.common.collect.Multimap;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;

import yuboobo.accessories.api.SlotResult;
import yuboobo.accessories.api.type.inventory.ICurioStacksHandler;
import yuboobo.accessories.api.type.inventory.IItemHandlerModifiable;

public interface ICuriosItemHandler {

	/**
	 * A map of the current accessories, keyed by the {@link yuboobo.accessories.api.type.ISlotType}
	 * identifier.
	 *
	 * @return The current accessories equipped
	 */
	Map<String, ICurioStacksHandler> getCurios();

	/**
	 * Sets the current accessories map to the one passed in.
	 *
	 * @param map The accessories collection that will replace the current one
	 */
	void setCurios(Map<String, ICurioStacksHandler> map);

	/**
	 * Gets the number of slots across all {@link yuboobo.accessories.api.type.ISlotType}
	 * identifiers.
	 *
	 * @return The number of slots
	 */
	int getSlots();

	/**
	 * Gets the number of visible slots across all {@link yuboobo.accessories.api.type.ISlotType}
	 * identifiers.
	 *
	 * @return The number of visible slots
	 */
	default int getVisibleSlots() {
		return this.getSlots();
	}

	/**
	 * Resets the current accessories map to default values.
	 */
	void reset();

	/**
	 * Gets the Optional {@link ICurioStacksHandler} associated with the given
	 * {@link yuboobo.accessories.api.type.ISlotType} identifier or Optional.empty() if it doesn't
	 * exist.
	 *
	 * @param identifier The identifier for the {@link yuboobo.accessories.api.type.ISlotType}
	 * @return The stack handler
	 */
	Optional<ICurioStacksHandler> getStacksHandler(String identifier);

	/**
	 * Gets an {@link IItemHandlerModifiable} that contains all the equipped accessory stacks (not
	 * including cosmetics).
	 *
	 * @return The equipped accessory stacks, or empty if there is no accessories handler
	 */
	IItemHandlerModifiable getEquippedAccessories();

	/**
	 * Replaces the currently equipped item in a specified accessory slot, if it exists.
	 *
	 * @param identifier The identifier of the accessory slot
	 * @param index      The index of the accessory slot
	 * @param stack      The new stack to place into the slot
	 */
	void setEquippedAccessory(String identifier, int index, ItemStack stack);

	/**
	 * Checks if the given item is equipped in an accessory slot.
	 *
	 * @param item The item to search for
	 * @return True if the item is equipped in an accessory slot, false otherwise
	 */
	default boolean isEquipped(Item item) {
		return this.findFirstCurio(item).isPresent();
	}

	/**
	 * Checks if an item that matches the given filter is equipped in an accessory slot.
	 *
	 * @param filter The filter to test against
	 * @return True if the item is equipped in an accessory slot, false otherwise
	 */
	default boolean isEquipped(Predicate<ItemStack> filter) {
		return this.findFirstCurio(filter).isPresent();
	}

	/**
	 * Checks if the given slot is active.
	 *
	 * @param identifier The identifier of the accessory slot
	 * @param index      The index of the accessory slot
	 * @return True if the slot is active, false otherwise
	 */
	default boolean isSlotActive(String identifier, int index) {
		return this.getStacksHandler(identifier).map(stackHandler -> {
			NonNullList<Boolean> activeStates = stackHandler.getActiveStates();

			if (index < activeStates.size()) {
				return activeStates.get(index);
			}
			return true;
		}).orElse(true);
	}

	/**
	 * Sets the active state of the given slot.
	 *
	 * @param identifier The identifier of the accessory slot
	 * @param index      The index of the accessory slot
	 * @param active     The active state to set
	 */
	default void setSlotActive(String identifier, int index, boolean active) {
		this.getStacksHandler(identifier).ifPresent(stackHandler -> {
			NonNullList<Boolean> activeStates = stackHandler.getActiveStates();

			if (index < activeStates.size()) {
				activeStates.set(index, active);
			}
		});
	}

	/**
	 * Sets the active state of all slots in the given identifier.
	 *
	 * @param identifier The identifier of the accessory slot
	 * @param active     The active state to set
	 */
	default void setSlotsActive(String identifier, boolean active) {
		this.getStacksHandler(identifier).ifPresent(stackHandler -> {
			NonNullList<Boolean> activeStates = stackHandler.getActiveStates();
			activeStates.replaceAll(ignored -> active);
		});
	}

	/**
	 * Gets the first matching item equipped in an accessory slot.
	 *
	 * @param item The item to search for
	 * @return An optional {@link SlotResult} with the found item, or empty if none were found
	 */
	Optional<SlotResult> findFirstCurio(Item item);

	/**
	 * Gets the first matching item equipped in an accessory slot that matches the filter.
	 *
	 * @param filter The filter to test against
	 * @return An optional {@link SlotResult} with the found item, or empty if none were found
	 */
	Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter);

	/**
	 * Gets the first matching item equipped in an accessory slot that matches the filter, with
	 * results from a cache using a given key.
	 *
	 * @param filter   The filter to test against
	 * @param cacheKey A cache key for improved performance when doing lots of lookups in the same
	 *                 tick
	 * @return An optional {@link SlotResult} with the found item, or empty if none were found
	 */
	Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter, String cacheKey);

	/**
	 * Gets the first matching item equipped in an accessory slot that matches the filter, with
	 * results from a cache using a given key.
	 *
	 * @param filter         The filter to test against
	 * @param includeInactive Whether to include inactive slots
	 * @param cacheKey       A cache key for improved performance when doing lots of lookups in the
	 *                       same tick
	 * @return An optional {@link SlotResult} with the found item, or empty if none were found
	 */
	default Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter,
												boolean includeInactive, String cacheKey) {
		return this.findFirstCurio(filter, cacheKey);
	}

	/**
	 * Gets all matching items equipped in an accessory slot.
	 *
	 * @param item The item to search for
	 * @return A list of matching results
	 */
	List<SlotResult> findCurios(Item item);

	/**
	 * Gets all matching items equipped in an accessory slot that matches the filter.
	 *
	 * @param filter The filter to test against
	 * @return A list of matching results
	 */
	List<SlotResult> findCurios(Predicate<ItemStack> filter);

	/**
	 * Gets all matching items equipped in an accessory slot that matches the filter.
	 *
	 * @param filter         The filter to test against
	 * @param includeInactive Whether to include inactive slots
	 * @param cacheKey       A cache key for improved performance when doing lots of lookups in the
	 *                       same tick
	 * @return A list of matching results
	 */
	default List<SlotResult> findCurios(Predicate<ItemStack> filter, boolean includeInactive,
										String cacheKey) {
		return this.findCurios(filter);
	}

	/**
	 * Gets all items equipped in all accessory slots with specific identifiers.
	 *
	 * @param identifiers The identifiers for the slot types
	 * @return A list of matching results
	 */
	List<SlotResult> findCurios(String... identifiers);

	/**
	 * Gets all items equipped in all accessory slots with specific identifiers.
	 *
	 * @param includeInactive Whether to include inactive slots
	 * @param identifiers     The identifiers for the slot types
	 * @return A list of matching results
	 */
	default List<SlotResult> findCurios(boolean includeInactive, String... identifiers) {
		return this.findCurios(identifiers);
	}

	/**
	 * Gets the currently equipped item in a specified accessory slot, if it exists.
	 *
	 * @param identifier The identifier of the accessory slot
	 * @param index      The index of the accessory slot
	 * @return The equipped accessory stack, or empty if there is none
	 */
	Optional<SlotResult> findCurio(String identifier, int index);

	/**
	 * Gets the currently equipped item in a specified accessory slot, if it exists.
	 *
	 * @param identifier     The identifier of the accessory slot
	 * @param index          The index of the accessory slot
	 * @param includeInactive Whether to include inactive slots
	 * @return The equipped accessory stack, or empty if there is none
	 */
	default Optional<SlotResult> findCurio(String identifier, int index, boolean includeInactive) {
		return this.findCurio(identifier, index);
	}

	/**
	 * Gets the wearer/owner of this handler instance.
	 *
	 * @return The wearer
	 */
	LivingEntity getWearer();

	/**
	 * Adds an ItemStack to the invalid cache. Used for storing items found in the process of
	 * disabling/removing a non-empty slot.
	 *
	 * @param stack The ItemStack to add
	 */
	void loseInvalidStack(ItemStack stack);

	/**
	 * Drops all the ItemStacks found in the invalid stacks list. Used for handling items found in
	 * disabling/removing slots.
	 */
	void handleInvalidStacks();

	/**
	 * Get the amount of Fortune levels that are provided by accessories.
	 *
	 * @param lootContext Context for the loot drops
	 * @return Amount of additional Fortune levels that will be applied when mining
	 */
	int getFortuneLevel(@Nullable LootContext lootContext);

	/**
	 * Get the amount of Looting levels that are provided by accessories.
	 *
	 * @param lootContext Context for the loot drops
	 * @return Amount of additional Looting levels that will be applied
	 */
	int getLootingLevel(@Nullable LootContext lootContext);

	/**
	 * Saves the accessories inventory stacks to NBT.
	 *
	 * @param clear True to clear the inventory while saving, false to just save the data
	 * @return {@link ListTag} with the accessories inventory stacks data
	 */
	ListTag saveInventory(boolean clear);

	/**
	 * Loads the accessories inventory stacks from NBT.
	 *
	 * @param data {@link ListTag} data from {@link ICuriosItemHandler#saveInventory(boolean)}
	 */
	void loadInventory(ListTag data);

	/**
	 * Retrieves a set containing the {@link ICurioStacksHandler} that require its slot modifiers be
	 * synced to tracking clients.
	 *
	 * @return A set of {@link ICurioStacksHandler} that need to be synced to tracking clients
	 */
	Set<ICurioStacksHandler> getUpdatingInventories();

	/**
	 * Adds the specified slot modifier to the handler as temporary slot modifiers.
	 * <br>
	 * These slot modifiers are not serialized and disappear upon deserialization.
	 *
	 * @param slot      Identifier of the {@link yuboobo.accessories.api.type.ISlotType} to add the
	 *                  slot modifier to
	 * @param id        id for the {@link AttributeModifier}
	 * @param amount    Amount for the attribute modifier
	 * @param operation Operation for the attribute modifier
	 */
	default void addTransientSlotModifier(String slot, Identifier id, double amount,
										  AttributeModifier.Operation operation) {

	}

	/**
	 * Adds the specified slot modifiers to the handler as temporary slot modifiers.
	 * <br>
	 * These slot modifiers are not serialized and disappear upon deserialization.
	 *
	 * @param modifiers A {@link Multimap} with slot identifiers as keys and attribute modifiers as
	 *                  values
	 */
	void addTransientSlotModifiers(Multimap<String, AttributeModifier> modifiers);

	/**
	 * Adds the specified slot modifier to the handler as temporary slot modifiers.
	 * <br>
	 * These slot modifiers are not serialized and disappear upon deserialization.
	 *
	 * @param slot      Identifier of the {@link yuboobo.accessories.api.type.ISlotType} to add the
	 *                  slot modifier to
	 * @param id        id for the {@link AttributeModifier}
	 * @param amount    Amount for the attribute modifier
	 * @param operation Operation for the attribute modifier
	 */
	default void addPermanentSlotModifier(String slot, Identifier id, double amount,
										  AttributeModifier.Operation operation) {

	}

	/**
	 * Adds the specified slot modifiers to the handler as permanent slot modifiers.
	 *
	 * @param modifiers A {@link Multimap} with slot identifiers as keys and attribute modifiers as
	 *                  values
	 */
	void addPermanentSlotModifiers(Multimap<String, AttributeModifier> modifiers);

	/**
	 * Removes the specified slot modifier (via id) from the handler.
	 *
	 * @param slot Identifier of the {@link yuboobo.accessories.api.type.ISlotType} to remove the
	 *             modifier from
	 * @param id   id of the {@link AttributeModifier} to remove
	 */
	default void removeSlotModifier(String slot, Identifier id) {

	}

	/**
	 * Removes the specified slot modifiers from the handler.
	 *
	 * @param modifiers A {@link Multimap} with slot identifiers as keys and attribute modifiers as
	 *                  values
	 */
	void removeSlotModifiers(Multimap<String, AttributeModifier> modifiers);

	/**
	 * Removes all the slot modifiers from the handler.
	 */
	void clearSlotModifiers();

	/**
	 * Retrieves all the slot modifiers from the handler.
	 *
	 * @return A {@link Multimap} with slot identifiers as keys and attribute modifiers as values
	 */
	Multimap<String, AttributeModifier> getModifiers();

	/**
	 * Loads the slot configuration from datapacks and applies it to the accessories inventory.
	 */
	void loadDatapacks();

	/**
	 * Serializes the accessories inventory data.
	 *
	 * @param provider A context for retrieving data
	 * @return A {@link CompoundTag} representing the serialized data.
	 */
	default CompoundTag serializeNBT(HolderLookup.Provider provider) {
		return new CompoundTag();
	}

	/**
	 * Deserializes the accessories inventory data.
	 *
	 * @param provider A context for retrieving data
	 * @param tag      A {@link CompoundTag} representing the serialized data.
	 */
	default void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {

	}

	/**
	 * Removes the cached modifiers that appear upon deserialization of the handler.
	 * <br>
	 * Primarily for internal use, used as a workaround to avoid calculating slot stacks before slot
	 * modifiers are initially applied.
	 */
	void clearCachedSlotModifiers();
}
