package yuboobo.accessories.common.capability;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.datafixers.util.Pair;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

import javax.annotation.Nonnull;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import yuboobo.accessories.api.AccessoriesResources;
import yuboobo.accessories.api.AccessoriesSlotTypes;
import yuboobo.accessories.api.SlotResult;
import yuboobo.accessories.api.type.ISlotType;
import yuboobo.accessories.api.type.inventory.ICurioStacksHandler;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;
import yuboobo.accessories.common.inventory.CurioStacksHandler;

public class CurioInventory {

	private final LivingEntity owner;

	Map<String, ICurioStacksHandler> curios = new LinkedHashMap<>();
	NonNullList<ItemStack> invalidStacks = NonNullList.create();
	Set<ICurioStacksHandler> updates = new HashSet<>();

	final Cache<String, Pair<Long, Optional<SlotResult>>> firstCurioCache =
		CacheBuilder.newBuilder().maximumSize(100).expireAfterWrite(1, TimeUnit.SECONDS).build();
	final Cache<String, Pair<Long, List<SlotResult>>> findCuriosCache =
		CacheBuilder.newBuilder().maximumSize(100).expireAfterWrite(1, TimeUnit.SECONDS).build();

	public CurioInventory(LivingEntity owner) {
		this.owner = owner;
	}

	public LivingEntity getOwner() {
		return this.owner;
	}

	public void resetInventory() {

		if (this.owner != null) {
			Map<ISlotType, ICurioStacksHandler> defaultInventory = this.createDefaultInventory();
			this.curios.clear();

			for (Map.Entry<ISlotType, ICurioStacksHandler> entry : defaultInventory.entrySet()) {
				this.curios.put(entry.getKey().getId(), entry.getValue());
			}
		}
	}

	private Map<ISlotType, ICurioStacksHandler> createDefaultInventory() {
		Map<ISlotType, ICurioStacksHandler> result = new TreeMap<>();
		Map<String, ISlotType> defaultAccessories =
			AccessoriesSlotTypes.getDefaultEntitySlotTypes(this.owner);

		for (Map.Entry<String, ISlotType> entry : defaultAccessories.entrySet()) {
			String id = entry.getKey();
			ISlotType slotType = entry.getValue();
			result.put(slotType, new CurioStacksHandler(this, id, slotType.getSize(),
				slotType.useNativeGui(), slotType.hasCosmetic(), slotType.canToggleRendering(),
				slotType.getDropRule()));
		}
		return result;
	}

	public Set<ICurioStacksHandler> getUpdatingInventories() {
		return this.updates;
	}

	public List<ItemStack> getDroppingStacks() {
		return this.invalidStacks;
	}

	private static final Identifier SIZE_SHIFT = AccessoriesResources.resource("size_shift");

	public void loadInventoryConfiguration() {
		Map<ISlotType, ICurioStacksHandler> defaultInventory = this.createDefaultInventory();
		SortedMap<ISlotType, ICurioStacksHandler> sortedCurios = new TreeMap<>(defaultInventory);

		for (Map.Entry<String, ICurioStacksHandler> entry : this.curios.entrySet()) {
			String id = entry.getKey();
			ISlotType slotType = AccessoriesSlotTypes.getSlotType(id,
				this.owner.level().isClientSide());
			ICurioStacksHandler prevStacksHandler = entry.getValue();

			if (slotType != null && defaultInventory.containsKey(slotType)) {
				ICurioStacksHandler curioStacksHandler = defaultInventory.get(slotType);

				// Allow size recalculation during migration: freshly created handlers
				// have dataLoaded=false, which would make update() a no-op and leave
				// the handler at size 0, so the item migration loop below would never
				// run and previously equipped items would be lost.
				if (curioStacksHandler instanceof CurioStacksHandler freshHandler) {
					freshHandler.setDataLoaded();
				}
				int defaultSize = curioStacksHandler.getSlots();
				int oldSize = prevStacksHandler.getSlots();
				curioStacksHandler.copyModifiers(prevStacksHandler);

				if (oldSize != defaultSize) {
					curioStacksHandler.addTransientModifier(
						new AttributeModifier(SIZE_SHIFT, oldSize - defaultSize,
							AttributeModifier.Operation.ADD_VALUE));
				}
				int index = 0;

				while (index < curioStacksHandler.getSlots()
					&& index < prevStacksHandler.getSlots()) {
					ItemStack prevStack = prevStacksHandler.getStacks().getStackInSlot(index);

					if (!prevStack.isEmpty()) {

						if (curioStacksHandler.getStacks().isItemValid(index, prevStack)) {
							curioStacksHandler.getStacks().setStackInSlot(index, prevStack);
						} else {
							this.invalidStacks.add(prevStack);
						}
					}
					ItemStack prevCosmetic =
						prevStacksHandler.getCosmeticStacks().getStackInSlot(index);

					if (!prevCosmetic.isEmpty()) {

						if (curioStacksHandler.getStacks().isItemValid(index, prevCosmetic)) {
							curioStacksHandler.getCosmeticStacks().setStackInSlot(index,
								prevStacksHandler.getCosmeticStacks().getStackInSlot(index));
						} else {
							this.invalidStacks.add(prevCosmetic);
						}
					}
					index++;
				}

				while (index < prevStacksHandler.getSlots()) {
					this.invalidStacks.add(prevStacksHandler.getStacks().getStackInSlot(index));
					this.invalidStacks.add(
						prevStacksHandler.getCosmeticStacks().getStackInSlot(index));
					index++;
				}
				sortedCurios.put(slotType, curioStacksHandler);

				for (int j = 0;
					 j < curioStacksHandler.getRenders().size()
						 && j < prevStacksHandler.getRenders().size();
					 j++) {
					curioStacksHandler.getRenders().set(j, prevStacksHandler.getRenders().get(j));
				}

				for (int j = 0;
					 j < curioStacksHandler.getActiveStates().size()
						 && j < prevStacksHandler.getActiveStates().size();
					 j++) {
					curioStacksHandler.getActiveStates()
						.set(j, prevStacksHandler.getActiveStates().get(j));
				}
			} else {
				IDynamicStackHandler stackHandler = prevStacksHandler.getStacks();
				IDynamicStackHandler cosmeticStackHandler = prevStacksHandler.getCosmeticStacks();

				for (int j = 0; j < stackHandler.getSlots(); j++) {
					ItemStack stack = stackHandler.getStackInSlot(j);

					if (!stack.isEmpty()) {
						this.invalidStacks.add(stack);
					}

					ItemStack cosmeticStack = cosmeticStackHandler.getStackInSlot(j);

					if (!cosmeticStack.isEmpty()) {
						this.invalidStacks.add(cosmeticStack);
					}
				}
			}
		}
		this.curios.clear();

		for (Map.Entry<ISlotType, ICurioStacksHandler> entry : sortedCurios.entrySet()) {
			ICurioStacksHandler stacksHandler = entry.getValue();

			if (stacksHandler instanceof CurioStacksHandler curioStacksHandler) {
				curioStacksHandler.setDataLoaded();
			}
			this.curios.put(entry.getKey().getId(), stacksHandler);
		}
	}

	public Map<String, ICurioStacksHandler> asMap() {
		return this.curios;
	}

	public void replace(Map<String, ICurioStacksHandler> curios) {
		this.curios.clear();
		this.curios.putAll(curios);
	}

	public CompoundTag serializeNBT(HolderLookup.Provider provider) {
		CompoundTag tag = new CompoundTag();
		ListTag curiosList = new ListTag();

		for (ICurioStacksHandler stacks : this.curios.values()) {
			curiosList.add(stacks.serializeNBT(provider));
		}
		tag.put("Curios", curiosList);
		ListTag invalidList = new ListTag();

		for (ItemStack stack : this.invalidStacks) {
			ItemStack.CODEC.encodeStart(NbtOps.INSTANCE, stack).ifSuccess(invalidList::add);
		}
		tag.put("InvalidStacks", invalidList);
		return tag;
	}

	public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
		this.curios.clear();
		ListTag curiosList = tag.getListOrEmpty("Curios");

		if (curiosList.isEmpty()) {
			this.resetInventory();
			return;
		}

		for (Tag entry : curiosList) {

			if (entry instanceof CompoundTag compound) {
				String id = compound.getStringOr("Identifier", "");

				if (!id.isEmpty()) {
					ICurioStacksHandler stacks = new CurioStacksHandler(this, id);
					stacks.deserializeNBT(provider, compound);
					this.curios.put(id, stacks);
				}
			}
		}
		this.invalidStacks = NonNullList.create();

		for (Tag entry : tag.getListOrEmpty("InvalidStacks")) {
			ItemStack.CODEC.decode(NbtOps.INSTANCE, entry)
				.ifSuccess(pair -> this.invalidStacks.add(pair.getFirst()));
		}
	}
}
