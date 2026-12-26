# Neptunium

A client-side Fabric mod for Minecraft 1.21.11 that reduces stutters while chunks are loading. The game looks exactly the
same with it. It is made for low-end devices, and to be used **together with**
[Sodium](https://modrinth.com/mod/sodium) and [Lithium](https://modrinth.com/mod/lithium).

## What it does

While you explore, the game has to fit the work for new chunks in between the frames. Whenever that takes too long, you
notice a stutter. Neptunium changes four things about that:

- **Spreads chunks over several frames.** The server sends chunks in batches, and the game applies a whole batch before it
  renders the next frame. Neptunium gives this work, and the work for the light of new chunks, a time limit per frame. The
  limit grows if chunks start to pile up, so they don't load slower.
- **Creates less garbage.** Java regularly has to pause the game to clean up memory. The light engine copies a list of all
  loaded chunk sections every time that any of them changes. Neptunium only copies the parts that have changed. It also
  remembers how blocks and biomes are decoded when chunks are read from the disk.
- **Doesn't save unchanged chunks** (singleplayer). The game writes every chunk back to the disk right after loading it,
  even if nothing has changed. Neptunium only skips chunks that are the same as on the disk.
- **Gives rendering priority.** The game only prefers rendering over background work if the CPU has more than 4 cores.
  Neptunium lowers the priority of the background work on all devices. This has an effect on Windows. On Linux, Java
  ignores priorities by default.

There are no options, because there is nothing to trade off.

## Results

Frames that took longer than 20 ms within 15 seconds, on top of Sodium 0.8.15 and Lithium 0.21.4 (average of 3 runs):

| Scene | Without Neptunium | With Neptunium |
| --- | --- | --- |
| Flying at 33 blocks per second | 48 | 18 |
| After teleporting to unloaded terrain | 31 | 15 |

Without Sodium and Lithium, it's 73 and 37 while flying, and 35 and 13 after teleporting (average of 2 runs).

On the same route, the game wrote 3885 chunks to the disk without Neptunium, and 2 with it. Chunks were ready to be rendered
at the same time or slightly earlier.

This was measured in singleplayer, with a render distance of 16, a limit of 60 FPS and 2 GB of memory. To imitate a slow
CPU, the game only got 2 cores and Java's basic compiler. Thread priorities were turned on, as they are on Windows. The
drawing itself was left out, so the results don't depend on the GPU. If your GPU is too slow for the game, this mod won't
change that.

**Where it doesn't help:**

- **Multiplayer:** with Sodium and Lithium, there was no measurable difference on a server in several runs. Most of the work
  that Neptunium saves is done by the server that singleplayer runs in the background.
- **Generating new terrain** in singleplayer. That creates much more garbage than loading it. The garbage collector below
  does help with that.

## Recommended: change the garbage collector

Most of the remaining stutters are pauses of Java's default garbage collector, which a mod can't replace. You can, in the
settings of your launcher. Replace the JVM arguments with these:

```
-Xmx2G -XX:+UseZGC -XX:+ZGenerational
```

In the same scenes, the average time that the game was stuck changed like this:

| Scene | Default, without Neptunium | Default, with Neptunium | ZGC, without Neptunium | ZGC, with Neptunium |
| --- | --- | --- | --- | --- |
| Flying | 240 ms | 138 ms | 81 ms | 29 ms |
| After teleporting | 185 ms | 132 ms | 180 ms | 62 ms |

While generating new terrain, it went down from about 500 ms to 70 ms within 40 seconds, with and without Neptunium.

ZGC needs more memory and CPU time in the background. Go back to the old arguments if the game gets slower or runs out of
memory.

## Installation

Install [Fabric Loader](https://fabricmc.net/use/) 0.18.4 or newer and put the jar into your `mods` folder. Nothing else is
required. Servers don't need it, and it works on servers without it.

## Compatibility

Tested in several combinations with Sodium, Sodium Extra, Lithium, C2ME, ScalableLux, FerriteCore, EntityCulling, ImmediatelyFast,
MoreCulling, BadOptimizations, Dynamic FPS, ThreadTweak, Iris, Mod Menu and Fabric API.

If you suspect that one of the features causes a problem, you can turn it off with a JVM argument that lists the affected
mixins, for example `-Dneptunium.disable=PacketProcessor,ClientLevel`:

| Feature | Mixins |
| --- | --- |
| Time limit for chunks and light | `PacketProcessor,ClientLevel` |
| Light engine | `LightSectionStorage` |
| Decoding blocks and biomes | `PalettedContainerFactory` |
| Not saving unchanged chunks | `SerializableChunkData` |
| Priority of background work | `Util` |

## Building

```
./gradlew build
```

The jar is in `build/libs`. The benchmark is described in `build.gradle`.

## License

[MIT](LICENSE)
