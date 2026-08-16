package yuboobo.accessories.common.data;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.JsonOps;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;

import yuboobo.accessories.api.AccessoriesConstants;
import yuboobo.accessories.api.AccessoriesResources;
import yuboobo.accessories.api.AccessoriesTags;
import yuboobo.accessories.api.type.ISlotType;
import yuboobo.accessories.api.type.data.IEntitiesData;
import yuboobo.accessories.api.type.data.ISlotData;
import yuboobo.accessories.common.slot.SlotType;
import yuboobo.accessories.impl.AccessoriesCodecs;

public class AccessoriesSlotResources extends SimpleJsonResourceReloadListener<JsonElement>
	implements IdentifiableResourceReloadListener {

	private static final String FOLDER = "accessories";

	public static final Identifier ID = AccessoriesResources.resource("accessories_slots");

	@Nullable
	public static AccessoriesSlotResources SERVER;

	public static AccessoriesSlotResources CLIENT = new AccessoriesSlotResources();

	public static final StreamCodec<RegistryFriendlyByteBuf, AccessoriesSlotResources> STREAM_CODEC =
		StreamCodec.composite(
			ByteBufCodecs.map(
				HashMap::new,
				ByteBufCodecs.registry(Registries.ENTITY_TYPE),
				ByteBufCodecs.collection(HashSet::new, ByteBufCodecs.STRING_UTF8, 256)
			),
			accessoriesEntityResources -> {
				Map<EntityType<?>, Map<String, ISlotType>> map =
					accessoriesEntityResources.entitySlots;
				Map<EntityType<?>, Set<String>> result = new HashMap<>();

				for (Map.Entry<EntityType<?>, Map<String, ISlotType>> entry : map.entrySet()) {
					result.put(entry.getKey(), new HashSet<>(entry.getValue().keySet()));
				}
				return result;
			},
			ByteBufCodecs.map(
				HashMap::new,
				ByteBufCodecs.STRING_UTF8,
				AccessoriesCodecs.slotTypeStreamCodec()
			),
			AccessoriesSlotResources::getSlots,
			ByteBufCodecs.map(
				HashMap::new,
				ByteBufCodecs.STRING_UTF8,
				ByteBufCodecs.collection(HashSet::new, ByteBufCodecs.STRING_UTF8, 256)
			),
			AccessoriesSlotResources::getModsFromSlots,
			AccessoriesSlotResources::new);

	private RegistryAccess registryAccess;
	private Map<Identifier, JsonElement> pendingData = Map.of();
	private Map<String, ISlotType> slots = ImmutableMap.of();
	private Map<EntityType<?>, Map<String, ISlotType>> entitySlots = ImmutableMap.of();
	private Map<String, Set<String>> idToMods = ImmutableMap.of();

	public AccessoriesSlotResources() {
		super(ExtraCodecs.JSON, FileToIdConverter.json(FOLDER));
	}

	public AccessoriesSlotResources(RegistryAccess registryAccess) {
		super(ExtraCodecs.JSON, FileToIdConverter.json(FOLDER));
		this.registryAccess = registryAccess;
	}

	public AccessoriesSlotResources(Map<EntityType<?>, Set<String>> entitySlots,
									Map<String, ISlotType> slots,
									Map<String, Set<String>> idToMods) {
		super(ExtraCodecs.JSON, FileToIdConverter.json(FOLDER));
		this.slots = slots;
		Map<EntityType<?>, Map<String, ISlotType>> newEntitySlots = new LinkedHashMap<>();
		entitySlots.forEach((k, v) -> {
			Map<String, ISlotType> slotTypes =
				newEntitySlots.computeIfAbsent(k, k1 -> new HashMap<>());

			for (String s : v) {
				ISlotType slotType = slots.get(s);

				if (slotType != null) {
					slotTypes.put(s, slotType);
				}
			}
		});
		this.entitySlots = ImmutableMap.copyOf(newEntitySlots);
		this.idToMods = ImmutableMap.copyOf(idToMods);
	}

	@Override
	public Identifier getFabricId() {
		return ID;
	}

	@Override
	protected void apply(Map<Identifier, JsonElement> object,
						 @Nonnull ResourceManager resourceManager,
						 @Nonnull ProfilerFiller profiler) {
		Map<Identifier, JsonElement> sorted = new TreeMap<>((o1, o2) -> {
			String s1 = o1.getNamespace();
			String s2 = o2.getNamespace();

			if (s1.equals(AccessoriesConstants.MOD_ID) && !s2.equals(AccessoriesConstants.MOD_ID)) {
				return -1;
			} else if (s2.equals(AccessoriesConstants.MOD_ID) && !s1.equals(AccessoriesConstants.MOD_ID)) {
				return 1;
			} else {
				return o1.compareTo(o2);
			}
		});
		sorted.putAll(object);
		this.pendingData = sorted;
	}

	public void populateData() {

		if (this.registryAccess == null) {
			return;
		}
		Map<String, SlotType.Builder> slotMap = new HashMap<>();
		Map<EntityType<?>, ImmutableSet.Builder<String>> entityMap = new HashMap<>();
		Map<String, ImmutableSet.Builder<String>> modMap = new HashMap<>();
		HolderLookup.RegistryLookup<EntityType<?>> registry =
			this.registryAccess.lookupOrThrow(Registries.ENTITY_TYPE);

		// First parse through the slot data files
		for (Map.Entry<Identifier, JsonElement> entry : this.pendingData.entrySet()) {

			if (!entry.getKey().getPath().startsWith("slots")) {
				continue;
			}
			String namespace = entry.getKey().getNamespace();
			String id = entry.getKey().getPath().substring("slots/".length());
			ISlotData.Entry.CODEC.decode(
					this.registryAccess.createSerializationContext(JsonOps.INSTANCE), entry.getValue())
				.ifSuccess(pair -> {
					ISlotData.Entry slotDataEntry = pair.getFirst();
					slotDataEntry.entities().ifPresent(entities -> {
						List<EntityType<?>> list = getEntitiesFromEither(registry, entities);

						for (EntityType<?> entityType : list) {
							entityMap.computeIfAbsent(entityType, k -> ImmutableSet.builder())
								.add(id);
						}
					});
					slotMap.computeIfAbsent(id, SlotType.Builder::new)
						.apply(slotDataEntry, this.registryAccess);
					modMap.computeIfAbsent(id, k -> ImmutableSet.builder())
						.add(namespace);
				});
		}

		for (Map.Entry<Identifier, JsonElement> entry : this.pendingData.entrySet()) {

			if (!entry.getKey().getPath().startsWith("entities")) {
				continue;
			}
			Identifier resourceLocation = entry.getKey();
			IEntitiesData.Entry.CODEC.decode(
					this.registryAccess.createSerializationContext(JsonOps.INSTANCE), entry.getValue())
				.ifSuccess(pair -> {
					IEntitiesData.Entry entityDataEntry = pair.getFirst();
					List<EntityType<?>> entities =
						getEntitiesFromEither(registry, entityDataEntry.entities());

					for (EntityType<?> entity : entities) {
						ImmutableSet.Builder<String> builder =
							entityDataEntry.replace()
								? entityMap.computeIfPresent(entity, (k, v) -> ImmutableSet.builder())
								: entityMap.computeIfAbsent(entity, k -> ImmutableSet.builder());
						List<Either<String, IEntitiesData.IEntitySlotEntry>> slots =
							entityDataEntry.slots();

						for (Either<String, IEntitiesData.IEntitySlotEntry> slot : slots) {
							IEntitiesData.IEntitySlotEntry slotEntry = slot.map(
								str -> new EntitiesData.EntitySlotEntry(true,
									new SlotData(str, true).build()),
								c -> c);
							String key = slotEntry.slot().id().orElse("");

							if (!key.isEmpty()) {
								boolean create = slotEntry.create();
								SlotType.Builder slotType = slotMap.get(key);

								if (create && slotType == null) {
									SlotType.Builder slotBuilder = new SlotType.Builder(key);
									slotBuilder.apply(slotEntry.slot(), this.registryAccess);
									slotType = slotBuilder;
									slotMap.put(key, slotBuilder);
								}

								if (slotType != null) {
									Objects.requireNonNull(builder).add(key);
								}
							}
						}
					}
				});
			modMap.computeIfAbsent(resourceLocation.getPath(), k -> ImmutableSet.builder())
				.add(resourceLocation.getNamespace());
		}
		this.slots = slotMap.entrySet().stream()
			.collect(ImmutableMap.toImmutableMap(Map.Entry::getKey, entry -> entry.getValue().build()));
		this.idToMods = modMap.entrySet().stream()
			.collect(ImmutableMap.toImmutableMap(Map.Entry::getKey, entry -> entry.getValue().build()));
		Map<EntityType<?>, Map<String, ISlotType>> newEntitySlots = new LinkedHashMap<>();

		for (Map.Entry<EntityType<?>, ImmutableSet.Builder<String>> entry : entityMap.entrySet()) {
			Set<String> slotIds = entry.getValue().build();
			Map<String, ISlotType> innerMap = new LinkedHashMap<>();

			for (String id : slotIds) {
				ISlotType slotType = this.slots.get(id);

				if (slotType != null) {
					innerMap.put(id, slotType);
				}
			}
			newEntitySlots.put(entry.getKey(), innerMap);
		}
		this.entitySlots = ImmutableMap.copyOf(newEntitySlots);
		AccessoriesConstants.LOGGER.info("Loaded {} accessory slots", slotMap.size());
		AccessoriesConstants.LOGGER.info("Loaded {} accessory entities", entityMap.size());
		this.pendingData = Map.of();
	}

	private List<EntityType<?>> getEntitiesFromEither(
		HolderLookup.RegistryLookup<EntityType<?>> lookup,
		List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> resource) {
		List<EntityType<?>> entities = new ArrayList<>();

		for (Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>> entry : resource) {
			entry.ifRight(entity -> lookup.get(entity).ifPresent(val -> entities.add(val.value())));
			entry.ifLeft(entityTag -> lookup.get(entityTag).ifPresent(val -> {
				for (Holder<EntityType<?>> entityTypeHolder : val) {
					entities.add(entityTypeHolder.value());
				}
			}));
		}
		return entities;
	}

	public void setAllEntitySlots(Map<EntityType<?>, Map<String, ISlotType>> slots) {
		this.entitySlots = slots;
	}

	public void setRegistryAccess(RegistryAccess registryAccess) {
		this.registryAccess = registryAccess;
	}

	public Map<EntityType<?>, Map<String, ISlotType>> getAllEntitySlots() {
		return this.entitySlots;
	}

	public Map<String, ISlotType> getPlayerSlots() {
		return this.getEntitySlots(EntityTypes.PLAYER);
	}

	public Map<String, ISlotType> getEntitySlots(EntityType<?> type) {

		if (this.entitySlots.containsKey(type)) {
			return this.entitySlots.get(type);
		}
		return ImmutableMap.of();
	}

	public Map<String, Set<String>> getModsFromSlots() {
		return this.idToMods;
	}

	public Map<String, ISlotType> getSlots() {
		return this.slots;
	}

	public void setSlots(Map<String, ISlotType> slots) {
		this.slots = slots;
	}

	@Nullable
	public ISlotType getSlot(String id) {
		return this.slots.get(id);
	}
}
