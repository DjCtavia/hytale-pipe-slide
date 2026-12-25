package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

class PipeSlideTest {

    @Test
    void cloneCopiesPathAndSpeed() {
        PipePath path = new PipePath(List.of(new Vector3d(0, 0, 0), new Vector3d(10, 0, 0)));
        PipeSlide slide = new PipeSlide(path, 12);
        slide.recentPushes().add(new Vector3d(12, 0, 0), 0.05);

        PipeSlide copy = (PipeSlide) slide.clone();

        assertNotSame(slide, copy);
        assertSame(path, copy.path());
        assertEquals(12, copy.speedBlocksPerSecond());
        assertNotSame(slide.recentPushes(), copy.recentPushes());
        assertEquals(1, copy.recentPushes().size());
    }

    @Test
    void leavingThePipeKeepsThePlayersVelocity() {
        assertEquals(new Vector3d(18, -2, 1), slide().exitVelocity(new Vector3d(18, -2, 1), false));
    }

    @Test
    void jumpingOffKeepsOnlyTheHorizontalVelocity() {
        assertEquals(new Vector3d(18, 0, 1), slide().exitVelocity(new Vector3d(18, 10, 1), true));
    }

    private static PipeSlide slide() {
        return new PipeSlide(new PipePath(List.of(new Vector3d(), new Vector3d(10, 0, 0))), 12);
    }

    @Test
    void thePlayerIsHeldAtTheHeightOfThePipeWithoutBeingMovedSideways() {
        PipeSlide slide = slide();
        slide.pushVelocity().set(12, 3, -2);

        // The 3 blocks per second of the push, plus 1 against gravity.
        assertEquals(new Vector3d(0, 4, 0), slide.holdVelocity());
        assertEquals(new Vector3d(12, 3, -2), slide.pushVelocity());
    }
}
