package dev.neptunium.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

class CachedNbtDecoderTest {
	private record Block(String name) {
	}

	private final Codec<Block> codec = Codec.STRING.fieldOf("Name").xmap(Block::new, Block::name).codec();
	private final Codec<Block> cached = CachedNbtDecoder.wrap(this.codec);

	private static CompoundTag tag(String name) {
		CompoundTag tag = new CompoundTag();
		tag.putString("Name", name);
		return tag;
	}

	private Block parse(Tag tag) {
		return this.cached.parse(NbtOps.INSTANCE, tag).getOrThrow();
	}

	@Test
	void returnsTheSameValueForEqualTags() {
		assertEquals(new Block("stone"), this.parse(tag("stone")));
		assertSame(this.parse(tag("stone")), this.parse(tag("stone")));
		assertEquals(new Block("dirt"), this.parse(tag("dirt")));
	}

	@Test
	void isNotAffectedByChangesToTheTag() {
		CompoundTag tag = tag("stone");
		this.parse(tag);
		tag.putString("Name", "dirt");
		assertEquals(new Block("dirt"), this.parse(tag));
		assertEquals(new Block("stone"), this.parse(tag("stone")));
	}

	@Test
	void reportsErrorsEveryTime() {
		assertTrue(this.cached.parse(NbtOps.INSTANCE, new CompoundTag()).isError());
		assertTrue(this.cached.parse(NbtOps.INSTANCE, new CompoundTag()).isError());
	}

	@Test
	void leavesOtherFormatsAndEncodingAlone() {
		assertEquals(new Block("stone"), this.cached.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"Name\":\"stone\"}")).getOrThrow());
		assertEquals(tag("stone"), this.cached.encodeStart(NbtOps.INSTANCE, new Block("stone")).getOrThrow());
	}
}
