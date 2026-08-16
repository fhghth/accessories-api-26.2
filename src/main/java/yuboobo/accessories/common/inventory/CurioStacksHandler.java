package yuboobo.accessories.common.inventory;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import javax.annotation.Nonnull;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.SlotAttribute;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.common.DropRule;
import yuboobo.accessories.api.type.capability.ICurioItem;
import yuboobo.accessories.api.type.inventory.ICurioStacksHandler;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;
import yuboobo.accessories.common.capability.CurioInventory;

public class CurioStacksHandler implements ICurioStacksHandler {

	private final CurioInventory curioInventory;
	private final String identifier;
	private final Map<Identifier, AttributeModifier> modifiers = new HashMap<>();
	private final Map<Identifier, AttributeModifier> persistentModifiers = new HashMap<>();
	private final Multimap<AttributeModifier.Operation, AttributeModifier> modifiersByOperation =
		HashMultimap.create();

	private int baseSize;
	private final IDynamicStackHandler stackHandler;
	private final IDynamicStackHandler cosmeticStackHandler;
	private boolean visible;
	private boolean cosmetic;
	private boolean canToggleRender;
	private DropRule dropRule;
	private boolean update;
	private NonNullList<Boolean> renderHandler;
	private NonNullList<Boolean> activeStates;
	private NonNullList<Boolean> previousActiveStates;

	private boolean dataLoaded = false;

	public CurioStacksHandler(CurioInventory curioInventory, String identifier) {
		this(curioInventory, identifier, 1, true, false, true, DropRule.DEFAULT);
	}

	public CurioStacksHandler(CurioInventory curioInventory, String identifier, int size,
							  boolean visible, boolean cosmetic, boolean canToggleRender,
							  DropRule dropRule) {
		this.baseSize = size;
		this.visible = visible;
		this.cosmetic = cosmetic;
		this.curioInventory = curioInventory;
		this.identifier = identifier;
		this.canToggleRender = canToggleRender;
		this.dropRule = dropRule;
		this.renderHandler = NonNullList.withSize(size, true);
		this.activeStates = NonNullList.withSize(size, true);
		this.previousActiveStates = NonNullList.withSize(size, true);
		this.stackHandler = new DynamicStackHandler(size,
			(index) -> new SlotContext(identifier, curioInventory.getOwner(), index, false,
				this.getRenders().get(index)));
		this.cosmeticStackHandler = new DynamicStackHandler(size,
			(index) -> new SlotContext(identifier, curioInventory.getOwner(), index, true,
				this.getRenders().get(index)));
	}

	@Override
	public IDynamicStackHandler getStacks() {
		this.update();
		return this.stackHandler;
	}

	@Override
	public IDynamicStackHandler getCosmeticStacks() {
		this.update();
		return this.cosmeticStackHandler;
	}

	@Override
	public NonNullList<Boolean> getRenders() {
		this.update();
		return this.renderHandler;
	}

	@Override
	public NonNullList<Boolean> getActiveStates() {
		this.update();
		return this.activeStates;
	}

	@Override
	public void updateActiveState(int index) {
		this.update();
		LivingEntity livingEntity = this.curioInventory.getOwner();

		if (livingEntity != null && !livingEntity.level().isClientSide()) {

			if (this.activeStates.size() <= index) {
				return;
			}
			boolean current = this.activeStates.get(index);
			boolean previous = this.previousActiveStates.get(index);

			if (current == previous) {
				return;
			}

			if (!previous) {
				activateSlot(index);
			} else {
				deactivateSlot(index);
			}
		}
	}

	private void deactivateSlot(int index) {
		this.previousActiveStates.set(index, false);
		LivingEntity livingEntity = this.curioInventory.getOwner();
		NonNullList<Boolean> renderStates = this.getRenders();
		SlotContext slotContext = new SlotContext(identifier, livingEntity, index, false,
			renderStates.size() > index && renderStates.get(index));
		IDynamicStackHandler stacks = this.getStacks();
		ItemStack stack = stacks.getStackInSlot(index);
		AttributeMap attributeMap = livingEntity.getAttributes();

		if (!stack.isEmpty()) {
			ICurioItem.forEachModifier(stack, slotContext, (attributeHolder, attributeModifier) -> {
				if (attributeHolder.value() instanceof SlotAttribute slotAttribute
					&& slotAttribute.id().equals(this.identifier)) {
					this.removeModifier(attributeModifier.id());
				} else {
					AttributeInstance instance = attributeMap.getInstance(attributeHolder);

					if (instance != null) {
						instance.removeModifier(attributeModifier);
					}
				}
			});
			AccessoriesAPI.getCurio(stack).ifPresent(curio -> curio.onUnequip(slotContext, stack));
		}
	}

	private void activateSlot(int index) {
		this.previousActiveStates.set(index, true);
		LivingEntity livingEntity = this.curioInventory.getOwner();
		NonNullList<Boolean> renderStates = this.getRenders();
		SlotContext slotContext = new SlotContext(identifier, livingEntity, index, false,
			renderStates.size() > index && renderStates.get(index));
		IDynamicStackHandler stacks = this.getStacks();
		ItemStack stack = stacks.getStackInSlot(index);
		AttributeMap attributeMap = livingEntity.getAttributes();

		if (!stack.isEmpty()) {
			ICurioItem.forEachModifier(stack, slotContext, (attributeHolder, attributeModifier) -> {
				if (attributeHolder.value() instanceof SlotAttribute slotAttribute
					&& slotAttribute.id().equals(this.identifier)) {
					this.addTransientModifier(new AttributeModifier(attributeModifier.id(),
						attributeModifier.amount(), attributeModifier.operation()));
				} else {
					AttributeInstance instance = attributeMap.getInstance(attributeHolder);

					if (instance != null) {
						instance.addOrUpdateTransientModifier(attributeModifier);
					}
				}
			});
			AccessoriesAPI.getCurio(stack).ifPresent(curio -> curio.onEquip(slotContext, ItemStack.EMPTY));
		}
	}

	@Override
	public boolean canToggleRendering() {
		return this.canToggleRender;
	}

	@Override
	public DropRule getDropRule() {
		return this.dropRule;
	}

	@Override
	public int getSlots() {
		this.update();
		return this.stackHandler.getSlots();
	}

	@Override
	public int getBaseSize() {
		return this.baseSize;
	}

	@Override
	public boolean isVisible() {
		return this.visible;
	}

	@Override
	public boolean hasCosmetic() {
		return this.cosmetic;
	}

	@Override
	public CompoundTag serializeNBT(HolderLookup.Provider provider) {
		CompoundTag tag = new CompoundTag();
		tag.putString("Identifier", this.getIdentifier());
		tag.putInt("BaseSize", this.getBaseSize());
		tag.putInt("Size", this.getSlots());
		tag.put("Stacks", this.getStacks().serializeNBT(provider));
		tag.put("Cosmetics", this.getCosmeticStacks().serializeNBT(provider));
		tag.put("Renders", booleanListToNBT(this.getRenders()));
		tag.put("ActiveStates", booleanListToNBT(this.getActiveStates()));
		tag.putBoolean("Cosmetic", this.hasCosmetic());
		tag.putBoolean("Visible", this.isVisible());
		tag.putBoolean("ToggleRender", this.canToggleRendering());
		tag.putString("DropRule", this.getDropRule().getSerializedName());
		ListTag permanentModifiers = new ListTag();

		for (AttributeModifier modifier : this.getPermanentModifiers()) {
			AttributeModifier.CODEC.encodeStart(NbtOps.INSTANCE, modifier)
				.ifSuccess(permanentModifiers::add);
		}
		tag.put("PermanentModifiers", permanentModifiers);
		return tag;
	}

	@Override
	public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
		this.baseSize = tag.getIntOr("BaseSize", this.getBaseSize());
		this.resize(tag.getIntOr("Size", this.getSlots()));

		if (tag.getCompound("Stacks").isPresent()) {
			this.getStacks().deserializeNBT(provider, tag.getCompound("Stacks").get());
		}

		if (tag.getCompound("Cosmetics").isPresent()) {
			this.getCosmeticStacks().deserializeNBT(provider, tag.getCompound("Cosmetics").get());
		}
		List<Boolean> renders = booleanListFromNBT(tag.getListOrEmpty("Renders"));
		List<Boolean> currentRenders = this.getRenders();

		for (int i = 0; i < renders.size() && i < currentRenders.size(); i++) {
			currentRenders.set(i, renders.get(i));
		}
		List<Boolean> activeStates = booleanListFromNBT(tag.getListOrEmpty("ActiveStates"));
		List<Boolean> currentActiveStates = this.getActiveStates();

		for (int i = 0; i < activeStates.size() && i < currentActiveStates.size(); i++) {
			currentActiveStates.set(i, activeStates.get(i));
		}
		this.cosmetic = tag.getBooleanOr("Cosmetic", this.hasCosmetic());
		this.visible = tag.getBooleanOr("Visible", this.isVisible());
		this.canToggleRender = tag.getBooleanOr("ToggleRender", this.canToggleRendering());
		String dropRule = tag.getStringOr("DropRule", this.getDropRule().getSerializedName());

		for (DropRule value : DropRule.values()) {

			if (value.getSerializedName().equalsIgnoreCase(dropRule)) {
				this.dropRule = value;
				break;
			}
		}
		ListTag permanentModifiers = tag.getListOrEmpty("PermanentModifiers");

		for (Tag modifierTag : permanentModifiers) {
			AttributeModifier.CODEC.decode(NbtOps.INSTANCE, modifierTag)
				.ifSuccess(pair -> this.addPermanentModifier(pair.getFirst()));
		}
		this.flagUpdate();
	}

	@Override
	public String getIdentifier() {
		return this.identifier;
	}

	@Override
	public CompoundTag getSyncTag() {
		CompoundTag tag = this.serializeNBT(this.curioInventory.getOwner().registryAccess());

		if (!this.modifiers.isEmpty()) {
			tag.remove("PermanentModifiers");
			ListTag modifiers = new ListTag();

			for (AttributeModifier modifier : this.modifiers.values()) {
				AttributeModifier.CODEC.encodeStart(NbtOps.INSTANCE, modifier)
					.ifSuccess(modifiers::add);
			}
			tag.put("Modifiers", modifiers);
		}
		return tag;
	}

	@Override
	public void applySyncTag(CompoundTag tag) {
		this.deserializeNBT(this.curioInventory.getOwner().registryAccess(), tag);
		this.modifiers.clear();
		this.persistentModifiers.clear();
		this.modifiersByOperation.clear();
		ListTag modifierTags = tag.getListOrEmpty("Modifiers");

		for (Tag modifierTag : modifierTags) {
			AttributeModifier.CODEC.decode(NbtOps.INSTANCE, modifierTag)
				.ifSuccess(pair -> this.addTransientModifier(pair.getFirst()));
		}
		this.flagUpdate();
		this.update();
	}

	@Override
	public void copyModifiers(ICurioStacksHandler other) {
		this.modifiers.clear();
		this.modifiersByOperation.clear();
		this.persistentModifiers.clear();
		other.getModifiers().forEach((uuid, modifier) -> this.addTransientModifier(modifier));

		for (AttributeModifier persistentModifier : other.getPermanentModifiers()) {
			this.addPermanentModifier(persistentModifier);
		}
		this.update();
	}

	@Override
	public Map<Identifier, AttributeModifier> getModifiers() {
		return this.modifiers;
	}

	@Override
	public Set<AttributeModifier> getPermanentModifiers() {
		return new HashSet<>(this.persistentModifiers.values());
	}

	@Override
	public Set<AttributeModifier> getCachedModifiers() {
		return new HashSet<>();
	}

	@Override
	public Collection<AttributeModifier> getModifiersByOperation(AttributeModifier.Operation operation) {
		return this.modifiersByOperation.get(operation);
	}

	@Override
	public void addTransientModifier(AttributeModifier modifier) {
		this.modifiers.put(modifier.id(), modifier);
		this.getModifiersByOperation(modifier.operation()).add(modifier);
		this.flagUpdate();
	}

	@Override
	public void addPermanentModifier(AttributeModifier modifier) {
		this.addTransientModifier(modifier);
		this.persistentModifiers.put(modifier.id(), modifier);
	}

	@Override
	public void removeModifier(Identifier id) {
		AttributeModifier modifier = this.modifiers.remove(id);

		if (modifier != null) {
			this.persistentModifiers.remove(modifier.id(), modifier);
			Collection<AttributeModifier> modifiers = this.getModifiersByOperation(modifier.operation());
			List<AttributeModifier> ops = new ArrayList<>(modifiers);

			for (AttributeModifier op : ops) {

				if (op.id().equals(id)) {
					modifiers.remove(op);
				}
			}
			this.flagUpdate();
		}
	}

	private void flagUpdate() {
		this.update = true;
		this.curioInventory.getUpdatingInventories().remove(this);
		this.curioInventory.getUpdatingInventories().add(this);
	}

	@Override
	public void clearModifiers() {
		Set<Identifier> ids = new HashSet<>(this.modifiers.keySet());

		for (Identifier id : ids) {
			this.removeModifier(id);
		}
	}

	@Override
	public void clearCachedModifiers() {
		// NO-OP
	}

	public void setDataLoaded() {
		this.dataLoaded = true;
	}

	@Override
	public void update() {

		if (this.dataLoaded) {
			boolean sizeUpdated = false;

			while (this.update) {
				this.update = false;
				double baseSize = this.baseSize;

				for (AttributeModifier mod :
					this.getModifiersByOperation(AttributeModifier.Operation.ADD_VALUE)) {
					baseSize += mod.amount();
				}
				double size = baseSize;

				for (AttributeModifier mod :
					this.getModifiersByOperation(AttributeModifier.Operation.ADD_MULTIPLIED_BASE)) {
					size += this.baseSize * mod.amount();
				}

				for (AttributeModifier mod :
					this.getModifiersByOperation(AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)) {
					size *= mod.amount();
				}
				size = Math.max(0, size);

				if (size != this.getSlots()) {
					this.resize((int) size);
					sizeUpdated = true;
				}
			}
		}
	}

	private void resize(int newSize) {
		int currentSize = this.getSlots();

		if (currentSize != newSize) {
			int change = newSize - currentSize;

			if (currentSize > newSize) {
				change = change * -1;
				this.loseStacks(this.stackHandler, identifier, change);
				this.stackHandler.shrink(change);
				this.cosmeticStackHandler.shrink(change);
				this.renderHandler = resizeBooleanList(this.renderHandler, newSize);
				this.activeStates = resizeBooleanList(this.activeStates, newSize);
				this.previousActiveStates = NonNullList.create();
				this.previousActiveStates.addAll(this.activeStates);
			} else {
				this.stackHandler.grow(change);
				this.cosmeticStackHandler.grow(change);
				this.renderHandler = resizeBooleanList(this.renderHandler, newSize);
				this.activeStates = resizeBooleanList(this.activeStates, newSize);
				this.previousActiveStates = NonNullList.create();
				this.previousActiveStates.addAll(this.activeStates);
			}
		}
	}

	private static NonNullList<Boolean> resizeBooleanList(NonNullList<Boolean> list, int newSize) {
		NonNullList<Boolean> newList = NonNullList.withSize(Math.max(0, newSize), true);

		for (int i = 0; i < newList.size() && i < list.size(); i++) {
			newList.set(i, list.get(i));
		}
		return newList;
	}

	private void loseStacks(IDynamicStackHandler stackHandler, String identifier, int amount) {
		List<ItemStack> drops = new ArrayList<>();

		for (int i = Math.max(0, stackHandler.getSlots() - amount);
			 i >= 0 && i < stackHandler.getSlots(); i++) {
			ItemStack stack = stackHandler.getStackInSlot(i);
			drops.add(stackHandler.getStackInSlot(i));
			LivingEntity entity = this.curioInventory.getOwner();
			SlotContext slotContext = new SlotContext(identifier, entity, i, false, this.visible);

			if (!stack.isEmpty()) {
				ICurioItem.forEachModifier(stack, slotContext, (attributeHolder, attributeModifier) -> {
					if (attributeHolder.value() instanceof SlotAttribute slotAttribute
						&& slotAttribute.id().equals(identifier)) {
						this.removeModifier(attributeModifier.id());
					} else {
						AttributeInstance instance = entity.getAttributes().getInstance(attributeHolder);

						if (instance != null) {
							instance.removeModifier(attributeModifier);
						}
					}
				});
				AccessoriesAPI.getCurio(stack)
					.ifPresent(curio -> curio.onUnequip(slotContext, ItemStack.EMPTY));
			}
			stackHandler.setStackInSlot(i, ItemStack.EMPTY);
		}
		drops.forEach(stack -> this.curioInventory.getDroppingStacks().add(stack));
	}

	private static ListTag booleanListToNBT(NonNullList<Boolean> list) {
		ListTag tag = new ListTag();

		for (Boolean value : list) {
			CompoundTag entry = new CompoundTag();
			entry.putBoolean("Value", value);
			tag.add(entry);
		}
		return tag;
	}

	private static List<Boolean> booleanListFromNBT(ListTag tag) {
		List<Boolean> list = new ArrayList<>();

		for (Tag entry : tag) {

			if (entry instanceof CompoundTag compound) {
				list.add(compound.getBooleanOr("Value", true));
			}
		}
		return list;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}

		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		CurioStacksHandler that = (CurioStacksHandler) o;
		return identifier.equals(that.identifier);
	}

	@Override
	public int hashCode() {
		return Objects.hash(identifier);
	}
}
