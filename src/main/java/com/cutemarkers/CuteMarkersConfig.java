package com.cutemarkers;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(CuteMarkersConfig.GROUP)
public interface CuteMarkersConfig extends Config
{
    String GROUP = "cutemarkers";

    enum Pattern { SOLID, DASHED, DOTTED, HEARTS, STARS }
    enum Corners { NONE, HEARTS, STARS }
    enum Stamp { HEART, STAR, MOON, CIRCLE, SUN }
    enum Size
    {
        TINY(.23), SMALL(.39), MEDIUM(.58), LARGE(.79);

        final double fraction;
        Size(double fraction) { this.fraction = fraction; }
    }
    enum Style { FILLED, OUTLINE }
    enum FillArea
    {
        TILE("Whole tile"), STAMP("Stamp interior");

        private final String name;
        FillArea(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }
    int DEFAULT_TINT = 48;

    @ConfigSection(name = "Borders", description = "For new tiles or Apply current style", position = 0)
    String BORDERS = "borders";

    @ConfigItem(keyName = "border", name = "Show border", position = 0, section = BORDERS,
        description = "Draw a tile border. Turn off for just a stamp.")
    default boolean border() { return true; }

    @ConfigItem(keyName = "pattern", name = "Border pattern", position = 1, section = BORDERS,
        description = "Hearts and Stars place pixel shapes at corners and edge centres.")
    default Pattern pattern() { return Pattern.DASHED; }

    @Alpha
    @ConfigItem(keyName = "borderColour", name = "Border colour", position = 2, section = BORDERS,
        description = "Border and corner colour, including opacity.")
    default Color borderColour() { return new Color(137, 255, 207, 198); }

    @Range(min = 1, max = 8)
    @ConfigItem(keyName = "width", name = "Border width", position = 3, section = BORDERS,
        description = "Line width in pixels. Also adjusts the size of dots and decorations.")
    default int width() { return 2; }

    @ConfigItem(keyName = "corners", name = "Corner accents", position = 4, section = BORDERS,
        description = "Put a pixel heart or star at each corner of solid, dashed or dotted lines.")
    default Corners corners() { return Corners.NONE; }

    @Range(min = 0, max = 255)
    @ConfigItem(keyName = "fill", name = "Fill opacity", position = 5, section = BORDERS,
        description = "Darken the tile inside the border. Whole tile stamp fill replaces this shade.")
    default int fill() { return 0; }

    @ConfigSection(name = "Stamps", description = "For new tiles or Apply current style", position = 1)
    String STAMPS = "stamps";

    @ConfigItem(keyName = "stamp", name = "Show stamp", position = 0, section = STAMPS,
        description = "Draw a pixel stamp, with or without a border.")
    default boolean stamp() { return true; }

    @ConfigItem(keyName = "shape", name = "Stamp shape", position = 1, section = STAMPS,
        description = "Choose a pixel heart, star, crescent moon, circle or sun.")
    default Stamp shape() { return Stamp.HEART; }

    @Alpha
    @ConfigItem(keyName = "stampColour", name = "Stamp colour", position = 2, section = STAMPS,
        description = "Stamp colour and opacity, independent of the border.")
    default Color stampColour() { return new Color(255, 132, 207, 228); }

    @ConfigItem(keyName = "size", name = "Stamp size", position = 3, section = STAMPS,
        description = "Tiny, small, medium or large. Scales with the tile when you zoom.")
    default Size size() { return Size.MEDIUM; }

    @ConfigItem(keyName = "style", name = "Stamp style", position = 4, section = STAMPS,
        description = "Outline leaves the inside of the stamp clear.")
    default Style style() { return Style.FILLED; }

    @ConfigItem(keyName = "stampFillEnabled", name = "Fill opacity", position = 5, section = STAMPS,
        description = "Use the stamp's colour for a separate translucent fill. Apply to a saved tile via Edit Cute Tile.")
    default boolean stampFillEnabled() { return false; }

    @Range(min = 0, max = 255)
    @ConfigItem(keyName = "stampFillAmount", name = "Fill amount", position = 6, section = STAMPS,
        description = "Opacity of the stamp-coloured fill only. 0 is transparent, 255 is opaque.")
    default int stampFillAmount() { return DEFAULT_TINT; }

    @ConfigItem(keyName = "stampFillArea", name = "Fill area", position = 7, section = STAMPS,
        description = "Whole tile replaces black shading. Stamp interior overrides Stamp style and keeps the rim at the picker opacity.")
    default FillArea stampFillArea() { return FillArea.TILE; }

    @ConfigSection(name = "Map and preview", description = "Global options for all markers", position = 2)
    String MAP = "map";

    @ConfigItem(keyName = "preview", name = "Preview on Shift", position = 0, section = MAP,
        description = "Hold Shift over an unmarked tile to preview the current settings.")
    default boolean preview() { return true; }

    @ConfigItem(keyName = "minimap", name = "Draw tiles on minimap", position = 1, section = MAP,
        description = "Show a small coloured square for each saved tile.")
    default boolean minimap() { return false; }

    @ConfigItem(keyName = "sharing", name = "Import / export / clear", position = 2, section = MAP,
        description = "Add options to the world map orb. Imported markers never replace an existing Cute Marker.")
    default boolean sharing() { return true; }
}
