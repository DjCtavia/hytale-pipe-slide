package dev.pipeslide;

import com.hypixel.hytale.codec.schema.SchemaContext;
import com.hypixel.hytale.codec.schema.config.Schema;
import com.hypixel.hytale.codec.validation.ValidationResults;
import com.hypixel.hytale.codec.validation.Validator;
import com.hypixel.hytale.codec.validation.Validators;

/**
 * Warns about a number outside its limits. The game's own ranges fail instead, and a config of a world with one
 * failure is not loaded at all, nor are those that inherit from it.
 */
record AdvisedRange(double lowest, double highest) implements Validator<Double> {

    @Override
    public void accept(Double value, ValidationResults results) {
        if (value < lowest || value > highest) {
            results.warn(value + " is not between " + lowest + " and " + highest + ": the nearest of them is used");
        }
    }

    /** Gives the limits to the asset editor. */
    @Override
    public void updateSchema(SchemaContext context, Schema schema) {
        Validators.range(lowest, highest).updateSchema(context, schema);
    }
}
