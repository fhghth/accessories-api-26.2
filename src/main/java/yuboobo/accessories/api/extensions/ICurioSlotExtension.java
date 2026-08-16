package yuboobo.accessories.api.extensions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import yuboobo.accessories.api.SlotContext;

/**
 * Additional behavior for accessory slots.
 */
public interface ICurioSlotExtension {

	ICurioSlotExtension DEFAULT = new ICurioSlotExtension() {
	};

	Map<String, ICurioSlotExtension> EXTENSIONS = new HashMap<>();

	/**
	 * Gets the current {@link ICurioSlotExtension} instance associated with a given slot
	 * identifier, or a default non-operational instance if none is found.
	 */
	static ICurioSlotExtension from(String id) {
		ICurioSlotExtension extension = EXTENSIONS.get(id);
		return extension != null ? extension : DEFAULT;
	}

	/**
	 * Registers an extension instance for a given slot identifier.
	 */
	static void register(String id, ICurioSlotExtension extension) {
		EXTENSIONS.put(id, extension);
	}

	/**
	 * Gets the {@link ItemStack} to display for a given {@link SlotContext}.
	 *
	 * <p>This is only fired on the logical client, and will override the rendering for the stack
	 * that is normally found in the inventory. This has no effect on the functionality of those
	 * stacks, only the rendering of the stack in the slot on the screen.
	 */
	default ItemStack getDisplayStack(SlotContext slotContext, ItemStack defaultStack) {
		return defaultStack;
	}

	/**
	 * Gets the tooltip to display for a given {@link SlotContext}.
	 *
	 * <p>This is only fired on the logical client, and will override the default tooltip for the
	 * slot which shows its localized name when the slot does not contain an item.
	 */
	default List<Component> getSlotTooltip(SlotContext slotContext, List<Component> originalTooltip,
										   TooltipFlag tooltipFlag) {
		return originalTooltip;
	}

	/**
	 * Gets the tooltip to display for a given {@link SlotContext}.
	 *
	 * @deprecated Replaced by {@link #getSlotTooltip(SlotContext, List, TooltipFlag)} with an extra
	 *     parameter for modifying or replacing the original tooltip.
	 */
	@Deprecated(forRemoval = true)
	default List<Component> getSlotTooltip(SlotContext slotContext, TooltipFlag tooltipFlag) {
		return List.of();
	}

	/**
	 * Gets the custom renderer data for a given {@link SlotContext}.
	 *
	 * @return The custom renderer instance, or {@code null} if there is none
	 */
	@Nullable
	default Object getCustomRenderer(SlotContext slotContext) {
		return null;
	}
}
