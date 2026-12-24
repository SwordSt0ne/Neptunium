# Neptunium

A client-side Fabric mod for Minecraft 1.21.11 that keeps the game smooth on low-end devices. It is made to be used
**together with** [Sodium](https://modrinth.com/mod/sodium) and [Lithium](https://modrinth.com/mod/lithium): they make
the game do the same work faster, Neptunium makes sure that there is only as much work as your device can handle.

If your device reaches the target frame rate (60 FPS by default), the game looks exactly like it does without the mod.

## What it does

**Adaptive quality.** Neptunium measures how long the CPU and the GPU take for each frame. While the target frame rate
can't be reached, it finds out what is holding the game back and lowers that first:

| Bottleneck | What is lowered |
| --- | --- |
| Pixels (weak or integrated GPU) | Resolution of the world. The interface and your hand stay sharp, and the image is sharpened after upscaling. |
| Terrain (weak GPU, large view distance) | Distance of the fog. Sodium skips chunks that are hidden by it. Nothing is reloaded, unlike when changing the render distance. |
| CPU | Distance of entities and block entities, number of particles |

Quality comes back step by step as soon as there is room for it. Players and hostile mobs always keep their vanilla
distance, because not seeing them would be a disadvantage.

**Fixed limits.** Every limit can also be set by hand: resolution, entity and block entity distance, number of
particles, and how often blocks spawn ambient effects.

**Unfocused FPS.** The frame rate is limited to 15 FPS while you are in another window.

## Results

Average FPS on top of Sodium 0.8.15 and Lithium 0.21.4, at 1280x720 and a render distance of 8:

| Scene | Without Neptunium | Default options | Potato preset |
| --- | --- | --- | --- |
| Terrain | 7.9 - 9.0 | 16.3 (1.9x) | 19.8 (2.4x) |
| 350 mobs | 7.3 - 7.9 | 14.7 (1.9x) | 17.9 (2.3x) |
| Particles | 6.8 - 7.3 | 16.1 (2.3x) | 18.3 (2.6x) |

This was measured with a software renderer (Mesa llvmpipe on 4 cores), which behaves like an extremely slow GPU. Expect
gains like these where the GPU is the bottleneck, as it is on most devices with integrated graphics. They will be
smaller if the CPU is the bottleneck, and there is nothing to gain if your device already reaches the target.

Without Sodium the gains are smaller, because the terrain can't be reduced: 1.2x to 1.6x in the last two scenes.

You can repeat this with `./gradlew benchmark -PbenchMods=sodium,lithium`, and with `-PwithoutNeptunium` to compare.

## Installation

Install [Fabric Loader](https://fabricmc.net/use/) 0.18.4 or newer and put the jar into your `mods` folder. Fabric API
isn't needed. Sodium and Lithium aren't required, but you should use them.

The options are in the video settings, with and without Sodium, and in [Mod Menu](https://modrinth.com/mod/modmenu).
Start with one of the presets:

- **Quality** stays close to vanilla, even if the target can't be reached
- **Balanced** is the default
- **Potato** is for devices that struggle to run the game at all, and always looks worse than vanilla

The F3 screen shows the quality that is currently used.

## Compatibility

Tested with all of these installed at once: Sodium, Sodium Extra, Lithium, FerriteCore, EntityCulling, ImmediatelyFast,
MoreCulling, BadOptimizations, Dynamic FPS, Iris, Mod Menu and Fabric API.

- **Iris:** the resolution isn't scaled while a shader pack is active. Use the render scale of the shader pack instead.
- **Dynamic FPS:** takes care of the frame rate in the background, Neptunium's own limit is turned off.
- **Without Sodium:** the distance of the fog isn't changed, because vanilla renders the terrain behind it anyway.

Outlines of glowing entities look thicker while the resolution is lowered.

## Building

```
./gradlew build
```

The jar is in `build/libs`. The options for testing with other mods are described in `build.gradle`.

## License

[MIT](LICENSE)
