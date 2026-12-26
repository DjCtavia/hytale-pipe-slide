package dev.pipeslide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.codec.validation.ValidationResults;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("Slide")
class SlideSettingsTest {

    private final List<String> warnings = new ArrayList<>();
    private final List<String> failures = new ArrayList<>();

    @Test
    void anEmptySectionChangesNothing() throws IOException {
        assertSettings(6, 4, 18, read("{}"));
        assertSettings(6, 4, 18, SlideSettings.DEFAULT);
    }

    @Test
    void eachValueCanBeChanged() throws IOException {
        assertSettings(8, 10, 24, read("{\"StartSpeed\": 8, \"Acceleration\": 10, \"MaxSpeed\": 24}"));
        assertTrue(warnings.isEmpty());
    }

    @Test
    void theOthersKeepTheirDefault() throws IOException {
        assertSettings(6, 4, 12, read("{\"MaxSpeed\": 12}"));
    }

    // A failure would remove the whole config of the world, so a wrong value only warns.
    @Test
    void aValueOutsideItsLimitsWarnsAndTheNearestOneIsUsed() throws IOException {
        SlideSettings settings = read("{\"StartSpeed\": -5, \"Acceleration\": -1, \"MaxSpeed\": 1000}");

        assertSettings(SlideSettings.LOWEST_SPEED, 0, SlideSettings.HIGHEST_SPEED, settings);
        assertEquals(3, warnings.size());
        assertTrue(failures.isEmpty());
    }

    @Test
    void theStartIsNeverFasterThanTheFastest() throws IOException {
        assertSettings(5, 4, 5, read("{\"MaxSpeed\": 5}"));
    }

    private SlideSettings read(String json) throws IOException {
        ExtraInfo info = new ExtraInfo(ExtraInfo.UNSET_VERSION, Results::new);
        return SlideSettings.CODEC.decodeJson(RawJsonReader.fromJsonString(json), info);
    }

    private static void assertSettings(double start, double acceleration, double max, SlideSettings actual) {
        assertEquals(start, actual.startSpeed());
        assertEquals(acceleration, actual.acceleration());
        assertEquals(max, actual.maxSpeed());
    }

    private final class Results extends ValidationResults {

        private Results(ExtraInfo info) {
            super(info);
        }

        @Override
        public void warn(String reason) {
            warnings.add(reason);
        }

        @Override
        public void fail(String reason) {
            failures.add(reason);
        }
    }
}
