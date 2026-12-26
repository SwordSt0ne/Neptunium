package dev.neptunium.light;

import it.unimi.dsi.fastutil.longs.Long2ObjectFunction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.LongFunction;
import net.minecraft.core.SectionPos;
import org.jspecify.annotations.Nullable;

/**
 * A map from section positions to values that is cheap to clone.
 *
 * <p>The light engine publishes its results by cloning the map of all sections in the world, every time that any of
 * them has changed. While chunks are loading, this happens in nearly every frame and creates an enormous amount of
 * garbage. This map is split into pages by chunk position. A clone shares all pages with the original, and a page is
 * only copied when it is changed after that.
 *
 * <p>As with the regular map, a clone may be read by other threads while the original is being changed.
 */
public final class PagedSectionMap<V> extends Long2ObjectOpenHashMap<V> {
	private static final int PAGE_BITS = 4;
	private static final int PAGE_MASK = (1 << PAGE_BITS) - 1;
	private static final int PAGE_COUNT = 1 << PAGE_BITS * 2;

	private final @Nullable Long2ObjectOpenHashMap<V>[] pages;
	/** Pages that aren't shared with another map, and can therefore be changed. */
	private boolean[] owned = new boolean[PAGE_COUNT];
	private int entries;

	@SuppressWarnings("unchecked")
	public PagedSectionMap() {
		this(new Long2ObjectOpenHashMap[PAGE_COUNT], 0);
	}

	private PagedSectionMap(@Nullable Long2ObjectOpenHashMap<V>[] pages, int entries) {
		super(0);
		this.pages = pages;
		this.entries = entries;
	}

	private static int pageOf(long section) {
		return (SectionPos.x(section) & PAGE_MASK) << PAGE_BITS | SectionPos.z(section) & PAGE_MASK;
	}

	private Long2ObjectOpenHashMap<V> pageForWriting(int index) {
		Long2ObjectOpenHashMap<V> page = this.pages[index];
		if (page == null) {
			page = new Long2ObjectOpenHashMap<>();
		} else if (this.owned[index]) {
			return page;
		} else {
			page = page.clone();
		}

		this.pages[index] = page;
		this.owned[index] = true;
		return page;
	}

	@Override
	public @Nullable V get(long section) {
		Long2ObjectOpenHashMap<V> page = this.pages[pageOf(section)];
		return page == null ? null : page.get(section);
	}

	@Override
	public boolean containsKey(long section) {
		Long2ObjectOpenHashMap<V> page = this.pages[pageOf(section)];
		return page != null && page.containsKey(section);
	}

	@Override
	public @Nullable V put(long section, V value) {
		Long2ObjectOpenHashMap<V> page = this.pageForWriting(pageOf(section));
		int before = page.size();
		V previous = page.put(section, value);
		this.entries += page.size() - before;
		return previous;
	}

	@Override
	public @Nullable V remove(long section) {
		if (!this.containsKey(section)) {
			return null;
		}

		int index = pageOf(section);
		Long2ObjectOpenHashMap<V> page = this.pageForWriting(index);
		V previous = page.remove(section);
		this.entries--;
		if (page.isEmpty()) {
			this.pages[index] = null;
		}

		return previous;
	}

	@Override
	public PagedSectionMap<V> clone() {
		this.owned = new boolean[PAGE_COUNT];
		return new PagedSectionMap<>(this.pages.clone(), this.entries);
	}

	@Override
	public int size() {
		return this.entries;
	}

	@Override
	public boolean isEmpty() {
		return this.entries == 0;
	}

	@Override
	public void clear() {
		Arrays.fill(this.pages, null);
		this.entries = 0;
	}

	// The game doesn't use the following methods, but other mods might. The regular map accesses its own arrays in them.

	@Override
	public V getOrDefault(long section, V defaultValue) {
		return this.containsKey(section) ? this.get(section) : defaultValue;
	}

	@Override
	public boolean containsValue(Object value) {
		return this.values().contains(value);
	}

	@Override
	public @Nullable V putIfAbsent(long section, V value) {
		return this.containsKey(section) ? this.get(section) : this.put(section, value);
	}

	@Override
	public boolean remove(long section, Object value) {
		if (!this.containsKey(section) || !Objects.equals(this.get(section), value)) {
			return false;
		}

		this.remove(section);
		return true;
	}

	@Override
	public boolean replace(long section, V oldValue, V newValue) {
		if (!this.containsKey(section) || !Objects.equals(this.get(section), oldValue)) {
			return false;
		}

		this.put(section, newValue);
		return true;
	}

	@Override
	public @Nullable V replace(long section, V value) {
		return this.containsKey(section) ? this.put(section, value) : null;
	}

	@Override
	public V computeIfAbsent(long section, LongFunction<? extends V> function) {
		if (this.containsKey(section)) {
			return this.get(section);
		}

		V value = function.apply(section);
		this.put(section, value);
		return value;
	}

	@Override
	public @Nullable V computeIfAbsent(long section, Long2ObjectFunction<? extends V> function) {
		if (this.containsKey(section)) {
			return this.get(section);
		} else if (!function.containsKey(section)) {
			return null;
		}

		V value = function.get(section);
		this.put(section, value);
		return value;
	}

	@Override
	public @Nullable V computeIfPresent(long section, BiFunction<? super Long, ? super V, ? extends V> function) {
		V previous = this.get(section);
		return previous == null ? null : this.putOrRemove(section, function.apply(section, previous));
	}

	@Override
	public @Nullable V compute(long section, BiFunction<? super Long, ? super V, ? extends V> function) {
		return this.putOrRemove(section, function.apply(section, this.get(section)));
	}

	@Override
	public @Nullable V merge(long section, V value, BiFunction<? super V, ? super V, ? extends V> function) {
		V previous = this.get(section);
		return this.putOrRemove(section, previous == null ? value : function.apply(previous, value));
	}

	private @Nullable V putOrRemove(long section, @Nullable V value) {
		if (value == null) {
			this.remove(section);
		} else {
			this.put(section, value);
		}

		return value;
	}

	@Override
	public void putAll(Map<? extends Long, ? extends V> map) {
		map.forEach((section, value) -> this.put(section.longValue(), value));
	}

	@Override
	public boolean trim() {
		return true;
	}

	@Override
	public boolean trim(int size) {
		return true;
	}

	@Override
	public int hashCode() {
		return this.snapshot().hashCode();
	}

	// These return snapshots.

	@Override
	public FastEntrySet<V> long2ObjectEntrySet() {
		return this.snapshot().long2ObjectEntrySet();
	}

	@Override
	public LongSet keySet() {
		return this.snapshot().keySet();
	}

	@Override
	public ObjectCollection<V> values() {
		return this.snapshot().values();
	}

	private Long2ObjectOpenHashMap<V> snapshot() {
		Long2ObjectOpenHashMap<V> snapshot = new Long2ObjectOpenHashMap<>(this.entries);
		for (Long2ObjectMap<V> page : this.pages) {
			if (page != null) {
				snapshot.putAll(page);
			}
		}

		return snapshot;
	}
}
