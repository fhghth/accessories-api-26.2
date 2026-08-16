package yuboobo.accessories.api;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import yuboobo.accessories.api.common.slot.SlotTypePredicate;
import yuboobo.accessories.api.type.ISlotType;
import yuboobo.accessories.api.type.capability.ICurio;
import yuboobo.accessories.api.type.capability.ICurioItem;
import yuboobo.accessories.api.type.capability.ICuriosItemHandler;

public final class AccessoriesAPI {

	private static final Map<Item, ICurioItem> CURIO_ITEMS = new ConcurrentHashMap<>();

	private AccessoriesAPI() {

	}

	/**
	 * Registers an {@link ICurioItem} instance to an item.
	 *
	 * @param item  The item to register the accessory behavior to
	 * @param curio The {@link ICurioItem} instance to register
	 */
	public static void registerCurio(Item item, ICurioItem curio) {
		CURIO_ITEMS.put(item, curio);
	}

	/**
	 * Gets the {@link ICurio} instance associated with the given {@link ItemStack}, if any.
	 *
	 * @param stack The stack to get the accessory instance from
	 * @return An optional containing the {@link ICurio} instance, or empty if none exist
	 */
	public static Optional<ICurio> getCurio(ItemStack stack) {
		return Optional.ofNullable(getCurioOrNull(stack));
	}

	/**
	 * Gets the {@link ICurio} instance associated with the given {@link ItemStack}, if any.
	 *
	 * @param stack The stack to get the accessory instance from
	 * @return The {@link ICurio} instance, or null if none exist
	 */
	@Nullable
	public static ICurio getCurioOrNull(ItemStack stack) {

		if (stack.isEmpty()) {
			return null;
		}
		Item item = stack.getItem();
		ICurioItem curioItem = CURIO_ITEMS.get(item);

		if (curioItem == null && item instanceof ICurioItem iCurioItem) {
			curioItem = iCurioItem;
		}
		return curioItem != null && curioItem.hasCurioCapability(stack)
			? curioItem.getCurio(stack) : null;
	}

	/**
	 * Gets the {@link ICuriosItemHandler} instance associated with the given entity, if any.
	 *
	 * @param livingEntity The entity to get the inventory from
	 * @return An optional containing the {@link ICuriosItemHandler} instance, or empty if none
	 *     exist
	 */
	public static Optional<ICuriosItemHandler> getCuriosInventory(LivingEntity livingEntity) {

		if (livingEntity != null) {
			return Optional.ofNullable(getCuriosInventoryOrNull(livingEntity));
		}
		return Optional.empty();
	}

	/**
	 * Gets the {@link ICuriosItemHandler} instance associated with the given entity, if any.
	 *
	 * @param livingEntity The entity to get the inventory from
	 * @return The {@link ICuriosItemHandler} instance, or null if none exist
	 */
	@Nullable
	public static ICuriosItemHandler getCuriosInventoryOrNull(LivingEntity livingEntity) {
		return livingEntity instanceof AccessoriesEntityExtras extras
			? extras.accessories$getCuriosInventory() : null;
	}

	/**
	 * Checks if the given {@link ItemStack} is valid in the given {@link SlotContext}.
	 *
	 * @param slotContext The slot context to check against
	 * @param stack       The stack to check
	 * @return True if the stack is valid in the slot, false otherwise
	 */
	public static boolean isStackValid(SlotContext slotContext, ItemStack stack) {
		Map<String, ISlotType> results = new LinkedHashMap<>();
		LivingEntity livingEntity = slotContext.entity();
		String id = slotContext.identifier();

		if (livingEntity != null) {
			results = getEntitySlots(livingEntity);
		} else {
			ISlotType slotType = AccessoriesSlotTypes.getSlotType(id);
			results.put(id, slotType);
		}

		for (ISlotType slotType : results.values()) {

			if (slotType.getId().equals(id) && slotType.isItemValid(slotContext, stack)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Gets the slot-unique id associated with the given {@link SlotContext}.
	 *
	 * @param slotContext The slot context to get the id from
	 * @return The slot-unique id
	 */
	public static Identifier getSlotId(SlotContext slotContext) {
		return AccessoriesResources.resource(slotContext.identifier() + slotContext.index());
	}

	/**
	 * Gets the {@link ISlotType} associated with the given id, if any.
	 *
	 * @param id    The id of the slot type
	 * @param level The level to get the slot type from
	 * @return An optional containing the {@link ISlotType}, or empty if none exist
	 */
	public static Optional<ISlotType> getSlot(String id, Level level) {
		return getSlot(id, level.isClientSide());
	}

	/**
	 * Gets the {@link ISlotType} associated with the given id, if any.
	 *
	 * @param id       The id of the slot type
	 * @param isClient True if this is on the client side, false otherwise
	 * @return An optional containing the {@link ISlotType}, or empty if none exist
	 */
	public static Optional<ISlotType> getSlot(String id, boolean isClient) {
		return Optional.ofNullable(getSlots(isClient).get(id));
	}

	/**
	 * Gets all the registered slot types.
	 *
	 * @param level The level to get the slot types from
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getSlots(Level level) {
		return getSlots(level.isClientSide());
	}

	/**
	 * Gets all the registered slot types.
	 *
	 * @param isClient True if this is on the client side, false otherwise
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getSlots(boolean isClient) {
		return AccessoriesSlotTypes.getSlotTypes(isClient);
	}

	/**
	 * Gets all the slot types available for players.
	 *
	 * @param level The level to get the slot types from
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getPlayerSlots(Level level) {
		return getPlayerSlots(level.isClientSide());
	}

	/**
	 * Gets all the slot types available for players.
	 *
	 * @param isClient True if this is on the client side, false otherwise
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getPlayerSlots(boolean isClient) {
		return getEntitySlots(EntityTypes.PLAYER, isClient);
	}

	/**
	 * Gets all the slot types available for the given player.
	 *
	 * @param player The player to get the slot types from
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getPlayerSlots(net.minecraft.world.entity.player.Player player) {
		return getEntitySlots(player);
	}

	/**
	 * Gets all the slot types available for the given entity.
	 *
	 * @param livingEntity The entity to get the slot types from
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getEntitySlots(LivingEntity livingEntity) {
		return livingEntity != null
			? getEntitySlots(livingEntity.getType(), livingEntity.level()) : Map.of();
	}

	/**
	 * Gets all the slot types available for the given entity type.
	 *
	 * @param type  The entity type to get the slot types from
	 * @param level The level to get the slot types from
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getEntitySlots(EntityType<?> type, Level level) {
		return getEntitySlots(type, level.isClientSide());
	}

	/**
	 * Gets all the slot types available for the given entity type.
	 *
	 * @param type     The entity type to get the slot types from
	 * @param isClient True if this is on the client side, false otherwise
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getEntitySlots(EntityType<?> type, boolean isClient) {
		return AccessoriesSlotTypes.getDefaultEntitySlotTypes(type, isClient);
	}

	/**
	 * Gets all the slot types that the given item can be equipped into.
	 *
	 * @param stack The stack to get the slot types from
	 * @param level The level to get the slot types from
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getItemStackSlots(ItemStack stack, Level level) {
		return getItemStackSlots(stack, level.isClientSide());
	}

	/**
	 * Gets all the slot types that the given item can be equipped into.
	 *
	 * @param stack    The stack to get the slot types from
	 * @param isClient True if this is on the client side, false otherwise
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getItemStackSlots(ItemStack stack, boolean isClient) {
		return AccessoriesSlotTypes.getItemSlotTypes(stack, isClient);
	}

	/**
	 * Gets all the slot types that the given item can be equipped into.
	 *
	 * @param stack        The stack to get the slot types from
	 * @param livingEntity The entity to get the slot types from
	 * @return A map of slot ids to {@link ISlotType}
	 */
	public static Map<String, ISlotType> getItemStackSlots(ItemStack stack,
														   LivingEntity livingEntity) {
		return AccessoriesSlotTypes.getItemSlotTypes(stack, livingEntity);
	}

	/**
	 * Gets the attribute modifiers that the given item applies in the given slot context.
	 *
	 * @param slotContext The slot context to get the attribute modifiers from
	 * @param id          The slot-unique id
	 * @param stack       The stack to get the attribute modifiers from
	 * @return A map of attribute modifiers to apply
	 */
	public static Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(
		SlotContext slotContext, Identifier id, ItemStack stack) {
		Multimap<Holder<Attribute>, AttributeModifier> modifiers = LinkedHashMultimap.create();
		ICurioItem.forEachModifier(stack, slotContext, modifiers::put);
		return modifiers;
	}

	/**
	 * Adds a slot attribute modifier to the given map, where the slot attribute is created or
	 * retrieved by the given identifier.
	 *
	 * @param map        The map to add the modifier to
	 * @param identifier The identifier of the slot attribute
	 * @param id         The id of the attribute modifier
	 * @param amount     The amount of the attribute modifier
	 * @param operation  The operation of the attribute modifier
	 */
	public static void addSlotModifier(Multimap<Holder<Attribute>, AttributeModifier> map,
									   String identifier, Identifier id, double amount,
									   AttributeModifier.Operation operation) {
		map.put(SlotAttribute.getOrCreate(identifier),
			new AttributeModifier(id, amount, operation));
	}

	/**
	 * Adds a slot attribute modifier to the given stack, where the slot attribute is created or
	 * retrieved by the given identifier.
	 *
	 * @param stack      The stack to add the modifier to
	 * @param identifier The identifier of the slot attribute
	 * @param id         The id of the attribute modifier
	 * @param amount     The amount of the attribute modifier
	 * @param operation  The operation of the attribute modifier
	 * @param slot       The slot id that the modifier applies to
	 */
	public static void addSlotModifier(ItemStack stack, String identifier, Identifier id,
									   double amount, AttributeModifier.Operation operation,
									   String slot) {
		addModifier(stack, SlotAttribute.getOrCreate(identifier), id, amount, operation, slot);
	}

	/**
	 * Adds an attribute modifier to the given stack.
	 *
	 * @param stack     The stack to add the modifier to
	 * @param attribute The attribute to apply the modifier to
	 * @param id        The id of the attribute modifier
	 * @param amount    The amount of the attribute modifier
	 * @param operation The operation of the attribute modifier
	 * @param slot      The slot id that the modifier applies to
	 */
	public static void addModifier(ItemStack stack, Holder<Attribute> attribute, Identifier id,
								   double amount, AttributeModifier.Operation operation,
								   String slot) {
		CuriosDataComponents.updateCurioAttributeModifiers(stack, curioAttributeModifiers ->
			curioAttributeModifiers.withModifierAdded(attribute, new AttributeModifier(id, amount,
					operation),
				SlotTypePredicate.builder().withId(slot).build()));
	}

	/**
	 * Registers an accessory predicate with the given identifier.
	 *
	 * @param resourceLocation The identifier of the predicate
	 * @param predicate        The predicate to register
	 */
	public static void registerCurioPredicate(Identifier resourceLocation,
											  Predicate<SlotResult> predicate) {
		AccessoriesSlotTypes.registerPredicate(resourceLocation,
			(slotContext, stack) -> predicate.test(new SlotResult(slotContext, stack)));
	}

	/**
	 * Gets the accessory predicate associated with the given identifier, if any.
	 *
	 * @param resourceLocation The identifier of the predicate
	 * @return An optional containing the predicate, or empty if none exist
	 */
	public static Optional<Predicate<SlotResult>> getCurioPredicate(
		Identifier resourceLocation) {
		return Optional.ofNullable(AccessoriesSlotTypes.getPredicate(resourceLocation))
			.map(predicate -> slotResult -> predicate.test(slotResult.slotContext(),
				slotResult.stack()));
	}

	/**
	 * Gets all the registered accessory predicates.
	 *
	 * @return A map of identifiers to predicates
	 */
	public static Map<Identifier, Predicate<SlotResult>> getCurioPredicates() {
		Map<Identifier, Predicate<SlotResult>> result = new LinkedHashMap<>();
		AccessoriesSlotTypes.getPredicates().forEach((resourceLocation, predicate) ->
			result.put(resourceLocation,
				slotResult -> predicate.test(slotResult.slotContext(), slotResult.stack())));
		return result;
	}

	/**
	 * Tests the given accessory predicates against the given slot result.
	 *
	 * @param predicates The predicates to test
	 * @param slotResult The slot result to test against
	 * @return True if any of the predicates pass, false otherwise
	 */
	public static boolean testCurioPredicates(Set<Identifier> predicates,
											  SlotResult slotResult) {
		return AccessoriesSlotTypes.testPredicates(slotResult.slotContext(), slotResult.stack(),
			predicates);
	}
}
