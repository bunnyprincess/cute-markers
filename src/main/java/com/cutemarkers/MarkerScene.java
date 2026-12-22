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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;

/** Project saved template coordinates only on scene or marker changes, never per frame. */
@Singleton
final class MarkerScene
{
    static final class Placed
    {
        final WorldPoint location;
        final Mark mark;

        Placed(WorldPoint location, Mark mark)
        {
            this.location = location;
            this.mark = mark;
        }
    }

    final Map<WorldView, List<Placed>> views = new HashMap<>();
    private final Client client;
    private final MarkerStore store;

    @Inject
    MarkerScene(Client client, MarkerStore store)
    {
        this.client = client;
        this.store = store;
    }

    void reset()
    {
        views.clear();
        store.forget();
    }

    void refresh()
    {
        reset();
        WorldView root = client.getTopLevelWorldView();
        if (root == null) return;
        load(root);
        for (WorldEntity entity : root.worldEntities()) load(entity.getWorldView());
    }

    static Set<Integer> regions(WorldView view)
    {
        Set<Integer> ids = new LinkedHashSet<>();
        int[] loaded = view.getMapRegions();
        if (loaded != null) for (int id : loaded) if (id >= 0) ids.add(id);
        return ids;
    }

    Set<Integer> activeRegions()
    {
        Set<Integer> ids = new LinkedHashSet<>();
        for (WorldView view : views.keySet()) ids.addAll(regions(view));
        return ids;
    }

    void load(WorldView view)
    {
        List<Placed> visible = new ArrayList<>();
        for (int id : regions(view))
        {
            try
            {
                for (Mark m : store.region(id).values())
                    for (WorldPoint p : WorldPoint.toLocalInstance(view, m.point))
                        visible.add(new Placed(p, m));
            }
            catch (IllegalArgumentException ex)
            {
                // Never overwrite an unreadable region. Other regions still work.
                continue;
            }
        }
        views.put(view, visible);
    }
}
