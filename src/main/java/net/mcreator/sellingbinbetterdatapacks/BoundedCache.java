package net.mcreator.sellingbinbetterdatapacks;
import java.util.LinkedHashMap;
import java.util.function.Function;
/** Bounded synchronized LRU for immutable configuration-derived data only. */
final class BoundedCache<K,V> {
    private final int limit;
    private final LinkedHashMap<K,V> entries = new LinkedHashMap<>(16, .75f, true);
    private long hits, misses;
    BoundedCache(int limit) { if (limit < 1) throw new IllegalArgumentException(); this.limit=limit; }
    synchronized V get(K key, Function<K,V> loader) {
        V value=entries.get(key);
        if (value != null) { hits++; return value; }
        misses++; value=java.util.Objects.requireNonNull(loader.apply(key));
        entries.put(key,value);
        if (entries.size()>limit) entries.pollFirstEntry();
        return value;
    }
    synchronized void clear() { entries.clear(); hits=misses=0; }
    synchronized String stats() { return entries.size()+"/"+limit+" entries; hits="+hits+", misses="+misses; }
}
