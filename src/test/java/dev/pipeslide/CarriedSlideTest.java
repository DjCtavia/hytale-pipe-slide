package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.joml.Vector3d;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** A slide that goes on with a carrier, once lag has thrown the player off. */
@Tag("Lag")
class CarriedSlideTest {

    private static final double TICK_SECONDS = 1 / 30.0;
    private static final double BLOCKS_PER_TICK = 0.6;
    private static final double TOLERANCE = 1e-6;

    /** 10 blocks towards +X, a sharp corner, then 10 blocks towards +Z. */
    private final PipePath corner = new PipePath(List.of(
            new Vector3d(0, 0, 0), new Vector3d(10, 0, 0), new Vector3d(10, 0, 10)));

    // Cutting the corner short loses one tick at most.
    @Test
    void theCarrierStaysOnThePipeAndTurnsWithIt() {
        PipeSlide slide = slide(corner, 18);
        Vector3d carrier = new Vector3d();

        for (int tick = 0; tick < 30; tick++) {
            slide.moveAlong(carrier, TICK_SECONDS);
            assertEquals(0, corner.nearest(carrier).distance(), TOLERANCE);
        }

        assertEquals(new Vector3d(0, 0, 1), slide.pipeDirection());
        assertEquals(18, corner.nearest(carrier).distanceAlong(), BLOCKS_PER_TICK);
    }

    @Test
    void theCarrierReachesTheEndOfThePipe() {
        PipeSlide slide = slide(corner, 18);
        Vector3d carrier = new Vector3d();
        int ticks = 0;

        while (!slide.moveAlong(carrier, TICK_SECONDS).isPastEnd()) {
            assertTrue(++ticks < 60, "still at " + carrier + " after 2 seconds");
        }

        assertEquals(0, carrier.distance(10, 0, 10), TOLERANCE);
    }

    // Three blocks straight on past the corner, and pushed back towards the pipe since.
    @Test
    void aPlayerThrownOffIsTakenBackToThePipeWhereTheyShouldBe() {
        PipeSlide slide = slide(corner, 18);
        slide.follow(new Vector3d(9, 0, 0));
        Vector3d thrownOff = new Vector3d(13, 0, 1);
        slide.recentPushes().add(new Vector3d(-18, 0, 18), 0.1);
        assertTrue(slide.follow(thrownOff).needsCarrier());

        PipeSpot aim = slide.aim(thrownOff);
        Vector3d carrier = slide.aimedPosition(aim);
        slide.continueFrom(aim);

        assertEquals(0, carrier.distance(10, 0, 2.8), TOLERANCE);
        assertEquals(new Vector3d(0, 0, 1), slide.pipeDirection());
        slide.moveAlong(carrier, TICK_SECONDS);
        assertEquals(0, carrier.distance(10, 0, 3.4), TOLERANCE);
    }

    @Test
    void aCarriedPlayerLeavesWithTheSpeedOfTheSlide() {
        PipePath slope = new PipePath(List.of(new Vector3d(0, 0, 0), new Vector3d(3, 4, 0)));

        assertEquals(0, slide(slope, 10).slideMomentum().distance(6, 0, 0), TOLERANCE);
    }

    @Test
    void aSlideStoppedByABlockGivesNoSpeedBack() {
        PipeSlide slide = slide(corner, 18);
        assertFalse(slide.isStopped());

        slide.stop();

        assertTrue(slide.isStopped());
        assertEquals(0, slide.slideMomentum().length());
    }

    @Test
    void aPlayerGoingWideIsPlacedBackOnThePipe() {
        PipeSlide slide = slide(corner, 18);
        Vector3d wide = new Vector3d(4, 0.5, 1);

        assertEquals(0, slide.onPipe(wide, slide.follow(wide)).distance(4, 0, 0), TOLERANCE);
        assertEquals(new Vector3d(4, 0.5, 1), wide);
    }

    @Test
    void aSlideIsOnlyCarriedOnceThePlayerIsSeated() {
        PipeSlide slide = slide(corner, 18);
        assertFalse(slide.isCarried());

        slide.setRide(new Ride(null, new Vector3d()));
        assertFalse(slide.isCarried());

        slide.ride().seat();
        assertTrue(slide.isCarried());
    }

    private static PipeSlide slide(PipePath path, double speedBlocksPerSecond) {
        return new PipeSlide(new PipeTrack(path, List.of()), speedBlocksPerSecond, SlideSettings.DEFAULT);
    }
}
