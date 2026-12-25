package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Lag")
class PlayerPingTest {

    @Test
    void convertsTheMeasuredPingToSeconds() {
        assertEquals(0.15, PlayerPing.seconds(150_000), 1e-9);
    }

    @Test
    void isZeroBeforeAnyPingIsMeasured() {
        // Hytale's average is 0 until its first sample.
        assertEquals(0, PlayerPing.seconds(0));
    }

    @Test
    void aSlideNeedsARoundTripOfHalfASecondAtMost() {
        assertFalse(PlayerPing.isTooSlowToSlide(0.3));
        assertFalse(PlayerPing.isTooSlowToSlide(0.5));
        assertTrue(PlayerPing.isTooSlowToSlide(0.51));
    }
}
