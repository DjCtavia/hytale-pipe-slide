package dev.pipeslide.screenshots;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.vector.Transform;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractAsyncCommand;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/** /photos: takes every shot. From the console, it only builds the circuit, to check it without a player. */
final class PhotosCommand extends AbstractAsyncCommand {

    private final Path jar;

    /** @param jar the file of this plugin */
    PhotosCommand(Path jar) {
        super("photos", "Takes the screenshots of Pipe Slide");
        this.jar = jar;
    }

    @Override
    protected CompletableFuture<Void> executeAsync(CommandContext context) {
        if (PhotoWorld.isOpen()) {
            context.sendMessage(Message.raw("The photos are already being taken"));
            return CompletableFuture.completedFuture(null);
        }

        if (!context.isPlayer()) {
            return PhotoWorld.open().thenAccept(world -> { });
        }

        Ref<EntityStore> entity = context.senderAsPlayerRef();
        World home = entity.getStore().getExternalData().getWorld();
        context.sendMessage(Message.raw("Taking the photos: about 3 minutes. Keep the game in front, touch nothing"));

        return CompletableFuture.supplyAsync(() -> {
            PlayerRef player = entity.getStore().getComponent(entity, PlayerRef.getComponentType());
            return new Traveller(player, new Transform(player.getTransform()));
        }, home).thenAcceptBoth(PhotoWorld.open(), (traveller, world) -> begin(traveller, home, world));
    }

    private void begin(Traveller traveller, World home, PhotoWorld photoWorld) {
        try {
            GameWindow window = GameWindow.open(jar);
            PhotoWorld.begin(new PhotoSession(traveller.player, home, traveller.position, photoWorld, window));
        } catch (IOException e) {
            ScreenshotsPlugin.LOG.atWarning().withCause(e).log("The photos could not start");
            PhotoWorld.close();
        }
    }

    private record Traveller(PlayerRef player, Transform position) {
    }
}
