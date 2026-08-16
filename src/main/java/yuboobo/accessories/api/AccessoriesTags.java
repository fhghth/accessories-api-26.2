package yuboobo.accessories.api;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * Collection of tags used by Accessories.
 */
public final class AccessoriesTags {

	/**
	 * Items worn on the back, such as capes or backpacks.
	 */
	public static final TagKey<Item> BACK = createItemTag(AccessoriesSlotTypes.Preset.BACK);

	/**
	 * Items worn around the waist, such as belts or pouches.
	 */
	public static final TagKey<Item> BELT = createItemTag(AccessoriesSlotTypes.Preset.BELT);

	/**
	 * Items worn on the torso/chest, such as cloaks or shirts.
	 */
	public static final TagKey<Item> BODY = createItemTag(AccessoriesSlotTypes.Preset.BODY);

	/**
	 * Items worn around the wrist, such as bands or bracelets.
	 */
	public static final TagKey<Item> BRACELET = createItemTag(AccessoriesSlotTypes.Preset.BRACELET);

	/**
	 * Miscellaneous items that are not strongly associated with a specific body part or usage type.
	 */
	public static final TagKey<Item> CHARM = createItemTag(AccessoriesSlotTypes.Preset.CHARM);

	/**
	 * Universal items that are able to equip or be equipped into any slot type.
	 */
	public static final TagKey<Item> CURIO = createItemTag(AccessoriesSlotTypes.Preset.CURIO);

	/**
	 * Items worn on the feet, such as shoes or boots.
	 */
	public static final TagKey<Item> FEET = createItemTag(AccessoriesSlotTypes.Preset.FEET);

	/**
	 * Items worn on the hands, such as gloves or gauntlets.
	 */
	public static final TagKey<Item> HANDS = createItemTag(AccessoriesSlotTypes.Preset.HANDS);

	/**
	 * Items worn on top of the head, such as crowns or hats.
	 */
	public static final TagKey<Item> HEAD = createItemTag(AccessoriesSlotTypes.Preset.HEAD);

	/**
	 * Items worn around the neck, such as amulets or necklaces.
	 */
	public static final TagKey<Item> NECKLACE = createItemTag(AccessoriesSlotTypes.Preset.NECKLACE);

	/**
	 * Items worn on the fingers, such as rings.
	 */
	public static final TagKey<Item> RING = createItemTag(AccessoriesSlotTypes.Preset.RING);

	/**
	 * Items that are to be specifically excluded from being accepted by the universal curio slot.
	 */
	public static final TagKey<Item> GENERIC_EXCLUSIONS = createItemTag("generic_exclusions");

	/**
	 * Entity types that should be treated like players (including players themselves) for the
	 * purposes of accessory item classification, such as armor stands.
	 */
	public static final TagKey<EntityType<?>> PLAYER_LIKE = createEntityTypeTag("player_like");

	/**
	 * Creates an entity type tag key using the Accessories namespace.
	 *
	 * @param id The path for the tag.
	 * @return An entity type tag key.
	 */
	public static TagKey<EntityType<?>> createEntityTypeTag(String id) {
		return TagKey.create(Registries.ENTITY_TYPE, AccessoriesResources.resource(id));
	}

	/**
	 * Creates an item tag key using the Accessories namespace and associated with the given
	 * {@link AccessoriesSlotTypes.Preset}.
	 *
	 * <p>The path of each preset will be consistent with the result of
	 * {@link AccessoriesSlotTypes.Preset#id()}.
	 *
	 * @param preset The slot identifier
	 * @return An item tag key.
	 */
	public static TagKey<Item> createItemTag(AccessoriesSlotTypes.Preset preset) {
		return createItemTag(preset.id());
	}

	/**
	 * Creates an item tag key using the Accessories namespace.
	 *
	 * @param id The path for the tag.
	 * @return An item tag key.
	 */
	public static TagKey<Item> createItemTag(String id) {
		return TagKey.create(Registries.ITEM, AccessoriesResources.resource(id));
	}
}
