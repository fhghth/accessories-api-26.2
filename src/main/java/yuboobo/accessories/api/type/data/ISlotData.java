package yuboobo.accessories.api.type.data;

import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import org.jetbrains.annotations.ApiStatus;

import yuboobo.accessories.api.common.DropRule;
import yuboobo.accessories.impl.AccessoriesCodecs;

/**
 * Used in data generation to represent the slot data
 */
public interface ISlotData {

	ISlotData replace(boolean replace);

	ISlotData order(int order);

	ISlotData size(int size);

	ISlotData operation(String operation);

	ISlotData useNativeGui(boolean useNativeGui);

	ISlotData addCosmetic(boolean addCosmetic);

	ISlotData renderToggle(boolean renderToggle);

	ISlotData icon(Identifier icon);

	ISlotData dropRule(DropRule dropRule);

	ISlotData addValidator(Identifier... resourceLocation);

	ISlotData addEntity(EntityType<?>... entityTypes);

	ISlotData addEntities(TagKey<EntityType<?>>... tagKey);

	@ApiStatus.Internal
	String getId();

	@ApiStatus.Internal
	ISlotData.Entry build();

	@Deprecated(forRemoval = true)
	JsonObject serialize(HolderLookup.Provider provider);

	interface Entry {

		Codec<ISlotData.Entry> CODEC = AccessoriesCodecs.slotDataEntryCodec();

		boolean replace();

		Optional<String> id();

		Optional<Integer> order();

		Optional<Integer> size();

		Optional<String> operation();

		Optional<Boolean> useNativeGui();

		Optional<Boolean> hasCosmetic();

		Optional<Identifier> icon();

		Optional<DropRule> dropRule();

		Optional<Boolean> renderToggle();

		Optional<List<Identifier>> validators();

		Optional<List<Either<TagKey<EntityType<?>>, ResourceKey<EntityType<?>>>>> entities();
	}
}
