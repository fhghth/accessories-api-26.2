package yuboobo.accessories.common.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nonnull;

import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.inventory.Slot;
import net.minecraft.resources.Identifier;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.AccessoriesSlotTypes;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.extensions.ICurioSlotExtension;
import yuboobo.accessories.api.mixin.AccessorEntity;
import yuboobo.accessories.api.type.ICurioSlot;
import yuboobo.accessories.api.type.ISlotType;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;

public class CurioSlot extends Slot implements ICurioSlot {

	private final String identifier;
	private final Player player;
	private final IDynamicStackHandler handler;
	private final ICurioSlotExtension extension;

	private final NonNullList<Boolean> renderStatuses;
	private final boolean canToggleRender;
	private final List<Boolean> activeStatuses;
	private final boolean isCosmetic;
	private final Identifier icon;

	public CurioSlot(
		Player player,
		IDynamicStackHandler handler,
		int index,
		String identifier,
		int xPosition,
		int yPosition,
		NonNullList<Boolean> renders,
		List<Boolean> actives,
		boolean canToggleRender,
		boolean isCosmetic) {
		super(createContainer(handler), index, xPosition, yPosition);
		this.identifier = identifier;
		this.handler = handler;
		this.renderStatuses = renders;
		this.activeStatuses = actives;
		this.player = player;
		this.canToggleRender = canToggleRender;
		ISlotType slotType = AccessoriesSlotTypes.getSlotType(identifier);
		this.icon = slotType != null ? slotType.getIcon() : null;
		this.extension = ICurioSlotExtension.from(identifier);
		this.isCosmetic = isCosmetic;
	}

	/**
	 * Since Minecraft 26.2 the base {@link Slot#mayPlace(ItemStack)} no longer consults
	 * {@link Container#canPlaceItem(int, ItemStack)}, so slot validation must be
	 * re-implemented here to keep accessories out of slots they are not valid for.
	 *
	 * <p>Note: {@link Slot#index} is the menu-wide slot index assigned by
	 * {@code AbstractContainerMenu.addSlot}, so the handler-relative index must come
	 * from {@link #getContainerSlot()}.
	 */
	@Override
	public boolean mayPlace(ItemStack stack) {
		return this.handler.isItemValid(this.getContainerSlot(), stack);
	}

	@Override
	@Nonnull
	public Identifier getNoItemIcon() {
		return this.icon != null ? this.icon : super.getNoItemIcon();
	}

	public boolean canToggleRender() {
		return this.canToggleRender;
	}

	public boolean isActiveState() {
		return this.activeStatuses.size() > this.getContainerSlot()
			&& this.activeStatuses.get(this.getContainerSlot());
	}

	public boolean isCosmetic() {
		return this.isCosmetic;
	}

	@Override
	public ICurioSlotExtension getSlotExtension() {
		return this.extension;
	}

	@Override
	public SlotContext getSlotContext() {
		return new SlotContext(identifier, player, this.getContainerSlot(), isCosmetic,
			isCosmetic || this.getRenderStatus());
	}

	public boolean getRenderStatus() {

		if (!this.canToggleRender) {
			return true;
		}
		return this.renderStatuses.size() > this.getContainerSlot()
			&& this.renderStatuses.get(this.getContainerSlot());
	}

	@SuppressWarnings("removal")
	public List<Component> getSlotTooltip(TooltipFlag tooltipFlag) {
		List<Component> tooltip = new ArrayList<>();
		List<Component> oldTooltipCall = this.extension.getSlotTooltip(
			this.getSlotContext(), tooltipFlag);

		if (!oldTooltipCall.isEmpty()) {
			return oldTooltipCall;
		}
		tooltip.add(
			Component.translatableWithFallback("curios.identifier." + this.identifier,
				this.identifier.substring(0, 1).toUpperCase(Locale.ROOT)
					+ this.identifier.substring(1).toLowerCase(Locale.ROOT)));

		if (this.isCosmetic) {
			tooltip.add(Component.translatable("curios.cosmetic").withStyle(ChatFormatting.LIGHT_PURPLE));
		}

		if (!this.isActiveState()) {
			tooltip.add(Component.translatable("curios.tooltip.inactive").withStyle(ChatFormatting.RED));
		}
		tooltip = this.extension.getSlotTooltip(this.getSlotContext(), tooltip, tooltipFlag);
		return tooltip;
	}

	@Override
	public void set(@Nonnull ItemStack stack) {
		ItemStack current = this.getItem();
		boolean flag = current.isEmpty() && stack.isEmpty();
		super.set(stack);

		if (!flag
			&& !ItemStack.matches(current, stack)
			&& !((AccessorEntity) this.player).getFirstTick()
			&& this.isActiveState()) {
			AccessoriesAPI.getCurio(stack).ifPresent(curio -> curio.onEquipFromUse(this.getSlotContext()));
		}
	}

	@Override
	public boolean allowModification(@Nonnull Player pPlayer) {
		return true;
	}

	@Override
	public String getId() {
		return this.identifier;
	}

	private static Container createContainer(IDynamicStackHandler handler) {
		return new Container() {

			@Override
			public int getContainerSize() {
				return handler.getSlots();
			}

			@Override
			public boolean isEmpty() {
				return false;
			}

			@Override
			public ItemStack getItem(int slot) {
				return handler.getStackInSlot(slot);
			}

			@Override
			public boolean canPlaceItem(int slot, ItemStack stack) {
				return handler.isItemValid(slot, stack);
			}

			@Override
			public ItemStack removeItem(int slot, int amount) {
				ItemStack stack = handler.getStackInSlot(slot);

				if (stack.isEmpty()) {
					return ItemStack.EMPTY;
				}
				return stack.split(amount);
			}

			@Override
			public ItemStack removeItemNoUpdate(int slot) {
				ItemStack stack = handler.getStackInSlot(slot);
				handler.setStackInSlot(slot, ItemStack.EMPTY);
				return stack;
			}

			@Override
			public void setItem(int slot, ItemStack stack) {
				handler.setStackInSlot(slot, stack);
			}

			@Override
			public void setChanged() {

			}

			@Override
			public boolean stillValid(Player player) {
				return true;
			}

			@Override
			public void clearContent() {
				handler.setStackInSlot(this.getContainerSize() - 1, ItemStack.EMPTY);
			}
		};
	}
}
