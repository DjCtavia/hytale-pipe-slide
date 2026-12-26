package dev.pipeslide;

import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.server.core.io.PacketHandler;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import java.util.concurrent.TimeUnit;

/** How long a push takes to reach a player and its effect to come back. */
public final class PlayerPing {

    private static final double MICROSECONDS_PER_SECOND = TimeUnit.SECONDS.toMicros(1);

    private PlayerPing() {
    }

    /**
     * The player's round trip averaged over the last second, in seconds; 0 until a ping has been measured.
     * Hytale records it in microseconds ({@code PingInfo.TIME_UNIT}). "Direct" is the ping the game shows
     * in its own player list.
     */
    public static double roundTripSeconds(PlayerRef player) {
        PacketHandler.PingInfo ping = player.getPacketHandler().getPingInfo(PongType.Direct);
        return seconds(ping.getPingMetricSet().getAverage(PacketHandler.PingInfo.ONE_SECOND_INDEX));
    }

    /** Whether pushes would arrive too late to keep a player on the pipe. */
    static boolean isTooSlowToPush(double roundTripSeconds) {
        return roundTripSeconds > SlideConfig.MAX_ROUND_TRIP_SECONDS;
    }

    static double seconds(double microseconds) {
        return microseconds / MICROSECONDS_PER_SECOND;
    }
}
