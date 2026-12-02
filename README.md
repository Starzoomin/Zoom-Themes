# Frost Themes

**21 hand-tuned UI themes in one mod: three for every colour of the rainbow.**
Screens, HUD, tooltips and PvP items all change together, and you can switch any part (or any single item) back to vanilla.

> Fabric · Minecraft **26.3** · client-side
>
> **[⬇ Download the latest version](../../releases/latest)**

---

## The themes

| Colour | Themes |
|---|---|
| 🔴 Red | **Fire** (rising flames, embers) · **Redstone** (glowing dust circuits) · **Crimson Nether** (fungi, weeping vines, spores) |
| 🟠 Orange | **Lava** (flowing molten rivers) · **Sunset** (striped setting sun, cloud streaks) · **Autumn** (falling maple leaves) |
| 🟡 Yellow | **Honey** (honeycomb) · **Sunlight** (golden rays, drifting dust) · **Lightning** (storm clouds, scattered bolts, rain) |
| 🟢 Green | **Forest** (branches, leaves, fireflies) · **Emerald** (cut-gem facets, sparkles) · **Toxic Slime** (drips, bubbles) |
| 🩵 Light Blue | **Tide** (light blue waves) · **Frost** (frost ferns, snowflakes, navy and ice blue) · **Sky** (fluffy clouds, birds) |
| 🔵 Indigo | **Deep Ocean** (light rays, bubbles) · **Midnight** (crescent moon, stars) · **Ender** (the End's void, ender particles) |
| 🟣 Violet | **Galaxy** (nebula, stars) · **Amethyst** (geode facets, crystal clusters) · **Enchanted** (glowing runes) |

## What each theme changes

- **Every screen**: inventory, chests, furnaces, anvil, smithing table, loom, stonecutter, enchanting table, villagers and more, each with its own themed background. Backgrounds only sit behind panels, never behind slots or text, so items stay easy to read.
- **Fixed layouts**: several screens in Tide UI Essentials drew their slots in the wrong place (anvil, grindstone, stonecutter, smithing, loom, cartography, enchanting, blast furnace, smoker). All of them line up with Minecraft's real slots.
- **HUD**: hotbar, hearts, armour bar, XP and jump bar, plus a themed **hunger icon** per theme (flame, magma ball, honeycomb, leaf, snowflake, moon, chorus fruit, ...).
- **Status hearts stay readable**: absorption, poison and wither hearts always contrast with the theme's own hearts.
- **Tooltips**: a dark, theme-tinted hover tooltip with a coloured frame.
- **Buttons and sliders** in the theme's colours.
- **XP level number** in the theme's colour (works with VanillaHUD too).
- **AppleSkin support**: the saturation outlines follow the shape of the theme's hunger icon, and the flashing "how much this food restores" preview uses the themed icons.
- **PvP items**: the mace, golden apple, golden carrot, enchanted golden apple, totem, bow, crossbow, trident, rocket, end crystal, elytra (and Wing-Lytra's wing item) and the diamond and netherite tools and spears are recoloured to match. Golden food stays gold; netherite stays dark but takes on the theme colour; diamond stays blue in warm themes.

## Settings

Open **Mod Menu → Frost Themes**: one glass panel with a sidebar.

- **Themes**: every theme, grouped by colour, as cards with its icon. Click one and the game switches instantly. **Off** returns to plain Minecraft.
- **Parts**: switch any part between *Themed* and *Vanilla*: screen backgrounds, buttons, tooltips, hotbar, hearts, hunger bar, armour bar, XP bar, items. Also:
  - *XP number in theme colour*: on/off
  - *Hide container contents list*: hides the "1 x Item … and 18 more" text under shulker boxes (handy with a shulker preview mod)
  - *Keep chat above hearts*: the chat moves up when absorption hearts (golden apples, totems) or the armour bar would cover it
- **Items**: every themed item with the texture it uses right now. Click one to pick its texture from **any** theme, or vanilla, all shown side by side. Mix and match, e.g. Lightning's sword with Fire's mace.
  - *Mace style* and *End crystal style*: **Regular** (soft pastel tones), **Subtle** (close to plain, just a faint tint) or **Vivid** (the theme's rich, full colour)
- **Presets**: save your whole item setup under a name and load it back with one click.
- **Looks**: the panel's own colour (matches your theme by default, or pick one), style (glass, solid or clear), what shows behind it (the game clearly, dimmed or blurred), size, sound set (Frost, Crystal, Bubbly, Pling, Soft or Classic), volume and animations.

Part and item changes are applied with one quick reload when you press **Apply changes** or close the panel.

All settings live in `config/frost-themes.json`.

## Requirements

| | |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 or newer |
| [Fabric API](https://modrinth.com/mod/fabric-api) | required |
| [Mod Menu](https://modrinth.com/mod/modmenu) | optional, needed for the settings screens |
| [AppleSkin](https://modrinth.com/mod/appleskin) | optional, its overlays get themed when installed |
| Java | 25 |

## Installation

1. Download `Frost-Themes-1.2.4.jar` from the [Releases page](../../releases/latest).
2. Put it in your `mods` folder with Fabric API.
3. Start the game, open **Mod Menu → Frost Themes**, and pick a theme.

You don't need the separate *Tide UI* or *Tide PvP* resource packs: everything is inside the mod. When you pick a theme, any of those loose zips you have enabled are switched off, so they can't show through a part you've set to vanilla.

## How it works

Frost Themes adds one resource pack, **Frost Themes**, that is always on and always at the top of your pack list. Every time resources load it serves the chosen theme's files from inside the mod, leaving out any part or item you've switched to vanilla, and taking each swapped item from the theme you picked for it. Changing a theme or a setting is just a resource reload.

## Compatibility

- **Fresh Animations, Vanilla Tweaks and other resource packs**: work as usual; Frost Themes only replaces the UI, HUD, tooltip and PvP item textures.
- **VanillaHUD (OneConfig)**: leave its XP level colour on white so the theme colour shows through.
- **AppleSkin**: supported (see above).

## Building from source

The build compiles against the Minecraft 26.3 jar from your launcher (`%APPDATA%/.minecraft/versions/26.3`), so start 26.3 once from the official launcher first. Mod Menu is a compile-only dependency: point the `modmenu` line in `build.gradle` at your copy. Also put the two `fabric-resource-loader-v0` / `-v1` jars (found inside the Fabric API jar under `META-INF/jars/`) in a `libs/` folder.

```
gradlew build
```

The jar ends up in `build/libs/`.

## Credits

- Based on **Tide UI Essentials** and **Tide PvP Essentials** by the author.
- AppleSkin's saturation sheet layout from [AppleSkin](https://github.com/squeek502/AppleSkin) (public domain); the outlines are redrawn per theme.
- Idea, design and testing by Starzoom.

## License

MIT: do whatever you like with it, just keep the license notice. See [LICENSE](LICENSE).
