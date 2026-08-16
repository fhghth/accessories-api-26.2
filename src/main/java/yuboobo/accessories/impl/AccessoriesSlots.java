package yuboobo.accessories.impl;

import com.google.common.collect.ImmutableMap;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import yuboobo.accessories.api.AccessoriesResources;
import yuboobo.accessories.api.AccessoriesSlotTypes;
import yuboobo.accessories.api.AccessoriesTags;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.type.ISlotType;
import yuboobo.accessories.common.data.AccessoriesSlotResources;

public class AccessoriesSlots {

	private static final Map<Identifier, BiPredicate<SlotContext, ItemStack>> PREDICATES =
		new ConcurrentHashMap<>();

	private static AccessoriesSlotResources getSidedSlots(boolean isClient) {
		return isClient ? AccessoriesSlotResources.CLIENT : AccessoriesSlotResources.SERVER;
	}

	public static Map<String, ISlotType> getSlotTypes(boolean isClient) {
		return getSidedSlots(isClient).getSlots();
	}

	public static Map<String, ISlotType> getSlotTypes(LivingEntity livingEntity) {
		return getSidedSlots(livingEntity.level().isClientSide()).getEntitySlots(
			livingEntity.getType());
	}

	public static Map<String, ISlotType> getSlotTypes(EntityType<?> entityType, boolean isClient) {
		return getSidedSlots(isClient).getEntitySlots(entityType);
	}

	public static Map<String, ISlotType> getSlotTypes(ItemStack stack, boolean isClient) {
		Map<String, ISlotType> results = new TreeMap<>();

		for (ISlotType value : getSidedSlots(isClient).getSlots().values()) {
			String key = value.getId();

			if (value.isItemValid(new SlotContext(key, null, 0, false, true), stack)) {
				results.put(key, value);
			}
		}

		if (!stack.is(AccessoriesTags.GENERIC_EXCLUSIONS) && !results.isEmpty()) {
			String key = AccessoriesSlotTypes.Preset.CURIO.id();
			ISlotType curio = ISlotType.get(key);

			if (curio != null) {
				results.put(key, curio);
			}
		}
		return results;
	}

	public static Map<String, ISlotType> getSlotTypes(ItemStack stack, LivingEntity livingEntity) {
		Map<String, ISlotType> results = new TreeMap<>();
		Map<String, ISlotType> slots = getSlotTypes(livingEntity);

		for (Map.Entry<String, ISlotType> entry : slots.entrySet()) {
			ISlotType value = entry.getValue();

			if (value.isItemValid(new SlotContext(entry.getKey(), livingEntity, 0, false, true), stack)) {
				results.put(entry.getKey(), value);
			}
		}

		if (!stack.is(AccessoriesTags.GENERIC_EXCLUSIONS) && !results.isEmpty()) {
			String key = AccessoriesSlotTypes.Preset.CURIO.id();
			ISlotType curio = ISlotType.get(key);

			if (curio != null) {
				results.put(key, curio);
			}
		}
		return results;
	}

	public static void registerPredicate(Identifier resourceLocation,
										 BiPredicate<SlotContext, ItemStack> predicate) {
		PREDICATES.put(resourceLocation, predicate);
	}

	public static BiPredicate<SlotContext, ItemStack> getPredicate(Identifier resourceLocation) {
		return PREDICATES.get(resourceLocation);
	}

	public static Map<Identifier, BiPredicate<SlotContext, ItemStack>> getPredicates() {
		return ImmutableMap.copyOf(PREDICATES);
	}

	static {
		PREDICATES.put(AccessoriesResources.resource("all"), (ctx, stack) -> true);
		PREDICATES.put(AccessoriesResources.resource("none"), (ctx, stack) -> false);
		PREDICATES.put(AccessoriesResources.resource("tag"),
			(ctx, stack) -> {
				String id = ctx.identifier();
				TagKey<Item> tag1 =
					TagKey.create(net.minecraft.core.registries.Registries.ITEM,
						AccessoriesResources.resource(id));
				return stack.is(tag1) || stack.is(AccessoriesTags.CURIO);
			});
	}
}
