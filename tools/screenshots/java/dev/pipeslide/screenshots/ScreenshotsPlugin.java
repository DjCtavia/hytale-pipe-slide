package dev.pipeslide.screenshots;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

/** Takes the screenshots of the mod, with the command /photos. For development only: never shipped. */
public final class ScreenshotsPlugin extends JavaPlugin {

    static final HytaleLogger LOG = HytaleLogger.get("PipeSlideScreenshots");

    public ScreenshotsPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        getCommandRegistry().registerCommand(new PhotosCommand(getFile()));
        getCommandRegistry().registerCommand(new RecordLandCommand());
        getEntityStoreRegistry().registerSystem(new PhotoSessionSystem());
        getEntityStoreRegistry().registerSystem(new HideZoneTitleSystem());
    }
}
