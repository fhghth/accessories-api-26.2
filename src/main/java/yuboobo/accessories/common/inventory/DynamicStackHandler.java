package yuboobo.accessories.common.inventory;

import java.util.function.Function;

import javax.annotation.Nonnull;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;

public class DynamicStackHandler implements IDynamicStackHandler {

	protected NonNullList<ItemStack> stacks;
	protected NonNullList<ItemStack> previousStacks;
	protected Function<Integer, SlotContext> ctxBuilder;

	public DynamicStackHandler(int size, Function<Integer, SlotContext> ctxBuilder) {
		this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
		this.previousStacks = NonNullList.withSize(size, ItemStack.EMPTY);
		this.ctxBuilder = ctxBuilder;
	}

	@Override
	public void setStackInSlot(int slot, @Nonnull ItemStack stack) {
		this.validateSlotIndex(slot);
		this.stacks.set(slot, stack);
		this.onContentsChanged(slot);
	}

	@Nonnull
	@Override
	public ItemStack getStackInSlot(int slot) {
		this.validateSlotIndex(slot);
		return this.stacks.get(slot);
	}

	@Override
	public void setPreviousStackInSlot(int slot, @Nonnull ItemStack stack) {
		this.validateSlotIndex(slot);
		this.previousStacks.set(slot, stack);
		this.onContentsChanged(slot);
	}

	@Nonnull
	@Override
	public ItemStack getPreviousStackInSlot(int slot) {
		this.validateSlotIndex(slot);
		return this.previousStacks.get(slot);
	}

	@Override
	public int getSlots() {
		return this.stacks.size();
	}

	@Nonnull
	@Override
	public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {

		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}

		if (!this.isItemValid(slot, stack)) {
			return stack;
		}
		this.validateSlotIndex(slot);
		ItemStack existing = this.stacks.get(slot);

		int limit = this.getStackLimit(slot, stack);

		if (existing.isEmpty()) {
			int maxInsert = Math.min(stack.getCount(), limit);

			if (maxInsert <= 0) {
				return stack;
			}

			if (!simulate) {
				this.stacks.set(slot, stack.copyWithCount(maxInsert));
				this.onContentsChanged(slot);
			}
			ItemStack remainder = stack.copy();
			remainder.shrink(maxInsert);
			return remainder;
		} else {

			if (!ItemStack.isSameItemSameComponents(stack, existing)) {
				return stack;
			}
			int maxInsert = Math.min(stack.getCount(), limit - existing.getCount());

			if (maxInsert <= 0) {
				return stack;
			}

			if (!simulate) {
				existing.grow(maxInsert);
				this.onContentsChanged(slot);
			}
			ItemStack remainder = stack.copy();
			remainder.shrink(maxInsert);
			return remainder;
		}
	}

	@Nonnull
	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {

		if (amount <= 0) {
			return ItemStack.EMPTY;
		}
		this.validateSlotIndex(slot);
		ItemStack existing = this.stacks.get(slot);

		if (existing.isEmpty()) {
			return ItemStack.EMPTY;
		}
		SlotContext ctx = this.ctxBuilder.apply(slot);
		boolean isCreative = ctx.entity() instanceof Player player && player.isCreative();
		boolean originalResult = (existing.isEmpty()
			|| isCreative
			|| !existing.has(EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
			&& AccessoriesAPI.getCurio(existing).map(curio -> curio.canUnequip(ctx)).orElse(true);

		if (!originalResult) {
			return ItemStack.EMPTY;
		}
		int toExtract = Math.min(amount, existing.getMaxStackSize());

		if (existing.getCount() <= toExtract) {
			if (!simulate) {
				this.stacks.set(slot, ItemStack.EMPTY);
				this.onContentsChanged(slot);
			}
			return existing.copy();
		} else {

			if (!simulate) {
				existing.shrink(toExtract);
				this.onContentsChanged(slot);
			}
			return existing.copyWithCount(toExtract);
		}
	}

	@Override
	public int getSlotLimit(int slot) {
		return 1;
	}

	@Override
	public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
		SlotContext ctx = this.ctxBuilder.apply(slot);
		return AccessoriesAPI.isStackValid(ctx, stack)
			&& AccessoriesAPI.getCurio(stack).map(curio -> curio.canEquip(ctx)).orElse(true);
	}

	@Override
	public void grow(int amount) {
		this.stacks = getResizedList(this.stacks.size() + amount, this.stacks);
		this.previousStacks = getResizedList(this.previousStacks.size() + amount, this.previousStacks);
	}

	@Override
	public void shrink(int amount) {
		this.stacks = getResizedList(this.stacks.size() - amount, this.stacks);
		this.previousStacks = getResizedList(this.previousStacks.size() - amount,
			this.previousStacks);
	}

	protected void onContentsChanged(int slot) {

	}

	protected void validateSlotIndex(int slot) {

		if (slot < 0 || slot >= this.stacks.size()) {
			throw new RuntimeException("Slot " + slot + " not in valid range - [0," + this.stacks.size() + ")");
		}
	}

	protected int getStackLimit(int slot, @Nonnull ItemStack stack) {
		return Math.min(this.getSlotLimit(slot), stack.getMaxStackSize());
	}

	protected void onLoad() {

	}

	protected void setSize(int size) {
		this.stacks = getResizedList(size, this.stacks);
		this.previousStacks = getResizedList(size, this.previousStacks);
	}

	@Override
	public CompoundTag serializeNBT(HolderLookup.Provider provider) {
		ListTag nbtTagList = new ListTag();

		for (int i = 0; i < this.stacks.size(); i++) {

			if (!this.stacks.get(i).isEmpty()) {
				CompoundTag itemTag = new CompoundTag();
				itemTag.putInt("Slot", i);
				ItemStack.CODEC.encodeStart(NbtOps.INSTANCE, this.stacks.get(i))
					.ifSuccess(tag -> itemTag.put("Stack", tag));
				nbtTagList.add(itemTag);
			}
		}
		CompoundTag nbt = new CompoundTag();
		nbt.put("Items", nbtTagList);
		nbt.putInt("Size", this.stacks.size());
		return nbt;
	}

	@Override
	public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
		this.setSize(nbt.getIntOr("Size", this.stacks.size()));
		nbt.getListOrEmpty("Items").compoundStream().forEach(itemTags -> {
			int slot = itemTags.getIntOr("Slot", -1);

			if (slot >= 0 && slot < this.stacks.size()) {
				ItemStack[] stack = {ItemStack.EMPTY};
				Tag tag = itemTags.get("Stack");

				if (tag != null) {
					ItemStack.CODEC.decode(NbtOps.INSTANCE, tag).ifSuccess(s -> stack[0] = s.getFirst());
				}
				this.stacks.set(slot, stack[0]);
			}
		});
		this.onLoad();
	}

	private static NonNullList<ItemStack> getResizedList(int size, NonNullList<ItemStack> stacks) {
		NonNullList<ItemStack> newList = NonNullList.withSize(Math.max(0, size), ItemStack.EMPTY);

		for (int i = 0; i < newList.size() && i < stacks.size(); i++) {
			newList.set(i, stacks.get(i));
		}
		return newList;
	}
}
