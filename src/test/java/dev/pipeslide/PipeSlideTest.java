package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.joml.Vector3d;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Slide")
class PipeSlideTest {

    @Test
    void cloneCopiesTrackAndSpeed() {
        PipeTrack track = track(new Vector3d(0, 0, 0), new Vector3d(10, 0, 0));
        PipeSlide slide = new PipeSlide(track, 12, SlideSettings.DEFAULT);
        slide.recentPushes().add(new Vector3d(12, 0, 0), 0.05);

        PipeSlide copy = (PipeSlide) slide.clone();

        assertNotSame(slide, copy);
        assertSame(track, copy.track());
        assertEquals(12, copy.speedBlocksPerSecond());
        assertNotSame(slide.recentPushes(), copy.recentPushes());
        assertEquals(1, copy.recentPushes().size());
    }

    // Beside the second part of a U-turn, which only the remembered distance tells from the first.
    @Test
    void cloneRemembersHowFarAlongThePlayerIs() {
        PipeSlide slide = new PipeSlide(track(new Vector3d(), new Vector3d(0, 0, 40),
                new Vector3d(1, 0, 40), new Vector3d(1, 0, 0)), 12, SlideSettings.DEFAULT);
        slide.follow(new Vector3d(1, 0, 20));

        PipeSlide copy = (PipeSlide) slide.clone();

        assertEquals(61, copy.follow(new Vector3d(0.4, 0, 20)).distanceAlong(), 1e-9);
    }

    @Test
    void aCopyGainsSpeedLikeTheOriginal() {
        PipeSlide slide = slide();
        PipeSlide copy = (PipeSlide) slide.clone();

        slide.speedUp(1);
        copy.speedUp(1);

        assertEquals(16, slide.speedBlocksPerSecond());
        assertEquals(16, copy.speedBlocksPerSecond());
    }

    @Test
    void leavingThePipeKeepsThePlayersVelocity() {
        assertEquals(new Vector3d(18, -2, 1), slide().exitVelocity(new Vector3d(18, -2, 1), false));
    }

    @Test
    void jumpingOffKeepsOnlyTheHorizontalVelocity() {
        assertEquals(new Vector3d(18, 0, 1), slide().exitVelocity(new Vector3d(18, 10, 1), true));
    }

    // Holding the player at the height of the pipe replaces their upward speed, so it undoes a jump
    // made at any time since the hold was sent, up to a round trip ago.
    @Test
    void aJumpIsUndoneByAHoldSentUpToARoundTripAgo() {
        PipeSlide slide = slide();
        assertFalse(slide.isJumpUndone(0.2));

        slide.countHold(true, 0.04);
        assertTrue(slide.isJumpUndone(0));

        slide.countHold(false, 0.15);
        assertTrue(slide.isJumpUndone(0.2));
        assertFalse(slide.isJumpUndone(0));
    }

    @Test
    void aJumpIsReportedOnce() {
        PipeSlide slide = slide();
        assertFalse(slide.takeJump());

        slide.rememberJump();

        assertTrue(slide.takeJump());
        assertFalse(slide.takeJump());
    }

    private static PipeSlide slide() {
        return new PipeSlide(track(new Vector3d(), new Vector3d(10, 0, 0)), 12, SlideSettings.DEFAULT);
    }

    private static PipeTrack track(Vector3d... points) {
        return new PipeTrack(new PipePath(List.of(points)), List.of());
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
