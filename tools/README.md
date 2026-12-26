# Tools of Pipe Slide

Small programs that helped make this mod. Players do not need them, and none ships with the mod.

They are here to show how things were made, and to give ideas for your own mod: a camera that films by itself, a server that checks your assets, an animation made of code.

![The circuit of the photos, along a river](../docs/images/circuit-day.jpg)

| I want to | Use |
|---|---|
| Take the pictures and videos of the mod | [`/photos`](#take-pictures-and-videos) |
| Check every asset without opening the game | [`throwaway_server.py`](#check-the-mod-with-a-throwaway-server) |
| Find a nice track through a real landscape | [`plan_circuit.py`](#plan-a-circuit-and-its-camera) |
| Find a camera path that no tree gets in the way of | [`plan_camera.py`](#plan-a-circuit-and-its-camera) |
| See a block model without starting the game | [`render_model.py`](#draw-models-and-icons) |
| Draw inventory icons from the models | [`draw_icons.py`](#draw-models-and-icons) |
| Write long connection rules without writing long JSON | [`connection_rules.py`](#write-the-connection-rules) |
| Make a player animation with code | [`balance_animation.py`](#animate-the-player) |

## Before you start

- Run `./gradlew runServer` once: Gradle downloads the server and the assets of Hytale, and the tools find them there.
- The Python tools need Python 3.10 or later, and two libraries:

```bash
pip install -r tools/requirements.txt
```

- Run every command from the root of the project. On Windows, write `gradlew.bat` instead of `./gradlew`.
- The server needs Java 25. If yours is another version, set `JAVA_HOME` to a Java 25.

What the tools make for you to look at goes in `build/tools`, which is never committed.

## Take pictures and videos

![A lap filmed by the tool](../docs/images/slide.webp)

One command takes 9 pictures and 3 videos, always from the same places.

1. Build the tool and copy it next to the mod:

```bash
./gradlew screenshotsJar
cp build/tools/PipeSlideScreenshots.jar run/mods/
```

2. For the videos, install [ffmpeg](https://ffmpeg.org). Without it, you still get the pictures.
3. Start the server, join it, and type `/photos`. You need the right to run commands.
4. Keep the game in front and touch nothing for about 3 minutes. The results are in `run/photos`.

**It only works on Windows**, as it captures the window of the game, and the videos need an NVIDIA card. The game must keep F12 as its screenshot key.

How it works, in [`screenshots`](screenshots/java/dev/pipeslide/screenshots):

- **A world of its own.** It generates a land from a fixed seed, builds the circuit there, and throws everything away at the end. Your world is never touched.
- **A double slides for you.** On your own screen, your body turns where you look. So the tool films a copy of your character, the way other players see you slide. Only the first-person video is you.
- **The camera follows the double**, as when you spectate another player. The server also sets the hour and the weather, and hides the interface.
- **The server cannot press a key**, so a second small program presses F12.

To change a picture, edit the list in [`Shot.java`](screenshots/java/dev/pipeslide/screenshots/Shot.java).

## Check the mod with a throwaway server

```bash
./gradlew build
python tools/throwaway_server.py validate
```

It starts a real Hytale server in a temporary folder, checks every asset of the mod, and deletes the folder. It takes about a minute and a half and needs no account. It ends with code 0 when everything is valid, so a script can use it.

## Plan a circuit and its camera

![The camera at 24 places of a lap, drawn by the tool: the orange block is the player](../docs/images/tools-camera.png)

*What `plan_camera.py` draws to check its work. The orange block is the player.*

```bash
./gradlew build screenshotsJar
python tools/throwaway_server.py record-land   # 1. writes every block of the land in a file
python tools/plan_circuit.py                   # 2. finds the track, and writes the prefab
./gradlew circuitPath                          # 3. asks the mod where a player's feet go
python tools/plan_camera.py                    # 4. finds the camera path, in about a minute
```

- **`plan_circuit.py`** goes through a list of points, `GOALS`. Between them it looks for the cheapest way with the [A* algorithm](https://en.wikipedia.org/wiki/A*_search_algorithm), using only the shapes pipes can make. Turns, slopes and heights have a price, so the track stays smooth and near the ground.
- **`plan_camera.py`** gives a bad mark to every camera that is behind a tree, too close to a rock or without a view. It picks the best cameras that also turn slowly, then makes the path smoother bit by bit.
- **`land.py`** loads the recorded land and draws rough pictures of it, so you can judge a view without the game.

Steps 2 and 4 replace the files the photos use. A few pipes and the camera can come out different from the ones in the project: `git diff` shows what changed, and `git restore tools/screenshots` brings the old ones back.

## Draw models and icons

```bash
python tools/render_model.py PipeSlide_Bar_Corner PipeSlide_Bar_Corner_Texture corner.png
python tools/render_model.py PipeSlide_Bar_Slope PipeSlide_Bar_Slope_Texture slope.png --eye -60 70 90 --night
python tools/draw_icons.py
```

`render_model.py` draws a `.blockymodel` from any side. With `--night`, only the parts that glow stay bright. `draw_icons.py` uses it to redraw both inventory icons after a change to a model.

It only handles models made of boxes.

## Write the connection rules

```bash
python tools/connection_rules.py
```

A pipe picks its shape from the blocks around it, with [3,000 lines of JSON](../src/main/resources/Server/Item/ConnectedBlockRuleSets/PipeSlide_Pipe.json). This script writes them from a short list, `PATTERNS`, where each line reads like a sentence.

## Animate the player

![The animation at four moments](../docs/images/balance.png)

```bash
python tools/balance_animation.py
```

It places the feet on the bar first, then bends the legs to reach them. That is why the feet never slip while the rest of the body moves. It also draws a few moments in `build/tools/balance.png`.

## Good to know

- The tools are made for this mod and Hytale 0.8. For another mod, start by changing the names and places at the top of each file.
- `connection_rules.py`, `draw_icons.py` and `balance_animation.py` write in `src/main/resources`: look at `git diff` after running them.
- The scripts that first drew the pipe models are not here. They changed older versions of the files, one step at a time, and no longer work on today's.
