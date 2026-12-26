# Pipe Slide for Hytale

A mod for the game [Hytale](https://hytale.com): build pipes, jump on, and slide along them.

![A player sliding along a pipe above a river](docs/images/slide.webp)

| | |
|---|---|
| ![Sliding down a cliff](docs/images/slide-cliff.jpg) | ![Sliding over a river in the evening](docs/images/slide-evening.jpg) |
| ![Keeping balance on a pipe by day](docs/images/slide-day.jpg) | ![A long circuit that glows at night](docs/images/circuit-night.jpg) |

And in first person:

![The view of a sliding player](docs/images/first-person.webp)

## What it does

- **Build freely.** Pipes connect by themselves and become straight parts, corners or slopes.
- **Choose your corners.** The Slide Pipe turns at a sharp 90 degrees, the Smooth Slide Pipe cuts the corner at 45. Mix them as you like.
- **Go diagonal.** Place pipes corner to corner and they become one straight diagonal bar. Diagonals climb and drop too.
- **Glow in the dark.** The lines of the pipes light up, with a soft blue light around them.
- **Slide the way you look.** Touch a pipe and you head for the end you are looking at.
- **Gain speed.** From 6 up to 18 blocks per second, and you keep it in corners and on slopes.
- **Jump off when you want.** You keep your momentum. Land on a pipe and you slide again.
- **Play together.** Several players can slide on the same pipe without bumping into each other.
- **Made for real connections.** When lag would throw you off, the mod catches you and takes you along the pipe.

## Play

You need a Hytale **0.8** server.

1. Download the `.jar` file of the [latest release](https://github.com/DjCtavia/hytale-pipe-slide/releases/latest).
2. Put it in the `mods` folder of the server.
3. Restart the server.

Players have nothing to install.

In Creative mode, find the **Slide Pipe** and the **Smooth Slide Pipe** with the metal blocks, place a few in a row, and step on.

To craft them, use the **Tinkering** tab of a **level 2** Workbench, where the rails are:

| You get | From |
|---|---|
| 8 Slide Pipes | 2 Copper Ingots, 1 Essence of Lightning |
| 1 Smooth Slide Pipe | 1 Slide Pipe |
| 1 Slide Pipe | 1 Smooth Slide Pipe |

| While sliding | |
|---|---|
| Look around | Works as usual, and does not change your direction |
| Jump | Leaves the pipe |
| Walking keys | Do nothing until the slide ends |

If you changed the jump key of the game, set **Jump off a pipe** to the same key in the controls. Otherwise, at high speed, you may have to press it for longer.

To try a ready-made track, open `/prefab list` and pick `PipeSlide/TestTrack`.

## Make your own pipe

Any asset pack can add pipes with their own look, height and corners, without Java. See [the guide](docs/make-your-own-pipe.md).

## Build it yourself

You only need [Java 25](https://adoptium.net/). On Windows, write `gradlew.bat` instead of `./gradlew`.

```bash
./gradlew build       # builds the mod in build/libs and runs the tests
./gradlew runServer   # starts a local server with the mod
```

The first time, the server may ask you to sign in to your Hytale account. Then join `localhost` from the game.

## Tools

[`tools`](tools/README.md) holds what helped make this mod: a camera that films it by itself, a server that checks the assets, a player animation made of code, and more. Take what gives you ideas.

## Tests

[![Results of the tests by category](https://github.com/DjCtavia/hytale-pipe-slide/raw/test-results/tests.svg)](https://github.com/DjCtavia/hytale-pipe-slide/actions/workflows/tests.yml)

GitHub runs the tests on every push, and redraws this table on every push to `main`. Click it to see the runs.

A test class says which category it belongs to with a tag, such as `@Tag("Path")`. To run one category: `./gradlew test -Pcategory=Path`.

## Releases

Every push to `main` that passes the tests becomes a [release](https://github.com/DjCtavia/hytale-pipe-slide/releases), with the mod and the list of what changed. Versions follow [Semantic Versioning](https://semver.org), and the commits decide, written as [Conventional Commits](https://www.conventionalcommits.org):

| Commits since the last release | From 1.2.3 to |
|---|---|
| At least one `feat` | 1.3.0 |
| Only others, such as `fix` or `refactor` | 1.2.4 |

A major version, such as 2.0.0, is only released by hand: open [Major release](https://github.com/DjCtavia/hytale-pipe-slide/actions/workflows/major-release.yml) and choose **Run workflow**. It lists everything since the major version before.

A build on your computer is always version 0.0.0.

## Change how it feels

An asset pack can change how fast slides start, speed up and go, without Java. See [the guide](docs/change-the-speed.md).

The numbers that keep players on the pipe are in [`SlideConfig.java`](src/main/java/dev/pipeslide/SlideConfig.java).

## Debug a slide

The mod writes nothing to the server log by default. While developing, type this in the server console to see when each slide starts and ends, when lag throws a player off and they are caught, and the player's ping:

```text
log PipeSlide --level=FINE
```

It lasts until the server restarts. Use `--level=INFO` to turn it off again.

## How it works

When a player touches a pipe, the server follows the connected blocks and turns them into a path. Then, on every tick, it sends the player a small push along that path.

A push takes time to reach the player, so it is aimed at where they *will* be, not where they are. That is what keeps them on the pipe in a corner, even with lag.

When the lag changes suddenly, the aim is wrong and the player goes too wide. More than 2.5 blocks from the pipe, they become the passenger of an invisible entity, which the server moves along the pipe to the end of the slide. Lag cannot take a passenger off. The next slide starts with pushes again, because jumps and the camera feel better with them.

| To read about | Open |
|---|---|
| Finding the path | [`ConnectedPipes`](src/main/java/dev/pipeslide/ConnectedPipes.java), [`PathPoints`](src/main/java/dev/pipeslide/PathPoints.java) |
| Starting a slide | [`PipeSlideStartSystem`](src/main/java/dev/pipeslide/PipeSlideStartSystem.java) |
| Jumping off | [`JumpKey`](src/main/java/dev/pipeslide/JumpKey.java), [`JumpWatchSystem`](src/main/java/dev/pipeslide/JumpWatchSystem.java) |
| Pushing the player | [`PipeSlideSystem`](src/main/java/dev/pipeslide/PipeSlideSystem.java), [`RecentPushes`](src/main/java/dev/pipeslide/RecentPushes.java) |
| Catching a player that lag threw off | [`Carrier`](src/main/java/dev/pipeslide/Carrier.java), [`RideSystem`](src/main/java/dev/pipeslide/RideSystem.java) |
| Turning the body and head | [`SlidePose`](src/main/java/dev/pipeslide/SlidePose.java), [`HeadTurn`](src/main/java/dev/pipeslide/HeadTurn.java) |
| Testing with lag | [Fake lag guide](docs/fake-lag.md) |

## Known limits

- When lag throws a player off, they see themselves jump back to the pipe. For the rest of that slide, their camera is a little lower and a jump starts later. With a ping above 500 ms, every slide is like this.
- A player thrown off close to another part of the same track can go on from there.
- A pipe joins two others, never three. Where more of them meet, turn the pipe with **R** before you place it to choose which ones. A slope cannot turn: put the corner on the flat block after it.
- A slide only follows pipes in a loaded part of the world. There is no other limit to the length of a track.
- In third person, you see your own body turn with the camera. Other players see it stay along the pipe.

## License

[MIT](LICENSE) © 2026 DjCtavia. You can use, change and share this project, as long as you keep the copyright notice and the license text.

Built on the [HytaleModding plugin template](https://github.com/HytaleModding/plugin-template). Its original instructions are in [docs/template-readme.md](docs/template-readme.md).
