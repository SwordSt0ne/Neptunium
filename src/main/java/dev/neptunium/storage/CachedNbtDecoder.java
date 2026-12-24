package dev.neptunium.storage;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/**
 * Remembers what has been decoded before. Every section of a chunk lists its blocks and biomes by name. They are nearly
 * always the same few hundred, but decoding each of them creates dozens of objects.
 */
public final class CachedNbtDecoder<A> implements Decoder<A> {
	private static final int MAX_ENTRIES = 8192;

	private final Decoder<A> decoder;
	private final Map<Tag, DataResult<Pair<A, Tag>>> cache = new ConcurrentHashMap<>();

	private CachedNbtDecoder(Decoder<A> decoder) {
		this.decoder = decoder;
	}

	/** The values have to be immutable, because they are shared. */
	public static <A> Codec<A> wrap(Codec<A> codec) {
		return Codec.of(codec, new CachedNbtDecoder<>(codec));
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
		if (ops != NbtOps.INSTANCE || !(input instanceof CompoundTag || input instanceof StringTag)) {
			return this.decoder.decode(ops, input);
		}

		Tag tag = (Tag) input;
		DataResult<Pair<A, Tag>> cached = this.cache.get(tag);
		if (cached == null) {
			// Tags are mutable, so the cache needs its own copy.
			Tag key = tag.copy();
			cached = this.decoder.decode(NbtOps.INSTANCE, key);
			if (cached.isSuccess() && this.cache.size() < MAX_ENTRIES) {
				this.cache.put(key, cached);
			}
		}

		return (DataResult<Pair<A, T>>) (DataResult<?>) cached;
	}
}
