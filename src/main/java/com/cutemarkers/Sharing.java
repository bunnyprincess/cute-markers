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

import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.game.chatbox.ChatboxPanelManager;
import net.runelite.client.menus.MenuManager;
import net.runelite.client.menus.WidgetMenuOption;

@Singleton
final class Sharing
{
    private final WidgetMenuOption paste = entry("Import");
    private final WidgetMenuOption copy = entry("Export");
    private final WidgetMenuOption clear = entry("Clear");
    @Inject private MenuManager menus;
    @Inject private ChatboxPanelManager box;
    @Inject private ChatMessageManager chat;
    @Inject private MarkerStore store;
    @Inject private MarkerScene scene;
    @Inject private ConfigManager profiles;
    @Inject private ClientThread thread;
    @Inject private CuteMarkersConfig config;
    private boolean shown;

    private static WidgetMenuOption entry(String action)
    {
        return new WidgetMenuOption(action, "Cute Markers", InterfaceID.Orbs.WORLDMAP, InterfaceID.OrbsNomap.WORLDMAP);
    }

    void show(boolean on)
    {
        if (shown == on) return;
        shown = on;
        if (on)
        {
            menus.addManagedCustomMenu(paste, e -> readClipboard());
            menus.addManagedCustomMenu(copy, e -> nearby(false));
            menus.addManagedCustomMenu(clear, e -> nearby(true));
        }
        else
        {
            menus.removeManagedCustomMenu(paste);
            menus.removeManagedCustomMenu(copy);
            menus.removeManagedCustomMenu(clear);
        }
    }

    private void readClipboard()
    {
        try
        {
            String data = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
            Map<WorldPoint, Mark> parsed = MarkerCodec.decode(data, Mark.Ink.current(config), -1);
            if (parsed.isEmpty()) { message("No markers found."); return; }
            confirm("Import " + parsed.size() + " tiles? Existing Cute Markers will be kept.", () -> {
                int added = store.merge(parsed.values());
                scene.refresh();
                message("Imported " + added + ". Skipped " + (parsed.size() - added) + " duplicates.");
            });
        }
        catch (IllegalArgumentException e)
        {
            message("Use valid Cute Markers or Ground Markers JSON, up to 5,000 tiles with a visible style.");
        }
        catch (IOException | UnsupportedFlavorException | IllegalStateException | SecurityException ex)
        {
            message("Could not read marker text from the clipboard.");
        }
    }

    private void nearby(boolean remove)
    {
        Set<Integer> ids = scene.activeRegions();
        ArrayList<Mark> list = new ArrayList<>();
        try
        {
            for (int id : ids) list.addAll(store.region(id).values());
            if (list.isEmpty()) { message("There are no Cute Markers in the loaded regions."); return; }
            if (remove)
            {
                confirm("Clear " + list.size() + " Cute Markers in loaded regions on all floors?", () -> {
                    ArrayList<Mark> current = new ArrayList<>();
                    for (int id : ids) current.addAll(store.region(id).values());
                    if (!list.equals(current)) { message("Markers changed. Please try again."); return; }
                    store.clear(ids);
                    scene.refresh();
                    message("Cleared " + list.size() + " Cute Markers.");
                });
            }
            else
            {
                String json = MarkerCodec.encode(list);
                if (list.size() > 5000 || json.length() > 2_000_000)
                {
                    message("Too many markers. Export a smaller area.");
                    return;
                }
                Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(json), null);
                message("Copied " + list.size() + " Cute Markers from loaded regions.");
            }
        }
        catch (IllegalArgumentException ex) { message("A saved region is unreadable. No changes made."); }
        catch (IllegalStateException | SecurityException ex) { message("The clipboard is unavailable."); }
    }

    private void confirm(String prompt, Runnable action)
    {
        long id = profiles.getProfile().getId();
        box.openTextMenuInput(prompt)
            .option("Yes", () -> thread.invoke(() -> {
                if (!shown || profiles.getProfile().getId() != id) return;
                try { action.run(); }
                catch (IllegalArgumentException ex) { message("A region could not be read. Nothing was overwritten."); }
            }))
            .option("No", () -> { })
            .build();
    }

    private void message(String text)
    {
        chat.queue(QueuedMessage.builder().type(ChatMessageType.CONSOLE)
            .runeLiteFormattedMessage("Cute Markers: " + text).build());
    }
}
