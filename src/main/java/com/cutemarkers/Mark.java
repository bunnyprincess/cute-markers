package com.cutemarkers;

import java.awt.Color;
import net.runelite.api.coords.WorldPoint;
import com.cutemarkers.CuteMarkersConfig.*;

final class Mark
{
    final WorldPoint point;
    final Ink ink;
    final String label;

    Mark(WorldPoint point, Ink ink, String label)
    {
        this.point = point;
        this.ink = ink;
        this.label = clean(label);
    }

    private static String clean(String text)
    {
        if (text == null) return "";
        String plain = text.replaceAll("[<>\\p{Cntrl}]", "").strip();
        return plain.substring(0, Math.min(plain.length(), 40));
    }

    static final class Ink
    {
        final boolean border;
        final Pattern pattern;
        final Color line;
        final int width;
        final Corners corners;
        final int fill;
        final boolean stamp;
        final Stamp shape;
        final Color colour;
        final Size size;
        final Style style;
        final FillArea fillArea;
        final Color tint;

        Ink(boolean border, Pattern pattern, Color line, int width, Corners corners, int fill,
            boolean stamp, Stamp shape, Color colour, Size size, Style style)
        {
            this(border, pattern, line, width, corners, fill, stamp, shape, colour, size, style, null, 0);
        }

        Ink(boolean border, Pattern pattern, Color line, int width, Corners corners, int fill,
            boolean stamp, Stamp shape, Color colour, Size size, Style style, FillArea area, int amount)
        {
            this.border = border;
            this.pattern = pattern;
            this.line = line;
            this.width = Math.max(1, Math.min(8, width));
            this.corners = corners;
            this.fill = Math.max(0, Math.min(255, fill));
            this.stamp = stamp;
            this.shape = shape;
            this.colour = colour;
            this.size = size;
            this.style = style;
            this.fillArea = stamp ? area : null;
            // Share RGB only. The picker and fill slider are independent alpha values.
            this.tint = fillArea == null ? null : new Color(colour.getRed(), colour.getGreen(),
                colour.getBlue(), Math.max(0, Math.min(255, amount)));
        }

        static Ink current(CuteMarkersConfig c)
        {
            return new Ink(c.border(), c.pattern(), c.borderColour(), c.width(), c.corners(),
                c.fill(), c.stamp(), c.shape(), c.stampColour(), c.size(), c.style(),
                c.stampFillEnabled() ? c.stampFillArea() : null, c.stampFillAmount());
        }

        Ink useFill(CuteMarkersConfig c)
        {
            return new Ink(border, pattern, line, width, corners, fill, stamp, shape, colour, size, style,
                c.stampFillEnabled() ? c.stampFillArea() : null, c.stampFillAmount());
        }

        boolean visible()
        {
            return (border && (line.getAlpha() > 0 || (fill > 0 && fillArea != FillArea.TILE)))
                || (stamp && colour.getAlpha() > 0) || (tint != null && tint.getAlpha() > 0);
        }

        Color keyColour()
        {
            if (border && line.getAlpha() != 0) return line;
            if (stamp && colour.getAlpha() != 0) return colour;
            return tint != null && tint.getAlpha() != 0 ? tint : Color.WHITE;
        }

        Ink tinted(boolean isStamp, Color chosen)
        {
            return new Ink(border, pattern, isStamp ? line : chosen, width, corners, fill,
                stamp, shape, isStamp ? chosen : colour, size, style, fillArea, tint == null ? 0 : tint.getAlpha());
        }
    }
}
