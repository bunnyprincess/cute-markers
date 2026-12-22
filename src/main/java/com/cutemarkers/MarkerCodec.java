package com.cutemarkers;

import java.awt.Color;
import java.io.IOException;
import java.io.StringReader;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import net.runelite.api.coords.WorldPoint;
import com.cutemarkers.CuteMarkersConfig.*;
import com.cutemarkers.Mark.Ink;

/** Flat JSON so Ground Markers can read the coordinates, colour and label as well. */
final class MarkerCodec
{
    private static String hex(Color c)
    {
        return String.format(Locale.ROOT, "#%08X", c.getRGB());
    }

    static String encode(Collection<Mark> markers)
    {
        JsonArray out = new JsonArray();
        for (Mark mark : markers)
        {
            Ink a = mark.ink;
            WorldPoint p = mark.point;
            JsonObject row = new JsonObject();
            row.addProperty("regionId", p.getRegionID());
            row.addProperty("regionX", p.getRegionX());
            row.addProperty("regionY", p.getRegionY());
            row.addProperty("z", p.getPlane());
            row.addProperty("color", hex(a.keyColour()));
            if (!mark.label.isEmpty()) row.addProperty("label", mark.label);
            row.addProperty("cute", 1);
            row.addProperty("border", a.border);
            row.addProperty("pattern", a.pattern.name());
            row.addProperty("line", hex(a.line));
            row.addProperty("width", a.width);
            row.addProperty("corners", a.corners.name());
            row.addProperty("fill", a.fill);
            row.addProperty("stamp", a.stamp);
            row.addProperty("shape", a.shape.name());
            row.addProperty("ink", hex(a.colour));
            row.addProperty("size", a.size.name());
            row.addProperty("style", a.style.name());
            if (a.fillArea != null)
            {
                row.addProperty("tintArea", a.fillArea.name());
                row.addProperty("tintAlpha", a.tint.getAlpha());
            }
            out.add(row);
        }
        return out.toString();
    }

    private static int number(Map<String, String> values, String key, int max)
    {
        int n = Integer.parseInt(values.get(key));
        if (n < 0 || n > max) throw new IllegalArgumentException(key);
        return n;
    }

    private static Color colour(String hex)
    {
        if (hex == null || !hex.matches("#(?:[a-fA-F0-9]{6}|[a-fA-F0-9]{8})"))
            throw new IllegalArgumentException("colour");
        return new Color((int) Long.parseLong(hex.substring(1), 16), hex.length() == 9);
    }

    private static boolean flag(String s)
    {
        if (!"true".equals(s) && !"false".equals(s)) throw new IllegalArgumentException("flag");
        return Boolean.parseBoolean(s);
    }

    private static Ink ink(Map<String, String> v, Ink defaults)
    {
        if (!v.containsKey("cute"))
        {
            // Plain RuneLite import. Use current patterns and preserve native border colours.
            if (defaults == null) throw new IllegalArgumentException("format");
            return v.containsKey("color") && defaults.border
                ? defaults.tinted(false, colour(v.get("color"))) : defaults;
        }
        if (!"1".equals(v.get("cute"))) throw new IllegalArgumentException("version");
        FillArea area = v.containsKey("tintArea") ? FillArea.valueOf(v.get("tintArea")) : null;
        return new Ink(flag(v.get("border")), Pattern.valueOf(v.get("pattern")), colour(v.get("line")),
            number(v, "width", 8), Corners.valueOf(v.get("corners")), number(v, "fill", 255),
            flag(v.get("stamp")), Stamp.valueOf(v.get("shape")), colour(v.get("ink")),
            Size.valueOf(v.get("size")), Style.valueOf(v.get("style")), area,
            area == null ? 0 : number(v, "tintAlpha", 255));
    }

    // Parse before changing any region. Reject nested objects, bad planes and partial coordinates.
    static Map<WorldPoint, Mark> decode(String json, Ink defaults, int region)
    {
        Map<WorldPoint, Mark> result = new LinkedHashMap<>();
        if (json == null || json.length() > (region < 0 ? 2_000_000 : 12_000_000))
            throw new IllegalArgumentException("size");
        try (JsonReader in = new JsonReader(new StringReader(json)))
        {
            int count = 0;
            in.beginArray();
            while (in.hasNext())
            {
                if (++count > (region < 0 ? 5000 : 16384)) throw new IllegalArgumentException("count");
                Map<String, String> v = new LinkedHashMap<>();
                in.beginObject();
                while (in.hasNext())
                {
                    String key = in.nextName();
                    if (v.size() >= 32 || v.containsKey(key)) throw new IllegalArgumentException("fields");
                    if (in.peek() == JsonToken.NULL) { in.nextNull(); continue; }
                    String value = in.peek() == JsonToken.BOOLEAN ? Boolean.toString(in.nextBoolean()) : in.nextString();
                    if (value.length() > 512) throw new IllegalArgumentException("value");
                    v.put(key, value);
                }
                in.endObject();
                int id = number(v, "regionId", 65535);
                if (region >= 0 && id != region) throw new IllegalArgumentException("region");
                WorldPoint p = WorldPoint.fromRegion(id, number(v, "regionX", 63),
                    number(v, "regionY", 63), number(v, "z", 3));
                Ink style = ink(v, defaults);
                if (!style.visible()) throw new IllegalArgumentException("invisible");
                result.putIfAbsent(p, new Mark(p, style, v.get("label")));
            }
            in.endArray();
            if (in.peek() != JsonToken.END_DOCUMENT) throw new IllegalArgumentException("trailing data");
        }
        catch (IOException | IllegalStateException | NullPointerException ex)
        {
            throw new IllegalArgumentException("Invalid marker data", ex);
        }
        return result;
    }
}
