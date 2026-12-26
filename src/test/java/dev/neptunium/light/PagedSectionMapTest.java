package dev.neptunium.light;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.LongFunction;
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
	void supportsTheWholeApi() {
		Random random = new Random(2L);
		Long2ObjectOpenHashMap<Integer> expected = new Long2ObjectOpenHashMap<>();
		Long2ObjectOpenHashMap<Integer> actual = new PagedSectionMap<>();
		for (int i = 0; i < 50_000; i++) {
			long section = SectionPos.asLong(random.nextInt(20) - 10, random.nextInt(4), random.nextInt(20) - 10);
			Integer value = random.nextInt(5);
			Integer other = random.nextInt(5);
			int operation = random.nextInt(13);
			assertEquals(change(expected, operation, section, value, other), change(actual, operation, section, value, other), "operation " + operation);
			assertEquals(expected.size(), actual.size());
		}

		assertSame(expected, actual);
		assertEquals(expected, actual);
		assertEquals(actual, expected);
		assertEquals(expected.hashCode(), actual.hashCode());
	}

	private static Object change(Long2ObjectOpenHashMap<Integer> map, int operation, long section, Integer value, Integer other) {
		return switch (operation) {
			case 0 -> map.getOrDefault(section, value);
			case 1 -> map.putIfAbsent(section, value);
			case 2 -> map.remove(section, (Object) value);
			case 3 -> map.replace(section, value, other);
			case 4 -> map.replace(section, value);
			case 5 -> map.computeIfAbsent(section, (LongFunction<Integer>) key -> value);
			case 6 -> map.computeIfAbsent(section, (Long2ObjectFunction<Integer>) key -> value);
			case 7 -> map.computeIfPresent(section, (key, previous) -> previous.equals(value) ? null : other);
			case 8 -> map.compute(section, (key, previous) -> previous == null ? value : null);
			case 9 -> map.merge(section, value, (previous, added) -> previous.equals(added) ? null : previous + added);
			case 10 -> map.containsValue(value);
			case 11 -> map.remove(section);
			default -> {
				map.putAll(Map.of(section, value, section + 1, other));
				yield map.trim();
			}
		};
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
