# Cute Markers

A RuneLite plugin by **littlebunny**. Paint OSRS tiles with a cute pixel stamp,  patterned borders, or both ^-^. The default is a mint dashed border and a pink heart.

![Five stamps with filled and outline variants, five borders and four sizes](preview.png)

## Mark your first tile

1. Enable **Cute Markers** in RuneLite and open its settings.
2. Hold **Shift** over an empty tile to preview the design. Right-click while still holding Shift and choose **Mark Cute Tile**.
3. Change the settings and mark another tile. The first tile keeps its design, even after you log out.
4. Shift + right-click a saved marker for **Edit Cute Tile** or **Unmark Cute Tile**. Choose **Apply current style** to replace its design while keeping its label. You can also change either visible layer's colour from this submenu. A blank label removes the text.

RuneLite's standard **Mark Tile** option still belongs to Ground Markers. These plugins have separate saved tiles. If you mark the same location in both plugins their drawings can overlap.

## Stamp fill

Under **Stamps**, tick **Fill opacity**. Set **Fill amount** from 0 (clear) to 255 (opaque). Start at 48 for a soft tint. The fill follows the stamp colour automatically, even when you recolour a saved stamp. The picker still controls the stamp's own opacity.

- **Whole tile** replaces the dark ground shading with the stamp colour. It also works with the border turned off.
- **Stamp interior** adjusts the centre of the pixel shape and keeps its rim at the colour picker's opacity. This overrides **Stamp style** while active and leaves the ground shading alone.

The checkbox starts off. To update a saved stamp, Shift + right-click it and choose **Edit Cute Tile → Apply stamp fill**. This keeps its shape, colours, border and label. To restore the original shading, untick the box and repeat the same step.

![The same green border and pink heart with original shading, whole tile tint and stamp interior tint](stamp-fill.png)

## Settings

| Setting | What it does |
| --- | --- |
| Show border and Show stamp | Enable either layer or both. A completely invisible design cannot be saved. |
| Border pattern | Solid, dashed, dotted, or a series of little pixel hearts or stars at corners and midpoints. |
| Corner accents | Add a heart or star to each corner of the solid, dashed and dotted patterns. |
| Border width | Choose 1 to 8 pixels. Small motifs scale in steps to keep their edges clear. |
| Border colour and Stamp colour | Click each swatch to select its colour and opacity independently. |
| Borders → Fill opacity | Darken the ground inside the tile border. Set to 0 for clear or 255 for black. A whole tile stamp fill replaces this shading. |
| Stamps → Fill opacity | Enable the stamp colour tint, then choose its amount and area. |
| Stamp shape | Heart, star, crescent moon, circle or sun. |
| Stamp size | Tiny, small, medium or large relative to the tile. |
| Stamp style | Filled or outline. A custom stamp interior fill takes priority. |
| Preview on Shift | Shows an unsaved example under the cursor while Shift is held. |
| Draw tiles on minimap | Shows saved positions as small squares using the border or stamp colour. |
| Import / export / clear | Adds the options below to the world map orb. |

Tiny stamps and decorations may lose detail at low camera angles or at a distance. Try a larger size or a filled stamp. The preview above uses the plugin renderer on sample terrain.

## Sharing and storage

Right-click the **world map orb** by the minimap and choose an option ending in **Cute Markers**.

- **Export** copies Cute Markers in loaded regions on all floors to the clipboard. This includes their colours, labels and styles.
- **Import** reads a JSON list from the clipboard and asks for confirmation. It skips coordinates already saved by Cute Markers. It accepts up to 5,000 markers and 2 million characters per list.
- **Clear** asks before removing Cute Markers in loaded regions, including other floors. Export first to keep a backup.

To copy a set of standard markers, use **Export Ground Markers** and then **Import Cute Markers**. Standard imports inherit the current style and use the supplied tile colour for enabled borders. Existing Ground Markers stay intact. Hiding Ground Markers after copying can prevent double outlines.

Settings and tiles belong to the current RuneLite profile. Tile data uses its own group, separate from the style settings. RuneLite instance coordinates allow a marker to reappear when the corresponding room is encountered again.

## Development

This repository is the plugin source. With a recent Gradle and JDK 17 or 21, use `gradle markerChecks` for offline rendering and data tests, or `gradle run` to start a RuneLite developer client. The project targets Java 11 bytecode. For Jagex accounts, see [RuneLite's developer login guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).

The separate personal Windows test launcher is excluded from this repository. The plugin uses RuneLite's menus, overlays, configuration, colour picker and chatbox. It reads the clipboard only when importing and writes it only when exporting. It does not send marker data to an external service. Standard RuneLite profile sync settings apply.

## Credits

Original pixel stamps and patterns by littlebunny. Ground marker integration adapted from the [RuneLite Ground Markers plugin](https://github.com/runelite/runelite/tree/master/runelite-client/src/main/java/net/runelite/client/plugins/groundmarkers) under the BSD 2-Clause licence. See [LICENSE](LICENSE).
