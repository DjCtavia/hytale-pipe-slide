package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Slide")
class SlideSpeedTest {

    private static final double TICK_SECONDS = 1.0 / 30;
    private static final double TOLERANCE = 1e-9;

    @Test
    void reachesTheLimitAfterThreeSeconds() {
        double speed = speedAfterTicks(6, 90);

        assertEquals(18, speed, TOLERANCE);
    }

    @Test
    void staysAtTheLimit() {
        double speed = speedAfterTicks(18, 90);

        assertEquals(18, speed, TOLERANCE);
    }

    @Test
    void comesBackDownToTheLimit() {
        double speed = SlideSpeed.nextSpeed(25, TICK_SECONDS, SlideSettings.DEFAULT);

        assertEquals(18, speed, TOLERANCE);
    }

    @Test
    void aSlideStartsAtTheSpeedThePlayerAlreadyHas() {
        assertEquals(12, SlideSpeed.startSpeed(12, SlideSettings.DEFAULT), TOLERANCE);
    }

    @Test
    void theStartSpeedStaysBetweenTheSlowestAndFastestSlide() {
        assertEquals(6, SlideSpeed.startSpeed(-10, SlideSettings.DEFAULT), TOLERANCE);
        assertEquals(18, SlideSpeed.startSpeed(30, SlideSettings.DEFAULT), TOLERANCE);
    }

    private static double speedAfterTicks(double startSpeed, int ticks) {
        double speed = startSpeed;
        for (int tick = 0; tick < ticks; tick++) {
            speed = SlideSpeed.nextSpeed(speed, TICK_SECONDS, SlideSettings.DEFAULT);
        }
        return speed;
    }
}
