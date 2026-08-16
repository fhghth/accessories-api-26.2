package yuboobo.accessories.api.mixin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.annotation.Nullable;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import yuboobo.accessories.api.AccessoriesAPI;
import yuboobo.accessories.api.AccessoriesEntityExtras;
import yuboobo.accessories.api.AccessoriesSlotTypes;
import yuboobo.accessories.api.SlotAttribute;
import yuboobo.accessories.api.SlotContext;
import yuboobo.accessories.api.common.DropRule;
import yuboobo.accessories.api.type.ICuriosMenu;
import yuboobo.accessories.api.type.ISlotType;
import yuboobo.accessories.api.type.capability.ICurio;
import yuboobo.accessories.api.type.capability.ICurioItem;
import yuboobo.accessories.api.type.capability.ICuriosItemHandler;
import yuboobo.accessories.api.type.inventory.ICurioStacksHandler;
import yuboobo.accessories.api.type.inventory.IDynamicStackHandler;
import yuboobo.accessories.common.capability.CurioInventoryCapability;
import yuboobo.accessories.common.data.AccessoriesSlotResources;
import yuboobo.accessories.common.network.server.sync.SPacketSyncModifiers;
import yuboobo.accessories.common.network.server.sync.SPacketSyncStack;

@Mixin(LivingEntity.class)
public abstract class AccessoriesEntityMixin implements AccessoriesEntityExtras {

	@Unique
	@Nullable
	private ICuriosItemHandler accessories$curiosInventory;

	@Unique
	@Nullable
	private ItemStack accessories$previousEquippedItem;

	@Unique
	private LivingEntity accessories$self() {
		return (LivingEntity) (Object) this;
	}

	@Nullable
	@Override
	public ICuriosItemHandler accessories$getCuriosInventory() {

		if (this.accessories$curiosInventory == null) {
			this.accessories$curiosInventory = this.accessories$createCuriosInventory();
		}
		return this.accessories$curiosInventory;
	}

	@Override
	public void accessories$setCuriosInventory(@Nullable ICuriosItemHandler curiosInventory) {
		this.accessories$curiosInventory = curiosInventory;
	}

	@Unique
	@Nullable
	private ICuriosItemHandler accessories$createCuriosInventory() {
		boolean isClient = this.accessories$self().level().isClientSide();
		boolean dataLoaded = isClient
			? !AccessoriesSlotResources.CLIENT.getSlots().isEmpty()
			: AccessoriesSlotResources.SERVER != null
				&& !AccessoriesSlotResources.SERVER.getSlots().isEmpty();

		if (!dataLoaded
			|| AccessoriesSlotTypes.getDefaultEntitySlotTypes(this.accessories$self()).isEmpty()) {
			return null;
		}
		CurioInventoryCapability capability =
			new CurioInventoryCapability(this.accessories$self());
		capability.loadDatapacks();
		this.accessories$applyEquipmentModifiers(capability);
		return capability;
	}

	@Unique
	private void accessories$applyEquipmentModifiers(ICuriosItemHandler handler) {
		LivingEntity livingEntity = this.accessories$self();

		for (EquipmentSlot slot : EquipmentSlot.values()) {
			ItemStack stack = livingEntity.getItemBySlot(slot);

			if (!stack.isEmpty()) {
				Multimap<String, AttributeModifier> slotModifiers = HashMultimap.create();
				stack.forEachModifier(slot, (attribute, modifier) -> {
					if (attribute.value() instanceof SlotAttribute wrapper) {
						slotModifiers.putAll(wrapper.id(), Collections.singleton(modifier));
					}
				});
				handler.addTransientSlotModifiers(slotModifiers);
			}
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void accessories$addAdditionalSaveData(ValueOutput valueOutput, CallbackInfo ci) {

		if (this.accessories$curiosInventory != null
			&& !this.accessories$self().level().isClientSide()) {
			valueOutput.store("AccessoriesInventory", CompoundTag.CODEC,
				this.accessories$curiosInventory
					.serializeNBT(this.accessories$self().registryAccess()));
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void accessories$readAdditionalSaveData(ValueInput valueInput, CallbackInfo ci) {

		if (this.accessories$self().level().isClientSide()) {
			return;
		}
		Optional<CompoundTag> tag = valueInput.read("AccessoriesInventory", CompoundTag.CODEC);
		tag.ifPresent(compound -> {
			ICuriosItemHandler handler = this.accessories$getCuriosInventory();

			if (handler != null) {
				handler.deserializeNBT(valueInput.lookup(), compound);
			}
		});
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void accessories$tick(CallbackInfo ci) {
		LivingEntity livingEntity = this.accessories$self();
		ICuriosItemHandler handler = this.accessories$getCuriosInventory();

		if (handler == null) {
			return;
		}
		MinecraftServer server = livingEntity.level().getServer();

		if (server != null && !server.isDedicatedServer()
			&& AccessoriesSlotResources.CLIENT.getSlots().isEmpty()) {
			return;
		}
		handler.handleInvalidStacks();
		Map<String, ICurioStacksHandler> curios = handler.getCurios();

		for (Map.Entry<String, ICurioStacksHandler> entry : curios.entrySet()) {
			ICurioStacksHandler stacksHandler = entry.getValue();
			String identifier = entry.getKey();
			IDynamicStackHandler stackHandler = stacksHandler.getStacks();
			IDynamicStackHandler cosmeticStackHandler = stacksHandler.getCosmeticStacks();
			NonNullList<Boolean> renderStates = stacksHandler.getRenders();

			for (int i = 0; i < stacksHandler.getSlots(); i++) {
				stacksHandler.updateActiveState(i);
				NonNullList<Boolean> activeStates = stacksHandler.getActiveStates();
				boolean functional = activeStates.size() > i && activeStates.get(i);
				SlotContext slotContext = new SlotContext(identifier, livingEntity, i, false,
					renderStates.size() > i && renderStates.get(i));
				ItemStack stack = stackHandler.getStackInSlot(i);
				Optional<ICurio> currentCurio = AccessoriesAPI.getCurio(stack);

				if (functional && !stack.isEmpty()) {
					stack.inventoryTick(livingEntity.level(), livingEntity, null);
					currentCurio.ifPresent(curio -> curio.curioTick(slotContext));
				}

				if (!livingEntity.level().isClientSide()) {
					ItemStack prevStack = stackHandler.getPreviousStackInSlot(i);

					if (!ItemStack.matches(stack, prevStack)) {
						Optional<ICurio> prevCurio = AccessoriesAPI.getCurio(prevStack);

						if (functional) {
							boolean isStateChange = ItemStack.isSameItem(stack, prevStack);
							AttributeMap attributeMap = livingEntity.getAttributes();

							if (!prevStack.isEmpty()) {
								ICurioItem.forEachModifier(prevStack, slotContext,
									(attributeHolder, attributeModifier) -> {
										if (attributeHolder.value() instanceof SlotAttribute slotAttribute) {
											handler.removeSlotModifier(slotAttribute.id(),
												attributeModifier.id());
										} else {
											AttributeInstance instance =
												attributeMap.getInstance(attributeHolder);

											if (instance != null) {
												instance.removeModifier(attributeModifier);
											}
										}
									});

								if (!isStateChange) {
									prevCurio.ifPresent(curio -> curio.onUnequip(slotContext, stack));
								}
							}

							if (!stack.isEmpty()) {
								ICurioItem.forEachModifier(stack, slotContext,
									(attributeHolder, attributeModifier) -> {
										if (attributeHolder.value() instanceof SlotAttribute slotAttribute) {
											handler.addTransientSlotModifier(slotAttribute.id(),
												attributeModifier.id(), attributeModifier.amount(),
												attributeModifier.operation());
										} else {
											AttributeInstance instance =
												attributeMap.getInstance(attributeHolder);

											if (instance != null) {
												instance.addOrUpdateTransientModifier(
													attributeModifier);
											}
										}
									});

								if (isStateChange) {
									currentCurio.ifPresent(
										curio -> curio.onStateChange(slotContext, prevStack));
								} else {
									currentCurio.ifPresent(
										curio -> curio.onEquip(slotContext, prevStack));
								}
							}
						}
						stackHandler.setPreviousStackInSlot(i, stack.copy());

						// Keep the client-side mirrors of tracking players in sync with any
						// stack change (menu placements also arrive here after the fact).
						SPacketSyncStack syncStack = new SPacketSyncStack(livingEntity.getId(),
							identifier, i, stack.copy(),
							SPacketSyncStack.HandlerType.EQUIPMENT.ordinal(), new CompoundTag());
						PlayerLookup.tracking(livingEntity).forEach(
							trackingPlayer -> ServerPlayNetworking.send(trackingPlayer, syncStack));

						if (livingEntity instanceof ServerPlayer serverPlayer) {
							ServerPlayNetworking.send(serverPlayer, syncStack);
						}
					}
					ItemStack cosmeticStack = cosmeticStackHandler.getStackInSlot(i);
					ItemStack prevCosmeticStack = cosmeticStackHandler.getPreviousStackInSlot(i);

					if (!ItemStack.matches(cosmeticStack, prevCosmeticStack)) {
						cosmeticStackHandler.setPreviousStackInSlot(i, cosmeticStack.copy());
					}
				}
			}
		}

		if (!livingEntity.level().isClientSide()) {
			handler.clearCachedSlotModifiers();
			Set<ICurioStacksHandler> updates = handler.getUpdatingInventories();

			if (!updates.isEmpty()) {
				SPacketSyncModifiers syncModifiers =
					new SPacketSyncModifiers(livingEntity.getId(), updates);
				PlayerLookup.tracking(livingEntity).forEach(
					trackingPlayer -> ServerPlayNetworking.send(trackingPlayer, syncModifiers));

				if (livingEntity instanceof ServerPlayer serverPlayer) {
					ServerPlayNetworking.send(serverPlayer, syncModifiers);

					if (serverPlayer.containerMenu instanceof ICuriosMenu curiosMenu) {
						curiosMenu.resetSlots();
					}
				}
				updates.clear();
			}
		}
	}

	@Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
	private void accessories$dropAllDeathLoot(ServerLevel serverLevel, DamageSource damageSource,
											  CallbackInfo ci) {
		LivingEntity livingEntity = (LivingEntity) (Object) this;

		if (livingEntity.isSpectator() || this.accessories$curiosInventory == null) {
			return;
		}
		ICuriosItemHandler handler = this.accessories$curiosInventory;
		boolean keepInventory = livingEntity instanceof Player
			&& serverLevel.getGameRules().get(GameRules.KEEP_INVENTORY);
		boolean recentlyHit = livingEntity.getLastHurtByPlayerMemoryTime() > 0;
		List<ItemEntity> drops = new ArrayList<>();

		for (Map.Entry<String, ICurioStacksHandler> entry : handler.getCurios().entrySet()) {
			this.accessories$handleDrops(entry.getKey(), livingEntity, entry.getValue(), false,
				drops, keepInventory, damageSource, recentlyHit);
			this.accessories$handleDrops(entry.getKey(), livingEntity, entry.getValue(), true,
				drops, keepInventory, damageSource, recentlyHit);
		}
		drops.forEach(serverLevel::addFreshEntity);
	}

	@Unique
	private void accessories$handleDrops(String identifier, LivingEntity livingEntity,
										 ICurioStacksHandler stacksHandler, boolean cosmetic,
										 List<ItemEntity> drops, boolean keepInventory,
										 DamageSource damageSource, boolean recentlyHit) {
		NonNullList<Boolean> renders = stacksHandler.getRenders();
		IDynamicStackHandler stacks =
			cosmetic ? stacksHandler.getCosmeticStacks() : stacksHandler.getStacks();

		for (int i = 0; i < stacks.getSlots(); i++) {
			ItemStack stack = stacks.getStackInSlot(i);
			SlotContext slotContext = new SlotContext(identifier, livingEntity, i, cosmetic,
				renders.size() > i && renders.get(i));

			if (!stack.isEmpty()) {
				DropRule dropRule = AccessoriesAPI.getCurio(stack)
					.map(curio -> curio.getDropRule(slotContext, damageSource, recentlyHit))
					.orElse(DropRule.DEFAULT);

				if (dropRule == DropRule.DEFAULT) {
					ISlotType slotType = AccessoriesSlotTypes.getSlotType(identifier, false);

					if (slotType != null) {
						dropRule = slotType.getDropRule();
					}
				}

				if ((dropRule == DropRule.DEFAULT && keepInventory)
					|| dropRule == DropRule.ALWAYS_KEEP) {
					continue;
				}

				if (!EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)
					&& dropRule != DropRule.DESTROY) {
					drops.add(accessories$getDroppedItem(stack, livingEntity));
				}
				stacks.setStackInSlot(i, ItemStack.EMPTY);
			}
		}
	}

	@Unique
	private static ItemEntity accessories$getDroppedItem(ItemStack stack,
														 LivingEntity livingEntity) {
		double y = livingEntity.getY() - 0.30000001192092896D + livingEntity.getEyeHeight();
		ItemEntity item =
			new ItemEntity(livingEntity.level(), livingEntity.getX(), y, livingEntity.getZ(), stack);
		item.setPickUpDelay(40);
		float f = livingEntity.level().getRandom().nextFloat() * 0.5F;
		float f1 = livingEntity.level().getRandom().nextFloat() * ((float) Math.PI * 2F);
		item.setDeltaMovement((-Mth.sin(f1) * f), 0.20000000298023224D, (Mth.cos(f1) * f));
		return item;
	}

	@Inject(method = "setItemSlot", at = @At("HEAD"))
	private void accessories$setItemSlotHead(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {
		this.accessories$previousEquippedItem = this.accessories$self().getItemBySlot(slot);
	}

	@Inject(method = "setItemSlot", at = @At("TAIL"))
	private void accessories$setItemSlotTail(EquipmentSlot slot, ItemStack stack, CallbackInfo ci) {

		if (this.accessories$self().level().isClientSide()
			|| this.accessories$curiosInventory == null) {
			return;
		}
		ICuriosItemHandler handler = this.accessories$curiosInventory;
		ItemStack from = this.accessories$previousEquippedItem != null
			? this.accessories$previousEquippedItem : ItemStack.EMPTY;

		if (!from.isEmpty()) {
			Multimap<String, AttributeModifier> slotModifiers = HashMultimap.create();
			from.forEachModifier(slot, (attribute, modifier) -> {
				if (attribute.value() instanceof SlotAttribute wrapper) {
					slotModifiers.putAll(wrapper.id(), Collections.singleton(modifier));
				}
			});
			handler.removeSlotModifiers(slotModifiers);
		}

		if (!stack.isEmpty()) {
			Multimap<String, AttributeModifier> slotModifiers = HashMultimap.create();
			stack.forEachModifier(slot, (attribute, modifier) -> {
				if (attribute.value() instanceof SlotAttribute wrapper) {
					slotModifiers.putAll(wrapper.id(), Collections.singleton(modifier));
				}
			});
			handler.addTransientSlotModifiers(slotModifiers);
		}
	}
}
