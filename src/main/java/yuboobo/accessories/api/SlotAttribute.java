package yuboobo.accessories.api;

import com.mojang.serialization.Codec;

import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;

import yuboobo.accessories.impl.AccessoriesCodecs;

/**
 * A wrapper class for representing slot types as attributes for use in attribute modifiers
 */
public class SlotAttribute extends Attribute {

	private static final Map<String, Holder<? extends Attribute>> SLOT_ATTRIBUTES =
		new java.util.concurrent.ConcurrentHashMap<>();

	private final String id;

	@SuppressWarnings("unchecked")
	public static Holder<Attribute> getOrCreate(String id) {
		return (Holder<Attribute>) SLOT_ATTRIBUTES.computeIfAbsent(
			id, (_) -> new Holder.Direct<>(new SlotAttribute(id), DataComponentMap.EMPTY));
	}

	protected SlotAttribute(String id) {
		super("accessories.identifier." + id, 0);
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	public Identifier resourceLocation() {
		return AccessoriesResources.resource(this.getIdentifier());
	}

	@Deprecated()
	public String getIdentifier() {
		return this.id;
	}

	public static final Codec<Holder<Attribute>> CODEC = AccessoriesCodecs.slotAttributeCodec();
	public static final StreamCodec<RegistryFriendlyByteBuf, Holder<Attribute>> STREAM_CODEC =
		AccessoriesCodecs.slotAttributeStreamCodec();
}
