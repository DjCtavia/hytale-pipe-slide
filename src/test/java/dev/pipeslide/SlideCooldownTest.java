package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Jump")
class SlideCooldownTest {

    @Test
    void lastsAFifthOfASecond() {
        SlideCooldown cooldown = SlideCooldown.afterJump(0);

        assertFalse(cooldown.isOverAfter(0.15));
        assertTrue(cooldown.isOverAfter(0.06));
    }

    // The jump only shows on the server a round trip later: until then the player still seems to be on the pipe.
    @Test
    void lastsLongerWithLag() {
        SlideCooldown cooldown = SlideCooldown.afterJump(0.3);

        assertFalse(cooldown.isOverAfter(0.4));
        assertTrue(cooldown.isOverAfter(0.2));
    }
}
