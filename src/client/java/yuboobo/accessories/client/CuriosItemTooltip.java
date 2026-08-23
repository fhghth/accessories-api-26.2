package yuboobo.accessories.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;

import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.AccessoriesSlotTypes;
import yuboobo.accessories.api.AccessoriesTags;
import yuboobo.accessories.api.SlotAttribute;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.type.ISlotType;
import yuboobo.accessories.api.type.capability.ICurioItem;

/**
 * Client-side item tooltip injection, mirroring Curios' {@code CuriosClientEvents}: items that
 * can be worn as accessories display the slots they fit into, followed by the attribute
 * modifiers granted per slot (e.g. "Slot: Ring" and "When worn as ring: +2 Speed").
 */
public final class CuriosItemTooltip {

	private static final ItemAttributeModifiers.Display DEFAULT_DISPLAY =
		ItemAttributeModifiers.Display.attributeModifiers();

	private CuriosItemTooltip() {
	}

	public static void register() {
		ItemTooltipCallback.EVENT.register(CuriosItemTooltip::onItemTooltip);
	}

	private static void onItemTooltip(ItemStack stack, Item.TooltipContext context,
									  TooltipFlag tooltipFlag, List<Component> tooltip) {

		if (stack.isEmpty() || tooltip.isEmpty()) {
			return;
		}
		Map<String, ISlotType> slots = AccessoriesAPI.getItemStackSlots(stack, true);

		if (slots.isEmpty()) {
			return;
		}
		List<String> slotIds = new ArrayList<>(slots.keySet());
		String curio = AccessoriesSlotTypes.Preset.CURIO.id();

		if (slotIds.contains(curio)) {

			if (stack.is(AccessoriesTags.CURIO)) {
				slotIds = new ArrayList<>(List.of(curio));
			} else {
				slotIds.remove(curio);
			}
		}

		if (slotIds.isEmpty()) {
			return;
		}
		MutableComponent slotsTooltip = Component.translatable("curios.tooltip.slot").append(" ")
			.withStyle(ChatFormatting.GOLD);

		for (int i = 0; i < slotIds.size(); i++) {
			String id = slotIds.get(i);
			MutableComponent type = Component.translatableWithFallback("curios.identifier." + id,
				capitalize(id));

			if (i < slotIds.size() - 1) {
				type = type.append(", ");
			}
			type = type.withStyle(ChatFormatting.YELLOW);
			slotsTooltip.append(type);
		}
		List<Component> toAdd = new ArrayList<>(1);
		toAdd.add(slotsTooltip);
		tooltip.addAll(1, AccessoriesAPI.getCurio(stack)
			.map(curioInstance -> curioInstance.getSlotsTooltip(toAdd, context))
			.orElse(toAdd));
		List<Component> attributesTooltip = getAttributesTooltip(stack, slotIds);
		tooltip.addAll(AccessoriesAPI.getCurio(stack)
			.map(curioInstance -> curioInstance.getAttributesTooltip(attributesTooltip, context))
			.orElse(attributesTooltip));
	}

	private static List<Component> getAttributesTooltip(ItemStack stack, List<String> slotIds) {
		TooltipDisplay tooltipDisplay =
			stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);

		if (!tooltipDisplay.shows(DataComponents.ATTRIBUTE_MODIFIERS)
			|| !ICurioItem.getAttributeModifiers(stack).showInTooltip()) {
			return List.of();
		}
		List<Component> attributesTooltip = new ArrayList<>();
		Player player = Minecraft.getInstance().player;

		for (String id : slotIds) {
			SlotContext slotContext = new SlotContext(id, player, 0, false, true);
			Multimap<Holder<Attribute>, AttributeModifier> attributes = LinkedHashMultimap.create();
			ICurioItem.forEachModifier(stack, slotContext, attributes::put);

			if (attributes.isEmpty()) {
				continue;
			}
			attributesTooltip.add(Component.empty());
			attributesTooltip.add(Component.translatableWithFallback("curios.modifiers." + id,
				capitalize(id)).withStyle(ChatFormatting.GOLD));
			attributes.forEach((attribute, modifier) -> {

				if (attribute.value() instanceof SlotAttribute slotAttribute) {
					attributesTooltip.add(getSlotAttributeLine(slotAttribute, modifier));
				} else {
					DEFAULT_DISPLAY.apply(attributesTooltip::add, player, attribute, modifier);
				}
			});
		}
		return attributesTooltip;
	}

	private static Component getSlotAttributeLine(SlotAttribute slotAttribute,
												  AttributeModifier modifier) {
		double value = modifier.amount();
		String key = value > 0 ? "curios.modifiers.slots.plus" : "curios.modifiers.slots.take";

		if (Math.abs(value) > 1) {
			key += ".multiple";
		}
		Component slotName = Component.translatableWithFallback(
			"curios.identifier." + slotAttribute.id(), capitalize(slotAttribute.id()));
		return Component.translatable(key,
				ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(value), slotName)
			.withStyle(slotAttribute.getStyle(value > 0));
	}

	private static String capitalize(String id) {
		return id.substring(0, 1).toUpperCase(Locale.ROOT)
			+ id.substring(1).toLowerCase(Locale.ROOT);
	}
}
