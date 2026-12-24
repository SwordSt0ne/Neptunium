package dev.neptunium.light;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.SectionPos;
import org.junit.jupiter.api.Test;

class PagedSectionMapTest {
	private static long randomSection(Random random) {
		return SectionPos.asLong(random.nextInt(40) - 20, random.nextInt(24) - 4, random.nextInt(40) - 20);
	}

	private static void assertSame(Long2ObjectOpenHashMap<Integer> expected, Long2ObjectOpenHashMap<Integer> actual) {
		assertEquals(expected.size(), actual.size());
		assertEquals(expected.isEmpty(), actual.isEmpty());
		assertEquals(expected, new Long2ObjectOpenHashMap<>(actual));
		for (long section : expected.keySet()) {
			assertTrue(actual.containsKey(section));
			assertEquals(expected.get(section), actual.get(section));
		}
	}

	@Test
	void behavesLikeTheRegularMap() {
		Random random = new Random(1L);
		Long2ObjectOpenHashMap<Integer> expected = new Long2ObjectOpenHashMap<>();
		Long2ObjectOpenHashMap<Integer> actual = new PagedSectionMap<>();
		List<Long2ObjectOpenHashMap<Integer>> expectedClones = new ArrayList<>();
		List<Long2ObjectOpenHashMap<Integer>> actualClones = new ArrayList<>();

		for (int i = 0; i < 50_000; i++) {
			long section = randomSection(random);
			if (random.nextInt(3) == 0) {
				assertEquals(expected.remove(section), actual.remove(section));
			} else {
				assertEquals(expected.put(section, (Integer) i), actual.put(section, (Integer) i));
			}

			long other = randomSection(random);
			assertEquals(expected.get(other), actual.get(other));
			assertEquals(expected.containsKey(other), actual.containsKey(other));

			if (i % 5_000 == 0) {
				expectedClones.add(expected.clone());
				actualClones.add(actual.clone());
			}
		}

		assertSame(expected, actual);
		for (int i = 0; i < expectedClones.size(); i++) {
			assertSame(expectedClones.get(i), actualClones.get(i));
		}
	}

	@Test
	void clonesCanBeChangedIndependently() {
		long section = SectionPos.asLong(3, 4, 5);
		PagedSectionMap<String> original = new PagedSectionMap<>();
		original.put(section, "original");
		PagedSectionMap<String> clone = original.clone();
		clone.put(section, "clone");
		assertEquals("original", original.get(section));
		original.remove(section);
		assertNull(original.get(section));
		assertEquals("clone", clone.get(section));
	}

	@Test
	void clearLeavesClonesAlone() {
		long section = SectionPos.asLong(-1, 0, 17);
		PagedSectionMap<String> original = new PagedSectionMap<>();
		original.put(section, "value");
		PagedSectionMap<String> clone = original.clone();
		original.clear();
		assertTrue(original.isEmpty());
		assertEquals("value", clone.get(section));
	}
}
