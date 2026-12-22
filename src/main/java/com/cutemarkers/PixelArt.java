package com.cutemarkers;

import java.awt.geom.Path2D;
import java.util.EnumMap;
import com.cutemarkers.CuteMarkersConfig.Stamp;
import com.cutemarkers.CuteMarkersConfig.Style;

/** Original, single-colour sprites. Geometry is built once, never loaded from the network. */
final class PixelArt
{
    private static final EnumMap<Stamp, PixelArt> ART = new EnumMap<>(Stamp.class);
    static final Path2D LITTLE_HEART = new PixelArt(
        ".##.##.",
        "#######",
        "#######",
        ".#####.",
        "..###..",
        "...#...").solid;
    static final Path2D LITTLE_STAR = new PixelArt(
        "....#....",
        "...###...",
        "...###...",
        "#########",
        ".#######.",
        "..#####..",
        "..#####..",
        ".###.###.",
        ".#.....#.").solid;

    static
    {
        ART.put(Stamp.HEART, new PixelArt(
            "..####.....####..",
            ".######...######.",
            "########.########",
            "#################",
            "#################",
            "#################",
            ".###############.",
            ".###############.",
            "..#############..",
            "...###########...",
            "....#########....",
            ".....#######.....",
            "......#####......",
            ".......###.......",
            "........#........"));
        ART.put(Stamp.STAR, new PixelArt(
            "........#........",
            ".......###.......",
            ".......###.......",
            "......#####......",
            "......#####......",
            ".###############.",
            "#################",
            ".###############.",
            "..#############..",
            "...###########...",
            "....#########....",
            "...###########...",
            "...###########...",
            "...#####.#####...",
            "..####.....####..",
            "..##.........##.."));
        ART.put(Stamp.MOON, new PixelArt(
            "......#####......",
            "....#####........",
            "...#####.........",
            "..#####..........",
            ".#####...........",
            ".#####...........",
            "######...........",
            "######...........",
            "#######..........",
            "########........#",
            "#########......##",
            ".###############.",
            ".###############.",
            "..#############..",
            "...###########...",
            "....#########....",
            "......#####......"));
        ART.put(Stamp.CIRCLE, new PixelArt(
            "......#####......",
            "....#########....",
            "..#############..",
            "..#############..",
            ".###############.",
            ".###############.",
            "#################",
            "#################",
            "#################",
            "#################",
            "#################",
            ".###############.",
            ".###############.",
            "..#############..",
            "..#############..",
            "....#########....",
            "......#####......"));
        ART.put(Stamp.SUN, new PixelArt(
            "........#........",
            ".......###.......",
            "..##...###...##..",
            "..###.......###..",
            "...#..#####..#...",
            ".....#######.....",
            "....#########....",
            ".##.#########.##.",
            "###.#########.###",
            ".##.#########.##.",
            "....#########....",
            ".....#######.....",
            "...#..#####..#...",
            "..###.......###..",
            "..##...###...##..",
            ".......###.......",
            "........#........"));
    }

    private final Path2D solid = new Path2D.Double();
    private final Path2D rim = new Path2D.Double();
    private final Path2D core = new Path2D.Double();

    static Path2D interior(Stamp shape)
    {
        return ART.get(shape).core;
    }

    static Path2D stamp(Stamp shape, Style style)
    {
        PixelArt art = ART.get(shape);
        return style == Style.FILLED ? art.solid : art.rim;
    }

    private static boolean on(String[] rows, int x, int y)
    {
        return y >= 0 && y < rows.length && x >= 0 && x < rows[y].length() && rows[y].charAt(x) == '#';
    }

    private PixelArt(String... rows)
    {
        int w = rows[0].length(), h = rows.length;
        for (int y = 0; y < h; y++)
        {
            if (rows[y].length() != w) throw new IllegalArgumentException(rows[y]);
            for (int pass = 0; pass < 3; pass++)
            {
                int start = -1;
                for (int x = 0; x <= w; x++)
                {
                    boolean paint = on(rows, x, y);
                    if (paint && pass != 0)
                    {
                        boolean inside = true;
                        for (int j = -1; j <= 1; j++)
                            for (int i = -1; i <= 1; i++)
                                inside &= on(rows, x + i, y + j);
                        paint = pass == 1 ? !inside : inside;
                    }
                    if (paint && start == -1) start = x;
                    if (!paint && start != -1)
                    {
                        // Fuse adjacent cells into runs. Fill the entire path once to avoid alpha seams.
                        Path2D path = pass == 0 ? solid : (pass == 1 ? rim : core);
                        double l = (start - w * .5) / w, r = (x - w * .5) / w;
                        double t = (y - h * .5) / w, b = (y + 1 - h * .5) / w;
                        path.moveTo(l, t);
                        path.lineTo(r, t);
                        path.lineTo(r, b);
                        path.lineTo(l, b);
                        path.closePath();
                        start = -1;
                    }
                }
            }
        }
    }
}
