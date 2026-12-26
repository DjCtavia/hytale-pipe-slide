package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.joml.Vector3d;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Path")
class PipeSpotTest {

    private final PipePath path = new PipePath(List.of(new Vector3d(0, 0, 0), new Vector3d(10, 0, 0)));

    @Test
    void aSlideStartsOnThePipe() {
        assertTrue(spotAt(5, 0, 0.5).canStartSlide());
    }

    @Test
    void noSlideStartsTwoBlocksAway() {
        assertFalse(spotAt(5, 0, 2).canStartSlide());
    }

    // Otherwise the pipe seems to pull players down out of the air.
    @Test
    void aSlideStartsOnLandingRatherThanInTheAir() {
        assertFalse(spotAt(5, 0.5, 0).canStartSlide());
        assertTrue(spotAt(5, 0.2, 0).canStartSlide());
        assertTrue(spotAt(5, -0.5, 0).canStartSlide());
    }

    @Test
    void noSlideStartsAtTheVeryEnd() {
        assertFalse(spotAt(10, 0, 0).canStartSlide());
    }

    @Test
    void theSlideVelocityFollowsThePipeAndPullsBackToIt() {
        // Half a block beside the pipe: pulled back at 0.5 * 6 blocks per second.
        Vector3d velocity = spotAt(5, 0, 0.5).slideVelocity(10, new Vector3d(99, 99, 99));

        assertEquals(new Vector3d(10, 0, -3), velocity);
    }

    @Test
    void pushesAreEnoughForAPlayerWhoGoesALittleWide() {
        assertFalse(spotAt(5, 0, 2).needsCarrier());
    }

    @Test
    void aPlayerWhomLagThrowsOffIsCaughtAndKeepsSliding() {
        assertTrue(spotAt(5, 0, 3).needsCarrier());
        assertFalse(spotAt(5, 0, 14).endsSlide());
    }

    @Test
    void aSlideEndsWhenThePlayerIsTakenFarAway() {
        assertTrue(spotAt(5, 0, 33).endsSlide());
    }

    @Test
    void aSlideEndsAtTheEndWhereNoOtherOneStarts() {
        PipeSpot end = spotAt(10, 0, 0);

        assertTrue(end.endsSlide());
        assertFalse(end.canStartSlide());
    }

    @Test
    void aPositionPredictedPastTheEndIsNotPulledBackwards() {
        Vector3d velocity = spotAt(13, 0, 0.5).slideVelocity(10, new Vector3d());

        assertEquals(new Vector3d(10, 0, -3), velocity);
    }

    @Test
    void theBarOnlyCarriesAPlayerCloseToItsMiddle() {
        assertTrue(spotAt(5, 0, 0.2).isCarriedByPipe());
        assertFalse(spotAt(5, 0, 0.5).isCarriedByPipe());
    }

    @Test
    void thePipeRunsTheSameWayOnlyBetweenCorners() {
        PipePath corner = new PipePath(List.of(new Vector3d(), new Vector3d(10, 0, 0), new Vector3d(10, 0, 10)));
        PipeSpot before = corner.nearest(new Vector3d(2, 0, 0));

        assertTrue(before.runsLike(corner.nearest(new Vector3d(8, 0, 0))));
        assertFalse(before.runsLike(corner.nearest(new Vector3d(10, 0, 5))));
    }

    @Test
    void onlyAPipeThatGoesUpOrDownIsSloped() {
        PipePath slope = new PipePath(List.of(new Vector3d(), new Vector3d(1, 1, 0)));

        assertTrue(slope.nearest(new Vector3d(0.5, 0.5, 0)).isSloped());
        assertFalse(spotAt(5, 0, 0).isSloped());
    }

    private PipeSpot spotAt(double x, double y, double z) {
        return path.nearest(new Vector3d(x, y, z));
    }
}
