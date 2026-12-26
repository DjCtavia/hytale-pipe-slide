package dev.pipeslide.screenshots;

import com.hypixel.hytale.builtin.weather.resources.WeatherResource;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.MathUtil;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.modules.time.WorldTimeResource;
import com.hypixel.hytale.server.core.prefab.PrefabStore;
import com.hypixel.hytale.server.core.prefab.selection.standard.BlockSelection;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldConfig;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.universe.world.storage.provider.EmptyChunkStorageProvider;
import com.hypixel.hytale.server.core.universe.world.worldgen.provider.IWorldGenProvider;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.joml.Vector3i;
import org.joml.Vector3ic;

/**
 * A world of its own for the pictures, so that the player's world is never touched. Nothing of it is saved. The
 * game generates it, always the same: a river among blue trees, chosen for the circuit.
 */
final class PhotoWorld {

    private static final String NAME = "pipe_slide_photos";
    private static final long SEED = 7;
    private static final String GENERATOR = "{\"Type\": \"HytaleAssets\", \"Config\": \"Default\"}";
    private static final String CIRCUIT = "PipeSlideScreenshots/Circuit.prefab.json";
    /** The first pipe of the circuit. It heads east. */
    private static final Vector3i START = new Vector3i(1140, 119, 70);
    /** The player waits here in a closed room, too high above the circuit to be on a picture. */
    private static final Vector3i ROOM = new Vector3i(1170, 176, 50);
    private static final int ROOM_HEIGHT = 2;
    private static final String WALL = "Rock_Stone";
    /** Two opposite corners of the land that is generated, room included. Whole chunks. */
    static final Vector3ic LAND_FROM = new Vector3i(1088, 96, -32);
    static final Vector3ic LAND_TO = new Vector3i(1279, 191, 127);
    private static final int CHUNK_BLOCKS = 32;

    /** Null when no photos are being taken. */
    private static volatile PhotoSession session;

    private final World world;

    private PhotoWorld(World world) {
        this.world = world;
    }

    /** With the circuit and the room. */
    static CompletableFuture<PhotoWorld> open() {
        return openLand().thenCompose(land -> CompletableFuture.runAsync(land::build, land.world)
                .thenApply(built -> land));
    }

    /** As the game generates it. */
    static CompletableFuture<PhotoWorld> openLand() {
        WorldConfig config;
        try {
            config = config();
        } catch (IOException e) {
            return CompletableFuture.failedFuture(e);
        }

        Universe universe = Universe.get();
        return universe.makeWorld(NAME, universe.validateWorldPath(NAME), config)
                .thenCompose(world -> new PhotoWorld(world).load());
    }

    private static WorldConfig config() throws IOException {
        WorldConfig config = new WorldConfig();
        config.setDeleteOnUniverseStart(true);
        config.setDeleteOnRemove(true);
        config.setCanSaveChunks(false);
        config.setSavingPlayers(false);
        config.setSpawningNPC(false);
        config.setGameTimePaused(true);
        config.setSeed(SEED);
        config.setChunkStorageProvider(EmptyChunkStorageProvider.INSTANCE);
        config.setWorldGenProvider(IWorldGenProvider.CODEC.decodeJson(
                RawJsonReader.fromJsonString(GENERATOR), new ExtraInfo()));

        return config;
    }

    private CompletableFuture<PhotoWorld> load() {
        List<CompletableFuture<?>> chunks = new ArrayList<>();
        for (int x = LAND_FROM.x(); x <= LAND_TO.x(); x += CHUNK_BLOCKS) {
            for (int y = LAND_FROM.y(); y <= LAND_TO.y(); y += CHUNK_BLOCKS) {
                for (int z = LAND_FROM.z(); z <= LAND_TO.z(); z += CHUNK_BLOCKS) {
                    chunks.add(world.getChunkStore().getChunkSectionReferenceAtBlockAsync(x, y, z));
                }
            }
        }
        return CompletableFuture.allOf(chunks.toArray(CompletableFuture[]::new)).thenApply(loaded -> this);
    }

    private void build() {
        BlockSelection circuit = PrefabStore.get().getAssetPrefabFromAnyPack(CIRCUIT).cloneSelection();
        addRoom(circuit);
        circuit.placeNoReturn(world, START, store());
        ScreenshotsPlugin.LOG.atInfo().log("Circuit of %d blocks built", circuit.getBlockCount());
    }

    /** Without walls, a player who moves falls on the pipes, and slides into the pictures. */
    private static void addRoom(BlockSelection blocks) {
        int wall = BlockType.getAssetMap().getIndex(WALL);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = -1; y <= ROOM_HEIGHT; y++) {
                    boolean isInside = x == 0 && z == 0 && y >= 0 && y < ROOM_HEIGHT;
                    if (isInside) {
                        continue;
                    }
                    blocks.addBlockAtLocalPos(ROOM.x + x - START.x, ROOM.y + y - START.y, ROOM.z + z - START.z,
                            wall, 0, 0, 0);
                }
            }
        }
    }

    /**
     * Whether entities live there. The land sleeps until a player has been near for a moment, and an entity added
     * to it is put away, to come back when it wakes.
     */
    boolean isAwake(Vector3dc position) {
        ChunkStore chunks = world.getChunkStore();
        Ref<ChunkStore> section = chunks.getChunkSectionReferenceAtBlock(MathUtil.floor(position.x()),
                MathUtil.floor(position.y()), MathUtil.floor(position.z()));
        return section != null && section.isValid() && !chunks.getStore().getArchetype(section)
                .contains(ChunkStore.REGISTRY.getNonTickingComponentType());
    }

    /** To call on the thread of this world. */
    void light(Shot.Light light) {
        store().getResource(WorldTimeResource.getResourceType()).setDayTime(light.dayProgress, world, store());
        store().getResource(WeatherResource.getResourceType()).setForcedWeather(light.weather);
    }

    World world() {
        return world;
    }

    /** Where the player stands in the room. */
    static Vector3d room() {
        return new Vector3d(ROOM).add(0.5, 0, 0.5);
    }

    static void begin(PhotoSession newSession) {
        session = newSession;
        newSession.start();
    }

    /** The session in progress, empty in any other world. */
    static Optional<PhotoSession> sessionIn(World world) {
        return is(world) ? Optional.ofNullable(session) : Optional.empty();
    }

    static boolean is(World world) {
        return world.getName().equals(NAME);
    }

    /** Ends the session and removes the world, with everything in it. */
    static void close() {
        session = null;
        Universe.get().removeWorldAsync(NAME);
    }

    static boolean isOpen() {
        return Universe.get().getWorld(NAME) != null;
    }

    private Store<EntityStore> store() {
        return world.getEntityStore().getStore();
    }
}
