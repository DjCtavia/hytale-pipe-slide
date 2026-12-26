package dev.pipeslide.screenshots;

import java.awt.AWTException;
import java.awt.Robot;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/**
 * Presses keys of the keyboard, in the window in front. A program of its own: the server runs without access to
 * the screen and the keyboard. It stays ready, as starting it takes longer than the player takes to pass by.
 */
public final class KeyPress implements AutoCloseable {

    private static final int HELD_MILLIS = 80;

    private final Process process;

    private KeyPress(Process process) {
        this.process = process;
    }

    /** Starts the program. It has no window, so the game stays in front. */
    static KeyPress start(Path jar) throws IOException {
        Path java = Path.of(System.getProperty("java.home"), "bin", "javaw");
        return new KeyPress(new ProcessBuilder(java.toString(), "-Djava.awt.headless=false", "-cp", jar.toString(),
                KeyPress.class.getName()).start());
    }

    /** @param keyCode as in java.awt.event.KeyEvent */
    void press(int keyCode) throws IOException {
        OutputStream input = process.getOutputStream();
        input.write((keyCode + "\n").getBytes(StandardCharsets.US_ASCII));
        input.flush();
    }

    /** The program ends with its input. */
    @Override
    public void close() throws IOException {
        process.getOutputStream().close();
    }

    public static void main(String[] arguments) throws AWTException, IOException {
        Robot robot = new Robot();
        BufferedReader keys = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        for (String key = keys.readLine(); key != null; key = keys.readLine()) {
            int keyCode = Integer.parseInt(key);
            robot.keyPress(keyCode);
            robot.delay(HELD_MILLIS);
            robot.keyRelease(keyCode);
        }
    }
}
