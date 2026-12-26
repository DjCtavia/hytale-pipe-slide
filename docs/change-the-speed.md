# Change the speed of the slides

A small asset pack changes how fast players slide. You need no Java, and the mod itself stays as it is.

## 1. Make the pack

In the `mods` folder of the server, make a folder named `SlideSpeed` with two files:

```text
SlideSpeed
├── manifest.json
└── Server
    └── GameplayConfigs
        └── Default.json
```

`manifest.json`:

```json
{
  "Group": "MyName",
  "Name": "SlideSpeed",
  "Version": "1.0.0",
  "ServerVersion": ">=0.8.0 <0.9.0",
  "Dependencies": { "PipeSlide:PipeSlide": "*" }
}
```

`Default.json`:

```json
{
  "Parent": "super",
  "Plugin": {
    "PipeSlide": {
      "StartSpeed": 10,
      "Acceleration": 8,
      "MaxSpeed": 24
    }
  }
}
```

**Do not forget `"Parent": "super"`.** Without it, the file replaces every other setting the game keeps there.

## 2. Choose the values

| Key | Without a pack | Allowed | Meaning |
|---|---|---|---|
| `StartSpeed` | 6 | 1 to 24 | Slowest speed at the start, in blocks per second |
| `Acceleration` | 4 | 0 or more | Speed gained each second |
| `MaxSpeed` | 18 | 1 to 24 | Fastest speed, in blocks per second |

You can leave out the ones you do not change.

The mod warns in the log about a value that is not allowed, and uses the nearest one that is. A start faster than `MaxSpeed` is lowered to it. The limit is there because faster players leave the pipe in sharp corners, above all with a slow connection. The mod catches them, but they see themselves jump back to it.

## 3. Try it

Restart the server and step on a pipe. A slide keeps the speeds it started with, so a change only shows from the next one.

## Good to know

- `Default` is the config of ordinary worlds. The instances of the game that build on it get your values too.
- If two packs have a `PipeSlide` section for the same config, only the last one loaded counts. What it leaves out goes back to the values of the mod, not to those of the other pack.
