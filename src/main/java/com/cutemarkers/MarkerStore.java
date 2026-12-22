package com.cutemarkers;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.config.ConfigManager;

/** Only the active profile's Cute Markers data is ever written. Settings reset leaves tiles intact. */
@Singleton
final class MarkerStore
{
    private static final String DATA = "cutemarkersData";
    private final ConfigManager config;
    private final Map<Integer, Map<WorldPoint, Mark>> loaded = new LinkedHashMap<>();

    @Inject
    MarkerStore(ConfigManager config) { this.config = config; }

    void forget() { loaded.clear(); }

    Map<WorldPoint, Mark> region(int id)
    {
        return loaded.computeIfAbsent(id, key -> {
            String data = config.getConfiguration(DATA, "region_" + key);
            return data == null ? new LinkedHashMap<>() : MarkerCodec.decode(data, null, key);
        });
    }

    private void write(int id, Map<WorldPoint, Mark> marks)
    {
        String key = "region_" + id;
        if (marks.isEmpty()) config.unsetConfiguration(DATA, key);
        else config.setConfiguration(DATA, key, MarkerCodec.encode(marks.values()));
        loaded.put(id, marks);
    }

    void set(WorldPoint point, Mark replacement)
    {
        int id = point.getRegionID();
        Map<WorldPoint, Mark> next = new LinkedHashMap<>(region(id));
        if (replacement == null) next.remove(point);
        else next.put(point, replacement);
        write(id, next);
    }

    int merge(Collection<Mark> items)
    {
        Map<Integer, Map<WorldPoint, Mark>> changes = new LinkedHashMap<>();
        int added = 0;
        for (Mark m : items)
        {
            int id = m.point.getRegionID();
            if (region(id).containsKey(m.point)) continue;
            Map<WorldPoint, Mark> next = changes.computeIfAbsent(id, key -> new LinkedHashMap<>(region(key)));
            if (next.putIfAbsent(m.point, m) == null) added++;
        }
        changes.forEach(this::write);
        return added;
    }

    void clear(Set<Integer> regions)
    {
        for (int id : regions)
            if (!region(id).isEmpty()) write(id, new LinkedHashMap<>());
    }
}
