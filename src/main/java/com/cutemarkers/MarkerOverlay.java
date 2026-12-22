/*
 * Copyright (c) 2018, TheLonelyDev <https://github.com/TheLonelyDev>
 * Copyright (c) 2018, Adam <Adam@sigterm.info>
 * Copyright (c) 2019, Benjamin <https://github.com/genetic-soybean>
 * Copyright (c) 2021, Adam <Adam@sigterm.info>
 * Copyright (c) 2026, littlebunny
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.cutemarkers;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

final class MarkerOverlay extends Overlay
{
    private final Client client;
    private final CuteMarkersConfig config;
    private final MarkerScene scene;
    private final boolean map;

    MarkerOverlay(Client client, CuteMarkersConfig config, MarkerScene scene, boolean map)
    {
        this.client = client;
        this.config = config;
        this.scene = scene;
        this.map = map;
        setPosition(OverlayPosition.DYNAMIC);
        setPriority(PRIORITY_LOW);
        setLayer(map ? OverlayLayer.ABOVE_WIDGETS : OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public String getName() { return map ? "Cute Markers minimap" : "Cute Markers tiles"; }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (map && !config.minimap()) return null;
        Player player = client.getLocalPlayer();
        if (player == null || player.getWorldView() == null) return null;
        boolean preview = !map && config.preview() && client.isKeyPressed(KeyCode.KC_SHIFT) && !client.isMenuOpen();
        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            if (map) g.setStroke(new BasicStroke(1f));
            for (var view : scene.views.entrySet())
            {
                WorldView wv = view.getKey();
                Tile hover = preview ? wv.getSelectedSceneTile() : null;
                LocalPoint target = hover == null ? null : hover.getLocalLocation();
                for (MarkerScene.Placed placed : view.getValue())
                {
                    WorldPoint point = placed.location;
                    if (point.getPlane() != wv.getPlane()) continue;
                    if (!map && player.getWorldView() == wv && player.getWorldLocation().distanceTo(point) >= 32) continue;
                    LocalPoint local = LocalPoint.fromWorld(wv, point);
                    if (local == null) continue;
                    if (local.equals(target)) target = null;
                    Mark mark = placed.mark;
                    if (map)
                    {
                        drawMap(g, local, mark.ink.keyColour());
                        continue;
                    }
                    Polygon poly = Perspective.getCanvasTilePoly(client, local);
                    if (poly == null) continue;
                    var bounds = poly.getBounds();
                    if (!g.hitClip(bounds.x - 16, bounds.y - 16, bounds.width + 32, bounds.height + 32)) continue;
                    TilePainter.draw(g, poly, mark.ink);
                    if (!mark.label.isEmpty())
                    {
                        Point at = Perspective.getCanvasTextLocation(client, g, local, mark.label, 0);
                        if (at != null)
                        {
                            int y = mark.ink.stamp ? bounds.y - 4 : at.getY();
                            OverlayUtil.renderTextLocation(g, new Point(at.getX(), y), mark.label, Color.WHITE);
                        }
                    }
                }
                if (target != null)
                    TilePainter.draw(g, Perspective.getCanvasTilePoly(client, target), Mark.Ink.current(config));
            }
        }
        finally { g.dispose(); }
        return null;
    }

    private void drawMap(Graphics2D g, LocalPoint local, Color colour)
    {
        final int tile = Perspective.LOCAL_TILE_SIZE;
        int x = local.getX() - tile / 2;
        int y = local.getY() - tile / 2;
        Polygon p = new Polygon();
        for (int i = 0; i < 4; i++)
        {
            LocalPoint corner = new LocalPoint(x + (i >= 2 ? tile : 0),
                y + (i == 1 || i == 2 ? tile : 0), local.getWorldView());
            Point pt = Perspective.localToMinimap(client, corner);
            if (pt == null) return;
            p.addPoint(pt.getX(), pt.getY());
        }
        g.setColor(colour);
        g.drawPolygon(p);
    }
}
