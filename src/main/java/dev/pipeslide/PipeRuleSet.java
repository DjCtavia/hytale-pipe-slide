package dev.pipeslide;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.validation.Validators;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.universe.world.connectedblocks.config.PatternedConnectedBlockRuleSet;

/**
 * Makes a block a pipe players slide on: any block, of any asset pack, whose ConnectedBlockRuleSet has the
 * type "PipeSlide". It connects as the game's own "Patterned" type does, and players receive it as such.
 */
public final class PipeRuleSet extends PatternedConnectedBlockRuleSet {

    /** The type to write in the asset of a block. */
    static final String TYPE = "PipeSlide";

    public static final BuilderCodec<PipeRuleSet> CODEC = BuilderCodec
            .builder(PipeRuleSet.class, PipeRuleSet::new, PatternedConnectedBlockRuleSet.CODEC)
            .append(new KeyedCodec<>("BarTop", Codec.DOUBLE),
                    (rules, blocks) -> rules.barTop = blocks, rules -> rules.barTop)
            .addValidator(Validators.range(0.0, 1.0))
            .documentation("How high the feet of a sliding player are above the bottom of the block, in blocks: "
                    + "the top of the bar.")
            .add()
            .append(new KeyedCodec<>("CornerCut", Codec.DOUBLE),
                    (rules, blocks) -> rules.cornerCut = blocks, rules -> rules.cornerCut)
            .addValidator(Validators.range(0.0, 0.5))
            .documentation("How far from the middle of the block a corner starts to turn, in blocks. "
                    + "0 for a sharp corner.")
            .add()
            .build();

    // Top of the bar in Server/Item/Block/Hitboxes/PipeSlide_Bar.json.
    private double barTop = 0.64;
    private double cornerCut;

    /** The sides of a block with these rules, or {@link PipeSides#NONE} if it plays no shape of a pipe. */
    PipeSides sidesOf(int blockTypeIndex, RotationTuple rotation) {
        String shape = getShapeIdForBlockType(blockTypeIndex);
        return shape == null ? PipeSides.NONE : PipeSides.of(shape, rotation, barTop, cornerCut);
    }
}
