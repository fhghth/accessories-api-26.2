package yuboobo.accessories.api.type.data;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;

import java.util.List;

import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import org.jetbrains.annotations.ApiStatus;

import yuboobo.accessories.api.AccessoriesSlotTypes;
import yuboobo.accessories.api.AccessoriesTags;
import yuboobo.accessories.impl.AccessoriesCodecs;
import yuboobo.accessories.api.type.data.ISlotData;

public interface IEntitiesData {

	IEntitiesData replace(boolean replace);

	IEntitiesData addPlayer();

	IEntitiesData addEntities(EntityType<?>... entityTypes);

	@SuppressWarnings("unchecked")
	IEntitiesData addEntities(TagKey<EntityType<?>>... entityTag);

	IEntitiesData addAllPresetSlots();

	IEntitiesData addAllPresetSlotsExcept(AccessoriesSlotTypes.Preset... presets);

	IEntitiesData addPresetSlots(AccessoriesSlotTypes.Preset... preset);

	IEntitiesData addSlots(String... slots);

	IEntitiesData addSlots(boolean create, ISlotData... slotData);

	IEntitiesData addSlots(ISlotData... slotData);

	@ApiStatus.Internal
	Entry build();

	@Deprecated(forRemoval = true)
	com.google.gson.JsonObject serialize(net.minecraft.core.HolderLookup.Provider provider);

	interface Entry {

		Codec<IEntitiesData.Entry> CODEC = AccessoriesCodecs.entitiesDataEntryCodec();

		boolean replace();

		List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>> entities();

		List<Either<String, IEntitySlotEntry>> slots();
	}

	interface IEntitySlotEntry {

		boolean create();

		ISlotData.Entry slot();
	}
}
