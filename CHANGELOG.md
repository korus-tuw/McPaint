# Changelog

All notable changes of the Fabric port are listed here. The history of the Forge versions is kept in the
[original repository](https://github.com/ichttt/McPaint).

## 26.1.2-1.0 - 2026-12-26

First release of the Fabric port. It is based on Mc Paint 1.20.1-1.0, commit
[f0287e1](https://github.com/ichttt/McPaint/commit/f0287e10d92b1f1326dee7d06c781c98c0223ffe).

### Added

- Support for Minecraft 26.1.2 on Fabric Loader 0.19.3 or newer with Fabric API 0.150.0 or newer (Java 25).
- Russian translation.

### Fixed

- *Export* writes the texture of the block face underneath the picture. The original tried to open a file that
  does not exist, so the export never included the block.
- The Simplified Chinese translation is loaded; its file was named `zn_ch.json` instead of `zh_cn.json`.
- The smallest level of detail of a picture is used where it fits. A wrong index made the original skip it.

### Changed

- The port uses the Fabric APIs for models, rendering and networking instead of Forge capabilities and mixins.
- Painted faces are drawn through the block entity render states of Minecraft 26.1.2, and the painted block borrows
  the model and the colours of the block it replaces through Fabric's block model wrapper.
- Pictures are optimized on one background thread; the result is shared by every block that shows the same picture.
- The stamp preview is shown while either Shift key is held. The original only reacted to the left one.
- The recipes use the data pack format of Minecraft 26.1.

### Removed

- The unused `maxPaintBrightness` option.
- The handling of renamed registry entries in old save games, an event that only exists on Forge.

### Known limitations

- A painted block does not take over light emission, sounds, map colour or blast resistance from the block it
  replaces, and its blocking of sky light is approximated.
- Painted faces show no crack overlay while the block is being broken.
- Painted blocks from worlds of the Forge 1.20.1 version are not converted.
