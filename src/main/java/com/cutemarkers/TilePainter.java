package com.cutemarkers;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import com.cutemarkers.CuteMarkersConfig.*;
import com.cutemarkers.Mark.Ink;

/** Shared by the live overlay and the sample sheet. All offsets are relative to the projected tile. */
final class TilePainter
{
    private static final BasicStroke[] STROKES = new BasicStroke[9];
    static
    {
        for (int i = 1; i <= 8; i++)
            STROKES[i] = new BasicStroke(i, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
    }

    static void draw(Graphics2D g, Polygon p, Ink a)
    {
        if (p == null || p.npoints != 4) return;
        int[] x = p.xpoints, y = p.ypoints;
        double ux = (x[1] - x[0] + x[2] - x[3]) * .5;
        double uy = (y[1] - y[0] + y[2] - y[3]) * .5;
        double vx = (x[3] - x[0] + x[2] - x[1]) * .5;
        double vy = (y[3] - y[0] + y[2] - y[1]) * .5;
        double determinant = Math.abs(ux * vy - uy * vx);
        if (determinant < 2) return;
        double width = Math.hypot(ux, vx);
        double height = determinant / width;
        double cx = (x[0] + x[1] + x[2] + x[3]) * .25;
        double cy = (y[0] + y[1] + y[2] + y[3]) * .25;
        // Exactly one backdrop. An enabled tile tint also works without a border.
        if (a.fillArea == FillArea.TILE)
        {
            if (a.tint.getAlpha() > 0)
            {
                g.setColor(a.tint);
                g.fillPolygon(p);
            }
        }
        else if (a.border && a.fill > 0)
        {
            g.setColor(new Color(0, 0, 0, a.fill));
            g.fillPolygon(p);
        }
        if (a.border && a.line.getAlpha() != 0)
        {
            g.setColor(a.line);
            border(g, p, a, Math.min(width, height));
        }
        if (!a.stamp || (a.colour.getAlpha() == 0 && a.fillArea != FillArea.STAMP)) return;
        // Remove camera yaw, but keep the foreshortening. The top of a heart stays readable
        // even when the camera is spun all the way around. Narrow very skewed tiles slightly.
        double skew = Math.abs(ux * uy + vx * vy) / determinant;
        double scale = a.size.fraction / (1 + .55 * skew);
        // At a shallow camera pitch soften the horizontal stretch while staying inside the tile.
        double w = Math.min(width, height * 1.35) * scale, h = height * scale;
        g.setColor(a.colour);
        if (Math.min(w, h) < 15) g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        else g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        if (a.fillArea == FillArea.STAMP)
        {
            // Interior and rim are disjoint. Neither alpha is painted over the other.
            if (a.tint.getAlpha() > 0)
            {
                g.setColor(a.tint);
                sprite(g, PixelArt.interior(a.shape), cx, cy, w, h);
            }
            if (a.colour.getAlpha() > 0)
            {
                g.setColor(a.colour);
                sprite(g, PixelArt.stamp(a.shape, Style.OUTLINE), cx, cy, w, h);
            }
        }
        else sprite(g, PixelArt.stamp(a.shape, a.style), cx, cy, w, h);
    }

    private static void sprite(Graphics2D g, Path2D path, double x, double y, double w, double h)
    {
        AffineTransform saved = g.getTransform();
        g.translate(x, y);
        g.scale(w, h);
        g.fill(path);
        g.setTransform(saved);
    }

    private static void border(Graphics2D g, Polygon p, Ink a, double shortSide)
    {
        boolean repeat = a.pattern == Pattern.HEARTS || a.pattern == Pattern.STARS;
        boolean decorated = repeat || a.corners != Corners.NONE;
        boolean hearts = repeat ? a.pattern == Pattern.HEARTS : a.corners == Corners.HEARTS;
        Path2D motif = hearts ? PixelArt.LITTLE_HEART : PixelArt.LITTLE_STAR;
        int unit = hearts ? 7 : 9;
        double target = Math.max(unit, shortSide * .125) * (.72 + a.width * .18);
        // Use whole pixel blocks for tiny motifs once they fit. This keeps both lobes
        // and the star tips intact at the intermediate zoom levels.
        double side = Math.min(shortSide * .29, unit * Math.max(1, Math.round(target / unit)));
        boolean exact = side >= unit && side % unit == 0;
        double inset = decorated ? side * .72 : 0;
        int[] x = p.xpoints, y = p.ypoints;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(STROKES[a.width]);
        if (a.pattern == Pattern.SOLID && !decorated)
        {
            g.drawPolygon(p);
            return;
        }
        Path2D marks = new Path2D.Double();
        double dot = a.width * 1.45;
        for (int i = 0; i < 4; i++)
        {
            int j = (i + 1) % 4;
            double dx = x[j] - x[i], dy = y[j] - y[i];
            if (decorated)
            {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, exact ?
                    RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON);
                sprite(g, motif, x[i], y[i], side, side);
                if (repeat) sprite(g, motif, x[i] + dx * .5, y[i] + dy * .5, side, side);
            }
            double length = Math.hypot(dx, dy);
            if (repeat || length <= 2 * inset) continue;
            double left = inset / length, span = 1 - left * 2;
            if (a.pattern == Pattern.DOTTED)
            {
                int n = Math.max(1, Math.min(12, (int) (length * span / (dot * 2.3))));
                for (int k = 0; k < n; k++)
                {
                    double u = left + span * (k + (decorated ? .5 : 0)) / n;
                    marks.append(new Ellipse2D.Double(x[i] + dx * u - dot / 2, y[i] + dy * u - dot / 2, dot, dot), false);
                }
            }
            else
            {
                boolean dash = a.pattern == Pattern.DASHED;
                int n = dash ? Math.max(1, Math.min(6, (int) (length * span / (a.width * 4.0)))) : 1;
                for (int k = 0; k < n; k++)
                {
                    double from = left + span * (k + (dash ? .19 : 0)) / n;
                    double to = left + span * (k + (dash ? .81 : 1)) / n;
                    marks.moveTo(x[i] + dx * from, y[i] + dy * from);
                    marks.lineTo(x[i] + dx * to, y[i] + dy * to);
                }
            }
        }
        if (repeat) return;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (a.pattern == Pattern.DOTTED) g.fill(marks);
        else g.draw(marks);
    }
}
