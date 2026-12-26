package dev.pipeslide.screenshots;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.Comparator;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/** Takes pictures and videos of the window of the game, which must be in front. */
final class GameWindow implements AutoCloseable {

    /** The screenshot key of the game. */
    private static final int SCREENSHOT_KEY = KeyEvent.VK_F12;
    private static final Path GAME_PICTURES =
            Path.of(System.getProperty("user.home"), "Pictures", "Hytale Screenshots");
    /** In the folder of the server. */
    private static final Path FOLDER = Path.of("photos");
    // The sizes of a video must be even.
    private static final String GAME_WINDOW = "gfxcapture=window_exe='(?i)hytaleclient':max_framerate=60"
            + ":capture_cursor=0,hwdownload,format=bgra,crop=trunc(iw/2)*2:trunc(ih/2)*2";

    private final KeyPress keyboard;
    private FileTime pictureTime;

    private GameWindow(KeyPress keyboard) {
        this.keyboard = keyboard;
    }

    /** @param jar the file of this plugin, which has the program that presses the keys */
    static GameWindow open(Path jar) throws IOException {
        Files.createDirectories(FOLDER);
        return new GameWindow(KeyPress.start(jar));
    }

    /** The game needs a moment to save the picture: {@link #savePicture} fetches it. */
    void takePicture() throws IOException {
        pictureTime = FileTime.from(Instant.now());
        keyboard.press(SCREENSHOT_KEY);
    }

    /** Copies the last picture under a name, if the game did save one. */
    Optional<Path> savePicture(String name) throws IOException {
        if (!Files.isDirectory(GAME_PICTURES)) {
            return Optional.empty();
        }
        Optional<Path> newest = newestPicture();
        if (newest.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(Files.copy(newest.get(), FOLDER.resolve(name + ".png"),
                StandardCopyOption.REPLACE_EXISTING));
    }

    /** The last picture the game saved since the key was pressed. */
    private Optional<Path> newestPicture() throws IOException {
        try (Stream<Path> pictures = Files.list(GAME_PICTURES)) {
            return pictures.filter(file -> modified(file).compareTo(pictureTime) > 0)
                    .max(Comparator.comparing(GameWindow::modified));
        }
    }

    /**
     * Films with the program ffmpeg, and completes once the video is written. Not on the thread of the caller:
     * starting a program takes half a second, long enough for a sliding player to fall.
     */
    CompletableFuture<Void> film(String name, int seconds) {
        return CompletableFuture.supplyAsync(() -> startFilm(name, seconds)).thenCompose(Process::onExit)
                .thenAccept(ffmpeg -> {
                    if (ffmpeg.exitValue() != 0) {
                        throw new IllegalStateException("ffmpeg ended with code " + ffmpeg.exitValue());
                    }
                });
    }

    private static Process startFilm(String name, int seconds) {
        ProcessBuilder ffmpeg = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "warning",
                "-f", "lavfi", "-i", GAME_WINDOW, "-t", Integer.toString(seconds),
                "-c:v", "h264_nvenc", "-cq", "20", "-pix_fmt", "yuv420p",
                "-movflags", "+faststart", FOLDER.resolve(name + ".mp4").toString())
                .redirectErrorStream(true).redirectOutput(FOLDER.resolve("ffmpeg.log").toFile());

        try {
            return ffmpeg.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void close() throws IOException {
        keyboard.close();
    }

    /** A file deleted meanwhile counts as older than any other. */
    private static FileTime modified(Path file) {
        try {
            return Files.getLastModifiedTime(file);
        } catch (IOException e) {
            return FileTime.fromMillis(0);
        }
    }
}
