package dev.pipeslide.screenshots;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.protocol.ClientCameraView;
import com.hypixel.hytale.protocol.packets.camera.SetServerCamera;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.hud.HudManager;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.teleport.Teleport;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import dev.pipeslide.SlideSettings;
import java.io.IOException;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.joml.Vector3d;

/** Takes a player to the photo world, takes every shot there of their double, and brings them back. */
final class PhotoSession {

    // The game shows a loading screen, then fills in the land around.
    private static final double ARRIVAL_SECONDS = 20;
    // For the camera to reach its place, and for the player to slide at full speed.
    private static final double SETTLE_SECONDS = 4;
    // The sky fades from one weather to the next.
    private static final double NEW_LIGHT_SECONDS = 12;
    private static final double SAVE_SECONDS = 2.5;
    private static final long LEAVE_SECONDS = 5;
    private static final double ROOM_REACH_BLOCKS = 2;

    private enum Stage { ARRIVE, SETTLE, SAVE, FILM, LEFT }

    private final PlayerRef player;
    private final World home;
    private final Transform homePosition;
    private final PhotoWorld photoWorld;
    private final GameWindow window;
    private final Circuit circuit = Circuit.read();
    private final Iterator<Shot> shots = Shot.ALL.iterator();

    private Stage stage = Stage.ARRIVE;
    private double stageSeconds;
    private double settleSeconds;
    private double along;
    private Shot shot;
    private Slider slider;
    private CompletableFuture<Void> film;

    PhotoSession(PlayerRef player, World home, Transform homePosition, PhotoWorld photoWorld, GameWindow window) {
        this.player = player;
        this.home = home;
        this.homePosition = homePosition;
        this.photoWorld = photoWorld;
        this.window = window;
    }

    /** Sends the player to the photo world. {@link #step} does the rest. */
    void start() {
        photoWorld.world().execute(() -> photoWorld.light(Shot.ALL.getFirst().light()));
        teleport(home, new Teleport(photoWorld.world(), PhotoWorld.room(), new Rotation3f()));
    }

    /** To call on every tick of the photo world. */
    void step(double dtSeconds) {
        try {
            advance(dtSeconds);
        } catch (IOException | RuntimeException e) {
            ScreenshotsPlugin.LOG.atWarning().withCause(e).log("The photos stopped");
            say("The photos stopped: " + e.getMessage());
            leave();
        }
    }

    private void advance(double dtSeconds) throws IOException {
        stageSeconds += dtSeconds;
        switch (stage) {
            case ARRIVE -> arrive();
            case SETTLE -> settle(dtSeconds);
            case SAVE -> save();
            case FILM -> film(dtSeconds);
            case LEFT -> { }
        }
    }

    private void arrive() {
        double start = Shot.ALL.getFirst().along();
        if (slider == null && isHere() && photoWorld.isAwake(circuit.feet(start))) {
            slider = Slider.like(player.getReference(), circuit, start);
        }

        if (stageSeconds < ARRIVAL_SECONDS) {
            return;
        }
        if (slider == null) {
            throw new IllegalStateException("the player did not arrive");
        }
        next();
    }

    private void settle(double dtSeconds) throws IOException {
        slide(dtSeconds);
        if (stageSeconds > settleSeconds) {
            shoot();
        }
    }

    private void save() throws IOException {
        if (stageSeconds <= SAVE_SECONDS) {
            return;
        }
        say(shot.name() + window.savePicture(shot.name()).map(file -> ": saved")
                .orElse(": not taken. Is the game in front, and F12 its screenshot key?"));
        next();
    }

    private void film(double dtSeconds) {
        slide(dtSeconds);
        if (!film.isDone()) {
            return;
        }
        say(shot.name() + (film.isCompletedExceptionally()
                ? ": not filmed. Is ffmpeg installed? See photos/ffmpeg.log" : ": filmed"));
        next();
    }

    private void next() {
        if (!shots.hasNext()) {
            say("All done: they are in the folder photos of the server");
            leave();
            return;
        }

        Shot previous = shot;
        shot = shots.next();
        boolean isNewLight = previous == null || previous.light() != shot.light();
        settleSeconds = isNewLight ? NEW_LIGHT_SECONDS : SETTLE_SECONDS;

        photoWorld.light(shot.light());
        // The messages of the last shot brought the chat back.
        hud().setVisibleHudComponents(player, Set.of());
        placeSubject();
        aim();
        enter(Stage.SETTLE);
    }

    /** Puts the one who slides, the player or their double, where the shot starts. */
    private void placeSubject() {
        along = shot.along();
        if (shot.isByPlayer()) {
            slider.remove();
            teleport(photoWorld.world(), Teleport.createForPlayer(circuit.feet(along), circuit.pipe(along)));
            return;
        }

        slider.moveTo(circuit, along);
        slider.balance();
        sendToRoom();
    }

    /** Back to the room, for a player who fell before its floor was there for their game. */
    private void sendToRoom() {
        if (position().distance(PhotoWorld.room()) > ROOM_REACH_BLOCKS) {
            teleport(photoWorld.world(), Teleport.createForPlayer(PhotoWorld.room(), new Rotation3f()));
        }
    }

    /** Moves the camera, and the double if this is a video of them. */
    private void slide(double dtSeconds) {
        if (shot.isByPlayer()) {
            along = circuit.nearest(position());
        } else if (shot.isVideo()) {
            along += SlideSettings.DEFAULT.maxSpeed() * dtSeconds;
            slider.moveTo(circuit, along);
        }

        if (shot.isVideo()) {
            aim();
        }
    }

    private void aim() {
        // The double is gone when the player slides: their camera does not need it.
        int sliderId = shot.isByPlayer() ? 0 : slider.networkId();
        player.getPacketHandler().writeNoCache(shot.framing().camera(circuit, along, sliderId));
    }

    private void shoot() throws IOException {
        if (shot.isVideo()) {
            film = window.film(shot.name(), shot.videoSeconds());
            enter(Stage.FILM);
            return;
        }

        window.takePicture();
        enter(Stage.SAVE);
    }

    private void leave() {
        enter(Stage.LEFT);
        try {
            window.close();
        } catch (IOException e) {
            ScreenshotsPlugin.LOG.atWarning().withCause(e).log("The keyboard program did not close");
        }

        if (isHere()) {
            sendHome();
        }
        HytaleServer.get().getTaskScheduler().schedule(PhotoWorld::close, LEAVE_SECONDS, TimeUnit.SECONDS);
    }

    /** Gives the player their camera and their screen back, and returns them to where they were. */
    private void sendHome() {
        player.getPacketHandler().writeNoCache(new SetServerCamera(ClientCameraView.Custom, false, null));
        hud().resetVisibleHudComponents(player);
        teleport(photoWorld.world(),
                new Teleport(home, homePosition.getPosition(), homePosition.getRotation()));
    }

    private void enter(Stage next) {
        stage = next;
        stageSeconds = 0;
    }

    private void say(String text) {
        ScreenshotsPlugin.LOG.atInfo().log("%s", text);
        player.sendMessage(Message.raw(text));
    }

    /** Whether the player is in the photo world. */
    private boolean isHere() {
        Ref<EntityStore> entity = player.getReference();
        return entity != null && entity.isValid()
                && entity.getStore() == photoWorld.world().getEntityStore().getStore();
    }

    private Vector3d position() {
        return component(TransformComponent.getComponentType()).getPosition();
    }

    private HudManager hud() {
        return component(Player.getComponentType()).getHudManager();
    }

    private <T extends Component<EntityStore>> T component(ComponentType<EntityStore, T> type) {
        if (!isHere()) {
            throw new IllegalStateException("the player left");
        }
        Ref<EntityStore> entity = player.getReference();
        return entity.getStore().getComponent(entity, type);
    }

    private void teleport(World from, Teleport teleport) {
        from.execute(() -> {
            Ref<EntityStore> entity = player.getReference();
            if (entity != null && entity.isValid()) {
                entity.getStore().addComponent(entity, Teleport.getComponentType(), teleport);
            }
        });
    }
}
