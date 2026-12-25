# Make your own pipe

Any block of any asset pack can be a pipe players slide on. You need JSON, models and textures, but no Java.

## What makes a block a pipe

Its `ConnectedBlockRuleSet` has the type `PipeSlide`:

```json
{
  "Parent": "PipeSlide_Pipe",
  "TranslationProperties": { "Name": "server.items.Gold_Pipe.name" },
  "BlockType": {
    "CustomModel": "Blocks/Gold/Gold_Straight.blockymodel",
    "CustomModelTexture": [{ "Texture": "Blocks/Gold/Gold.png" }],
    "HitboxType": "Gold_Straight",
    "State": {
      "Definitions": {
        "Corner": {
          "CustomModel": "Blocks/Gold/Gold_Corner.blockymodel",
          "CustomModelTexture": [{ "Texture": "Blocks/Gold/Gold.png" }],
          "HitboxType": "Gold_Corner"
        }
      }
    },
    "ConnectedBlockRuleSet": {
      "Type": "PipeSlide",
      "RuleSetId": "PipeSlide_Pipe",
      "BarTop": 0.9,
      "CornerCut": 0.25,
      "TemplatedShapes": {
        "Straight": { "State": "default" },
        "Corner": { "State": "Corner" }
      }
    }
  }
}
```

| Setting | Meaning | Default |
|---|---|---|
| `BarTop` | Height of the top of the bar, where the feet go, in blocks from the bottom of the block (0 to 1) | 0.64 |
| `CornerCut` | How far from the middle of the block a corner starts to turn, in blocks (0 to 0.5). 0 is a sharp corner | 0 |
| `TemplatedShapes` | Which state of your block plays each shape | |

The asset editor shows these settings too.

With this `RuleSetId`, your pipe also connects to the Slide Pipe and to every other pipe that uses it.

## The shapes

Draw each one as it is without rotation. North is -Z, east is +X.

| Shape | Joins |
|---|---|
| `Straight` | North and south |
| `Corner` | South and east |
| `Slope` | South, and north one floor up |
| `Diagonal` | The south-west corner of the block and the north-east one |
| `DiagonalSlope` | The south-west corner, and the north-east one a floor up |
| `HalfTurnLeft` | South and the north-west corner |
| `HalfTurnRight` | South and the north-east corner |

Leave out the ones you do not want: your pipe then keeps the shape it has.

## Good to know

- **Write every state you use**, even with `Parent`. A shape left to the parent turns into a block of the parent.
- **The hitbox follows `BarTop`.** Its top must be at that height, or the feet float or sink. On slopes, make small stairs whose top never goes above the bar.
- **Keep the same `BarTop` on pipes that join.** Two heights do connect, but the player feels a small bump.
- **The bar goes through the middle of the block**, and reaches the edge there.
- **`Recipe` is not taken from the parent.** Give your pipe its own.
- **Ship a folder or a `.zip`.** The game takes a `.jar` for a Java plugin.
- **Depend on this mod**, in your `manifest.json`: `"Dependencies": { "PipeSlide:PipeSlide": "*" }`.
