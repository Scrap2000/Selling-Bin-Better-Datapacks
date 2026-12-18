package net.mcreator.sellingbinbetterdatapacks;

import net.minecraft.nbt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public final class NBTPathReader {
    private NBTPathReader() {}
    // Plain keys, [index], or ["literal.key"] / ['literal.key'].
    private static final Pattern TOKEN = Pattern.compile("(?:^|\\.)([^.\\[\\]]+)|\\[(?:(-?\\d+|\\*)|\"([^\"]*)\"|'([^']*)')\\]");

    private record Segment(String key, Integer index, boolean wildcard, boolean length) {}
    static final BoundedCache<String,List<Segment>> PATHS = new BoundedCache<>(512);
    public static void validate(String path) { PATHS.get(path, NBTPathReader::parse); }
    private static List<Segment> parse(String path) {
        if (path.length() > 2048) throw new IllegalArgumentException("Path too long");
        Matcher m = TOKEN.matcher(path);
        List<Segment> out = new ArrayList<>();
        int end = 0;
        while (end < path.length()) {
            if (!m.find() || m.start() != end) throw new IllegalArgumentException("Invalid path: " + path);
            if (out.size() >= 256) throw new IllegalArgumentException("Too many path segments");
            end = m.end();
            String index = m.group(2);
            String key = m.group(1) != null ? m.group(1) : m.group(3) != null ? m.group(3) : m.group(4);
            boolean wildcard = "*".equals(index);
            out.add(new Segment(key, index == null || wildcard ? null : Integer.valueOf(index), wildcard,
                m.group(1) != null && "length".equals(key)));
        }
        return List.copyOf(out);
    }
    public static Tag read(Tag root, String path) {
        List<Tag> current = new ArrayList<>();
        if (root != null) current.add(root);
        boolean projected = false;
        for (Segment segment : PATHS.get(path, NBTPathReader::parse)) {
            List<Tag> next = new ArrayList<>();
            if (segment.wildcard()) {
                for (Tag t : current) {
                    if (!(t instanceof CollectionTag<?> list)) continue;
                    projected = true;
                    if (list.size() > 4096 - next.size()) throw new IllegalArgumentException("Wildcard result exceeds 4096 entries");
                    for (int i = 0; i < list.size(); i++) next.add(list.get(i));
                }
            } else {
                for (Tag t : current) {
                    Tag value = null;
                    if (segment.index() != null) {
                        if (t instanceof CollectionTag<?> list) {
                            int index = segment.index();
                            if (index < 0) index += list.size();
                            if (index >= 0 && index < list.size()) value = list.get(index);
                        }
                    } else {
                        String key = segment.key();
                        if (segment.length() && !(t instanceof CompoundTag)) {
                            Integer len = length(t);
                            value = len == null ? null : IntTag.valueOf(len);
                        } else if (t instanceof CompoundTag c) value = c.get(key);
                    }
                    if (value != null) next.add(value);
                }
            }
            current = next;
        }
        if (!projected) return current.isEmpty() ? null : current.get(0);
        ListTag result = new ListTag();
        for (Tag t : current) {
            // Minecraft 1.21.1 NBT lists must contain one tag type.
            if (!result.addTag(result.size(), t.copy()))
                throw new IllegalArgumentException("Wildcard result contains different NBT tag types");
        }
        return result;
    }

    public static Integer length(Tag t) {
        if (t instanceof CollectionTag<?> c) return c.size();
        if (t instanceof StringTag s) return s.getAsString().length();
        if (t instanceof CompoundTag c) return c.getAllKeys().size();
        return null;
    }
}
