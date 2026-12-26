package dev.pipeslide.screenshots;

import java.util.List;
import org.joml.Vector3d;

/**
 * One picture, or one video if it lasts.
 *
 * @param name         name of the file
 * @param light        sky and hour
 * @param framing      where the camera is
 * @param along        where the double is on the circuit, in blocks from its start. They stand there for a
 *                     picture, and slide on from there for a video
 * @param videoSeconds 0 for a picture
 * @param isByPlayer   whether the player slides themselves, instead of the double
 */
record Shot(String name, Light light, Framing framing, double along, int videoSeconds, boolean isByPlayer) {

    /** @param dayProgress time of the day, from 0 (midnight) to 1; 0.5 is noon */
    enum Light {
        DAY(0.42, "Zone1_Sunny"),
        /** 19:00, when the sky of this weather is the reddest. */
        EVENING(0.79, "Zone1_Sunny"),
        /** 20:10: the sky is not quite black yet. */
        NIGHT(0.84, "Zone1_Azurewood_Fireflies");

        final double dayProgress;
        final String weather;

        Light(double dayProgress, String weather) {
            this.dayProgress = dayProgress;
            this.weather = weather;
        }
    }

    private static final Framing OVERVIEW =
            Framing.fixed(new Vector3d(1118, 137, 84), new Vector3d(1172, 116, 44), 65);
    private static final Framing RIVER =
            Framing.fixed(new Vector3d(1150, 122, 62), new Vector3d(1178, 121, 40), 65);
    private static final Framing CLIFF =
            Framing.fixed(new Vector3d(1206, 140, 92), new Vector3d(1192, 118, 40), 65);
    /** One lap, at the speed of a slide. */
    private static final int LAP_SECONDS = 18;

    /** The first person comes last, as the double leaves the circuit to the player. */
    static final List<Shot> ALL = List.of(
            picture("overview_day", Light.DAY, OVERVIEW, 300),
            picture("river_day", Light.DAY, RIVER, 263),
            picture("cliff_day", Light.DAY, CLIFF, 90),
            picture("slide_day", Light.DAY, Framing.beside(110, 8, 4.5f, 60), 262),
            picture("slide_plunge_day", Light.DAY, Framing.beside(60, 14, 5, 65), 76),
            video("video_outside_day", Light.DAY),
            picture("slide_evening", Light.EVENING, Framing.beside(120, 6, 4.5f, 60), 280),
            picture("overview_night", Light.NIGHT, OVERVIEW, 300),
            picture("river_night", Light.NIGHT, RIVER, 263),
            picture("slide_night", Light.NIGHT, Framing.beside(80, 8, 4.5f, 60), 243),
            video("video_outside_night", Light.NIGHT),
            new Shot("video_first_person_day", Light.DAY, Framing.firstPerson(8, 75), 0, LAP_SECONDS, true));

    private static Shot picture(String name, Light light, Framing framing, double along) {
        return new Shot(name, light, framing, along, 0, false);
    }

    private static Shot video(String name, Light light) {
        return new Shot(name, light, Framing.travelling(65), 0, LAP_SECONDS, false);
    }

    boolean isVideo() {
        return videoSeconds > 0;
    }
}
