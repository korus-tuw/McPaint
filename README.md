# Mc Paint for Fabric

[![Release](https://img.shields.io/github/release/korus-tuw/McPaint?label=release)](https://github.com/korus-tuw/McPaint/releases/latest)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.1.2-62B47A)](https://www.minecraft.net/)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-DBB797)](https://fabricmc.net/)
[![Java](https://img.shields.io/badge/Java-25%2B-ED8B00)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue)](LICENSE)
[![Original mod](https://img.shields.io/badge/based%20on-Mc%20Paint%20by%20ichttt-e05d44)](https://github.com/ichttt/McPaint)

**Unofficial port of [Mc Paint](https://github.com/ichttt/McPaint) by [ichttt](https://github.com/ichttt) from Forge 1.20.1 to Fabric for Minecraft 26.1.2.**

Paint on your blocks! Right-click a block with a brush and draw on its faces, pixel by pixel, with a simple
in-game editor. Copy pictures with a stamp and put them on other blocks.

![Creeper faces painted on oak planks and stone, an orange line on a grass block](docs/images/showcase.png)

<p align="middle">
  <img src="docs/images/editor.png" alt="The painting editor" width="49%">
  <img src="docs/images/stamp-preview.png" alt="The stamp shows its picture while Shift is held" width="49%">
</p>

## Features

- **Paint on almost any block.** The block keeps its look and behaviour; the paint is an extra layer on its faces.
- **In-game editor** with pencil, fill bucket, eraser and colour picker, 12 preset colours and free RGB with
  transparency, brush sizes, picture rotation and 20 steps of undo/redo.
- **Resolution from 8×8 up to 128×128** per block face, chosen before you start drawing.
- **Stamp** copies a picture from one block face and applies it to another.
- **Export** any picture as a PNG file.
- **Performance friendly**: pictures are merged into few rectangles in the background, with an optional
  distance-dependent level of detail.
- **Translations**: English, German, Simplified Chinese and Russian.

## Requirements

| | |
|---|---|
| Minecraft | 26.1.2 |
| Fabric Loader | 0.19.3 or newer |
| Fabric API | 0.150.0 or newer |
| Java | 25 or newer |

The mod works in singleplayer and on servers. On a server it has to be installed on the server **and** on the
clients; nothing needs to be installed on a plain client that joins a server without it.

## Installation

1. Download `mcpaint-26.1.2-1.0.jar` from the [latest release](https://github.com/korus-tuw/McPaint/releases/latest).
2. Put it into the `mods` folder of your Fabric installation, next to the Fabric API jar.
3. Start the game with the Fabric Loader 26.1.2 profile.

## How to use

### Crafting

| Brush | | | Stamp | | |
|---|---|---|---|---|---|---|
| Wool | Wool | Wool | | Planks | |
| | Stick | | | Stick | |
| | Stick | | Wool | Wool | Wool |

Any colour of wool and any kind of planks works. Both items are also found in the creative inventory under
*Tools and Utilities*. A brush has 32 uses; every time it opens the editor costs one.

### Painting

1. Right-click the side of a block with the brush and choose the resolution.
2. Draw. The texture of the block is shown underneath the picture as a guide.
3. Click **Done**. Leaving the editor with Esc discards the drawing.

| Control | Action |
|---|---|
| Left mouse, click or drag | Draw with the selected tool |
| **Pencil**, **Fill**, **Eraser**, **Picker** | Select the tool |
| **<** and **>** | Brush size of the pencil and the eraser |
| Colour buttons and sliders | Pick a colour and its transparency |
| **Turn L** / **Turn R** | Rotate the picture |
| **Undo** / **Redo**, `Ctrl+Z` / `Ctrl+Shift+Z` | Step back and forth through the last 20 changes |
| **Export** | Save the picture as a PNG file in the `paintings` folder of the game directory |

Only plain, solid, full blocks can be painted: no stairs, slabs, glass, blocks with an inventory, and so on.
Sides that are covered by a neighbouring block cannot be painted. Right-clicking a painted block with the brush
opens its picture again; drawing a completely empty picture and clicking Done removes the paint from that side.

### Stamp

- **Sneak and right-click** a painted block face to copy its picture onto the stamp.
- **Right-click** a block with a loaded stamp to put the picture there. By default the picture opens in the editor
  for a last touch; with `directApplyStamp=true` it is applied immediately.
- **Hold Shift** to see the picture of the stamp in your hand.
- **Sneak and right-click** the air to clear the stamp.

## Configuration

The file `config/mcpaint-client.properties` is created in the game directory at the first start and is read at
startup. It only affects the local client.

| Option | Default | Meaning |
|---|---|---|
| `directApplyStamp` | `false` | Stamps put their picture on the block directly, without the editor |
| `optimizePictures` | `true` | Merge the pixels of a picture into fewer rectangles in the background, which costs far less frame time once it is done |
| `maxPaintRenderDistance` | `128` | Distance in blocks up to which pictures are drawn (64 to 256) |
| `enableMipMaps` | `false` | Draw simplified versions of pictures on distant blocks; experimental |
| `maxMipSize` | `0.8` | How much simpler a simplified picture has to be to be used (0.0 to 1.0) |
| `maxTotalColorDiffPerMip` | `6` | How much colours may differ in total for pixels to be merged in a simplified picture (0 to 50) |
| `maxSingleColorDiffPerMip` | `4` | The same for a single colour channel (0 to 20) |

## Building from source

You need a Java 25 JDK. Everything else is downloaded by Gradle on the first run:

```shell
./gradlew build
```

The mod jar ends up in `build/libs/`. `./gradlew runClient` starts a development client with the mod.

## Branches

This repository is a fork, and its branches follow the naming of the original:

| Branch | Content |
|---|---|
| `26.1.x` | **The Fabric port for Minecraft 26.1.2** (default branch) |
| `1.20.x` | The original Forge code for Minecraft 1.20.1 by ichttt, untouched |
| `1.13` … `1.19.x`, `master` | Older Forge versions, in the original repository |

## Differences from the original

The port keeps the features and the behaviour of Mc Paint 1.20.1-1.0 and was rewritten for the Fabric toolchain
and the rendering pipeline of Minecraft 26.1.2. See [CHANGELOG.md](CHANGELOG.md) for the details. In short:

- **Fixed:** *Export* now includes the texture of the block underneath the picture. The original could not locate
  that texture and never wrote it.
- **Fixed:** the Simplified Chinese translation is loaded. Its file was misnamed in the original.
- **Improved:** the stamp preview is shown for both Shift keys, not only for the left one.
- **Added:** a Russian translation.
- **Not carried over:** the unused `maxPaintBrightness` option and the handling of renamed registry entries.

### Known limitations

- A painted block does not take over light emission, sounds, map colour or blast resistance from the block it
  replaces. The blocking of sky light is approximated.
- Painted faces show no crack overlay while the block is being broken, as in the original.
- Painted blocks from worlds of the Forge 1.20.1 version are not converted.
- There is no settings screen; the configuration file is the only way to change the options.

The port was verified in Minecraft 26.1.2 with Fabric Loader 0.19.3 and Fabric API 0.150.0, both alone and
together with Sodium 0.8.12, Iris 1.10.9 (without a shader pack), Continuity 3.0.1, MoreCulling 1.7.0,
ImmediatelyFast 1.15.2 and Better Block Entities 1.3.4. Other versions and mod combinations are untested.

## Issues and contributing

Bug reports and pull requests for the Fabric port are welcome here. Please do not report problems of this port to
the original author. For the Forge versions, turn to [ichttt/McPaint](https://github.com/ichttt/McPaint).

## Credits and license

Mc Paint was created by [ichttt (Tobias Hotz)](https://github.com/ichttt) with contributions from
[Nyfaria (Anthony Jones)](https://github.com/Nyfaria) and is published on
[CurseForge](https://www.curseforge.com/minecraft/mc-mods/mc-paint). The screenshot below comes from the original
mod.

![Paintings on walls, from the original mod](docs/images/original-preview.png)

This fork is licensed under the [GNU General Public License v3.0](LICENSE), like the original mod.

---

## Кратко по-русски

**Mc Paint для Fabric** — неофициальный порт мода [Mc Paint](https://github.com/ichttt/McPaint) автора ichttt с
Forge 1.20.1 на Fabric для Minecraft 26.1.2. Мод позволяет рисовать на гранях блоков прямо в игре.

- **Установка:** положите `mcpaint-26.1.2-1.0.jar` из [последнего релиза](https://github.com/korus-tuw/McPaint/releases/latest)
  в папку `mods` вашей сборки Fabric 26.1.2. Нужны Fabric Loader 0.19.3+, Fabric API 0.150.0+ и Java 25+.
- **Кисть** крафтится как кирка, но из трёх шерстин и двух палок. Правый клик по грани блока открывает выбор
  разрешения (8×8 … 128×128) и редактор. `Ctrl+Z` и `Ctrl+Shift+Z` — отменить и вернуть.
- **Штамп** — доска, палка и три шерсти снизу. Клик сидя по раскрашенному блоку копирует рисунок, правый клик по
  другому блоку переносит его туда, зажатый Shift показывает рисунок в руке.
- **Экспорт** сохраняет рисунок как PNG в папку `paintings` в папке игры.
- Настройки — в файле `config/mcpaint-client.properties`. Ошибки порта пишите сюда, а не автору оригинала.
