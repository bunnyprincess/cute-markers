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

import com.google.inject.Provides;
import java.awt.Color;
import java.util.function.Function;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.WorldViewLoaded;
import net.runelite.api.events.WorldViewUnloaded;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.api.ChatMessageType;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.game.chatbox.ChatboxPanelManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.overlay.OverlayManager;
import com.cutemarkers.Mark.Ink;

@PluginDescriptor(
    name = "Cute Markers",
    description = "Mark tiles with pixel stamps, patterned borders and independent colours.",
    tags = {"tiles", "ground", "markers", "hearts", "stamps", "pixels"}
)
public class CuteMarkersPlugin extends Plugin
{
    @Inject private Client client;
    @Inject private ClientThread thread;
    @Inject private ConfigManager profiles;
    @Inject private CuteMarkersConfig config;
    @Inject private OverlayManager overlays;
    @Inject private ChatboxPanelManager box;
    @Inject private ChatMessageManager chat;
    @Inject private ColorPickerManager pickers;
    @Inject private MarkerStore store;
    @Inject private MarkerScene scene;
    @Inject private Sharing sharing;
    private MarkerOverlay ground;
    private MarkerOverlay mini;
    private volatile boolean enabled;

    @Provides
    CuteMarkersConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(CuteMarkersConfig.class);
    }

    @Override
    protected void startUp()
    {
        enabled = true;
        ground = new MarkerOverlay(client, config, scene, false);
        mini = new MarkerOverlay(client, config, scene, true);
        overlays.add(ground);
        overlays.add(mini);
        thread.invokeLater(this::reload);
    }

    @Override
    protected void shutDown()
    {
        enabled = false;
        overlays.remove(ground);
        overlays.remove(mini);
        thread.invokeLater(() -> {
            if (!enabled)
            {
                sharing.show(false);
                scene.reset();
            }
        });
    }

    private void reload()
    {
        if (!enabled) return;
        scene.refresh();
        sharing.show(config.sharing());
    }

    @Subscribe
    public void onProfileChanged(ProfileChanged e)
    {
        thread.invoke(this::reload);
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged e)
    {
        if (CuteMarkersConfig.GROUP.equals(e.getGroup()) && "sharing".equals(e.getKey()))
            thread.invoke(() -> sharing.show(enabled && config.sharing()));
    }

    @Subscribe
    public void onWorldViewLoaded(WorldViewLoaded e)
    {
        scene.load(e.getWorldView());
    }

    @Subscribe
    public void onWorldViewUnloaded(WorldViewUnloaded e)
    {
        scene.views.remove(e.getWorldView());
        if (scene.views.isEmpty()) store.forget();
    }

    @Subscribe
    public void onMenuEntryAdded(MenuEntryAdded e)
    {
        MenuEntry action = e.getMenuEntry();
        if (action.getType() != MenuAction.WALK && action.getType() != MenuAction.SET_HEADING) return;
        if (!client.isKeyPressed(KeyCode.KC_SHIFT)) return;
        WorldView view = client.getWorldView(action.getWorldViewId());
        Tile tile = view == null ? null : view.getSelectedSceneTile();
        if (tile == null) return;
        WorldPoint p = WorldPoint.fromLocalInstance(client, tile.getLocalLocation());
        Mark mark;
        try { mark = store.region(p.getRegionID()).get(p); }
        catch (IllegalArgumentException invalid) { return; }
        long profile = profiles.getProfile().getId();
        client.getMenu().createMenuEntry(-1).setOption(mark == null ? "Mark" : "Unmark")
            .setTarget("Cute Tile").setType(MenuAction.RUNELITE)
            .onClick(entry -> {
                if (!active(profile)) return;
                Mark now = store.region(p.getRegionID()).get(p);
                if (mark == null && now == null) save(p, new Mark(p, Ink.current(config), ""));
                else if (mark != null && now != null) save(p, null);
            });

        if (mark == null) return;
        Menu sub = client.getMenu().createMenuEntry(-2).setOption("Edit").setTarget("Cute Tile")
            .setType(MenuAction.RUNELITE).createSubMenu();
        option(sub, "Apply current style", () -> edit(profile, p, m -> new Mark(p, Ink.current(config), m.label)));
        if (mark.ink.stamp) option(sub, "Apply stamp fill", () ->
            edit(profile, p, m -> new Mark(p, m.ink.useFill(config), m.label)));
        if (mark.ink.border) option(sub, "Border colour", () -> pick(profile, mark, false));
        if (mark.ink.stamp) option(sub, "Stamp colour", () -> pick(profile, mark, true));
        option(sub, "Label", () -> box.openTextInput("Cute tile label (blank removes it)")
            .value(mark.label)
            .onDone(input -> { thread.invoke(() -> edit(profile, p, m -> new Mark(p, m.ink, input))); })
            .build());
    }

    private static void option(Menu menu, String name, Runnable action)
    {
        menu.createMenuEntry(-1).setType(MenuAction.RUNELITE).setOption(name).onClick(e -> action.run());
    }

    private void pick(long profile, Mark mark, boolean stamp)
    {
        Color before = stamp ? mark.ink.colour : mark.ink.line;
        SwingUtilities.invokeLater(() -> {
            if (!enabled) return;
            var picker = pickers.create(client, before, stamp ? "Stamp colour" : "Border colour", false);
            picker.setOnClose(c -> {
                if (c != null && !before.equals(c))
                    thread.invoke(() -> edit(profile, mark.point,
                        m -> new Mark(m.point, m.ink.tinted(stamp, c), m.label)));
            });
            picker.setVisible(true);
        });
    }

    private boolean active(long profile)
    {
        return enabled && profiles.getProfile().getId() == profile;
    }

    private void edit(long profile, WorldPoint point, Function<Mark, Mark> change)
    {
        if (!active(profile)) return;
        Mark mark = store.region(point.getRegionID()).get(point);
        if (mark != null) save(point, change.apply(mark));
    }

    private void save(WorldPoint point, Mark mark)
    {
        if (mark != null && !mark.ink.visible())
        {
            chat.queue(QueuedMessage.builder().type(ChatMessageType.CONSOLE)
                .runeLiteFormattedMessage("Cute Markers needs a visible border, fill or stamp. Check opacity.").build());
            return;
        }
        store.set(point, mark);
        scene.refresh();
    }
}
