package com.cutemarkers;

import com.cutemarkers.CuteMarkersConfig.*;
import com.cutemarkers.Mark.Ink;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.coords.WorldPoint;

/** Run offline with gradle markerChecks. No client or profile required. */
public final class MarkerChecks
{
    private static final WorldPoint TILE = WorldPoint.fromRegion(12850, 22, 19, 0);
    private static final CuteMarkersConfig CONFIG = new CuteMarkersConfig() {};
    private static final Color LINE = new Color(133, 246, 199, 130);
    private static final Color PINK = new Color(254, 119, 192, 181);

    private static void test(boolean ok, String why)
    {
        if (!ok) throw new AssertionError(why);
    }

    private static BufferedImage render(Ink ink, Polygon tile)
    {
        BufferedImage frame = new BufferedImage(150, 150, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = frame.createGraphics();
        try { TilePainter.draw(g, tile, ink); }
        finally { g.dispose(); }
        return frame;
    }

    private static void bad(String json)
    {
        try
        {
            MarkerCodec.decode(json, Ink.current(CONFIG), -1);
            throw new AssertionError("Accepted malformed data");
        }
        catch (IllegalArgumentException expected) { }
    }

    private static void testFill(Polygon tile)
    {
        test(Ink.current(CONFIG).tint == null, "existing designs must be unchanged");
        Color selected = new Color(255, 9, 157, 88);
        Color green = new Color(30, 225, 86, 179);
        int count = 0;
        for (Stamp shape : Stamp.values())
        for (Style style : Style.values())
        for (Size size : Size.values())
        for (FillArea area : FillArea.values())
        for (int amount : new int[]{0, 48, 167, 255})
        {
            boolean backdrop = area == FillArea.TILE;
            Ink a = new Ink(backdrop, Pattern.HEARTS, green, 2, Corners.NONE, 113,
                true, shape, selected, size, style, area, amount);
            BufferedImage image = render(a, tile);
            int outside = image.getRGB(30, 30);
            test((outside >>> 24) == (backdrop ? amount : 0), "extra black or misplaced fill");
            if (backdrop && amount > 0)
            {
                Color actual = new Color(outside, true);
                test(actual.getRed() == 255 && actual.getGreen() < 15 && Math.abs(actual.getBlue() - 157) < 4,
                    "fill did not follow stamp RGB");
            }
            if (!backdrop)
            {
                Ink ref = new Ink(false, Pattern.HEARTS, green, 2, Corners.NONE, 0, true,
                    shape, selected, size, Style.OUTLINE);
                BufferedImage outline = render(ref, tile);
                int cells = 0;
                for (int y = 20; y < 120; y++)
                for (int x = 20; x < 120; x++)
                {
                    int pixel = image.getRGB(x, y) >>> 24;
                    if (outline.getRGB(x, y) != 0) test(pixel == 88, "rim alpha changed");
                    else if (pixel != 0)
                    {
                        test(pixel == amount, "wrong interior alpha");
                        cells++;
                    }
                }
                test(amount == 0 || cells != 0, "missing interior");
            }
            Ink recoloured = a.tinted(true, new Color(30, 130, 255, 13));
            test(recoloured.tint.equals(new Color(30, 130, 255, amount)), "stamp recolour");
            test(recoloured.tinted(false, Color.YELLOW).tint.equals(recoloured.tint), "border recolour");
            String json = MarkerCodec.encode(List.of(new Mark(TILE, recoloured, "A")));
            Ink decoded = MarkerCodec.decode(json, null, TILE.getRegionID()).get(TILE).ink;
            test(decoded.tint.equals(recoloured.tint) && decoded.fillArea == area, "fill export");
            count++;
        }
        Ink solo = new Ink(false, Pattern.SOLID, green, 1, Corners.NONE, 35,
            true, Stamp.HEART, selected, Size.SMALL, Style.FILLED, FillArea.TILE, 53);
        test((render(solo, tile).getRGB(30, 30) >>> 24) == 53, "tint without a border");
        System.out.println("Passed " + count + " stamp fill, recolour and persistence cases.");
    }

    public static void main(String[] args)
    {
        Polygon square = new Polygon(new int[]{20,120,120,20}, new int[]{20,20,120,120}, 4);
        testFill(square);
        Polygon slope = new Polygon(new int[]{6,53,141,87}, new int[]{65,21,48,101}, 4);
        Set<Integer> distinct = new HashSet<>();
        int checked = 0;
        for (Stamp shape : Stamp.values())
        for (Style style : Style.values())
        for (Size size : Size.values())
        {
            Ink only = new Ink(false, Pattern.DASHED, LINE, 2, Corners.NONE, 255, true, shape, PINK, size, style);
            BufferedImage image = render(only, square);
            test(image.getRGB(25, 25) == 0, "stamp-only tile must have no square fill");
            int[] pixels = image.getRGB(0, 0, 150, 150, null, 0, 150);
            test(Arrays.stream(pixels).anyMatch(c -> (c >>> 24) == 181), "missing stamp " + shape);
            test(Arrays.stream(pixels).noneMatch(c -> (c >>> 24) > 181), "stacked opacity");
            test(distinct.add(Arrays.hashCode(pixels)), "duplicate stamp frame");
            if (shape != Stamp.MOON)
                test((image.getRGB(70, 70) != 0) == (style == Style.FILLED), "bad centre " + shape);
            for (Pattern pattern : Pattern.values())
            for (Corners corners : Corners.values())
            {
                Ink ink = new Ink(true, pattern, LINE, 3, corners, 28, true, shape, PINK, size, style);
                String saved = MarkerCodec.encode(List.of(new Mark(TILE, ink, "Phase 2")));
                Mark read = MarkerCodec.decode(saved, null, TILE.getRegionID()).get(TILE);
                test(saved.equals(MarkerCodec.encode(List.of(read))), "style changed after round trip");
                test(read.ink.line.equals(LINE) && read.ink.colour.equals(PINK), "colour changed");
                render(read.ink, slope);
                checked++;
            }
        }
        Set<Integer> patterns = new HashSet<>();
        for (Pattern p : Pattern.values())
        {
            Ink border = new Ink(true, p, LINE, 2, Corners.NONE, 0, false, Stamp.HEART, PINK, Size.LARGE, Style.FILLED);
            BufferedImage im = render(border, square);
            test(im.getRGB(70, 70) == 0, "border only");
            test(patterns.add(Arrays.hashCode(im.getRGB(0, 0, 150, 150, null, 0, 150))), "duplicate border");
        }
        String plain = "{\"regionId\":12850,\"regionX\":22,\"regionY\":19,\"z\":0,\"color\":\"#6FAD1BFF\"}";
        Mark wiki = MarkerCodec.decode("[" + plain + "," + plain + "]", Ink.current(CONFIG), -1).get(TILE);
        test(wiki.ink.line.getRGB() == 0x6fad1bff, "ARGB order");
        test(wiki.ink.colour.equals(CONFIG.stampColour()), "independent colour");
        bad("[" + plain + ",{}]");
        bad("[" + plain.replace("22", "64") + "]");
        bad("[" + plain.replace(":0,", ":4,") + "]");
        bad("[null]");
        bad("[[]]");
        bad("[{\"broken\":true}]");
        bad("[] trailing");
        bad("[");
        System.out.println("Passed " + checked + " combinations, 40 distinct stamp renders, 5 borders, transparency and JSON validation.");
    }
}
