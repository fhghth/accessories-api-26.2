package yuboobo.accessories.api;

import java.util.function.UnaryOperator;

import javax.annotation.Nonnull;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

/**
 * Data components for Accessories items and objects.
 */
public final class CuriosDataComponents {

	public static final DataComponentType<CurioAttributeModifiers> ATTRIBUTE_MODIFIERS =
		Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, AccessoriesResources.resource("attribute_modifiers"),
			DataComponentType.<CurioAttributeModifiers>builder()
				.persistent(CurioAttributeModifiers.CODEC)
				.networkSynchronized(CurioAttributeModifiers.STREAM_CODEC)
				.cacheEncoding()
				.build());

	/**
	 * Gets the data component for accessory attribute modifiers, attribute modifiers that are applied
	 * when in a specified accessory slot in the accessory inventory.
	 *
	 * @param stack The stack containing the data component.
	 * @return The data component for accessory attribute modifiers on the stack, or an empty instance
	 *     if none are found.
	 */
	@Nonnull
	public static CurioAttributeModifiers getCurioAttributeModifiersOrEmpty(ItemStack stack) {
		return stack.getOrDefault(ATTRIBUTE_MODIFIERS, CurioAttributeModifiers.EMPTY);
	}

	/**
	 * Updates the data component for accessory attribute modifiers, attribute modifiers that are
	 * applied when in a specified accessory slot in the accessory inventory.
	 *
	 * @param stack     The stack containing the data component.
	 * @param modifiers The attribute modifiers to add to the stack.
	 */
	public static void updateCurioAttributeModifiers(ItemStack stack,
													 CurioAttributeModifiers modifiers) {
		updateCurioAttributeModifiers(stack, curioAttributeModifiers -> {
			CurioAttributeModifiers result = curioAttributeModifiers;

			for (CurioAttributeModifiers.Entry modifier : modifiers.modifiers()) {
				result = result.withModifierAdded(modifier.attributeHolder(),
					modifier.modifier(),
					modifier.slotType());
			}
			return result;
		});
	}

	/**
	 * Updates the data component for accessory attribute modifiers, attribute modifiers that are
	 * applied when in a specified accessory slot in the accessory inventory.
	 *
	 * @param stack     The stack containing the data component.
	 * @param attribute The attribute to apply the attribute modifier on.
	 * @param modifier  The attribute modifier to apply.
	 * @param slotIds   The slot id(s) that need to match the slot in order to apply the modifier.
	 */
	public static void updateCurioAttributeModifiers(ItemStack stack,
													 Holder<Attribute> attribute,
													 AttributeModifier modifier,
													 String... slotIds) {
		updateCurioAttributeModifiers(stack, curioAttributeModifiers -> {
			CurioAttributeModifiers result = curioAttributeModifiers;
			result = result.withModifierAdded(attribute, modifier,
				yuboobo.accessories.api.common.slot.SlotTypePredicate.builder()
					.withId(slotIds).build());
			return result;
		});
	}

	/**
	 * Updates the data component for accessory attribute modifiers, attribute modifiers that are
	 * applied when in a specified accessory slot in the accessory inventory.
	 *
	 * @param stack   The stack containing the data component.
	 * @param updater The updater function to apply onto the existing data component, or an empty one
	 *                if none exist.
	 */
	public static void updateCurioAttributeModifiers(ItemStack stack,
													 UnaryOperator<CurioAttributeModifiers> updater) {
		stack.update(ATTRIBUTE_MODIFIERS, CurioAttributeModifiers.EMPTY, updater);
	}
}
