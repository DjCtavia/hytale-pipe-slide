package dev.pipeslide;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.type.gameplay.GameplayConfig;
import com.hypixel.hytale.server.core.event.events.player.PlayerInputActionEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.world.connectedblocks.ConnectedBlockRuleSet;

import javax.annotation.Nonnull;

public class PipeSlidePlugin extends JavaPlugin {

    /** For development: silent on a server until its level is set to FINE. */
    static final HytaleLogger DEBUG_LOG = HytaleLogger.get("PipeSlide");

    public PipeSlidePlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        // Before the blocks are read, so that their assets can use it.
        getCodecRegistry(ConnectedBlockRuleSet.CODEC).register(PipeRuleSet.TYPE, PipeRuleSet.class, PipeRuleSet.CODEC);
        getCodecRegistry(GameplayConfig.PLUGIN_CODEC)
                .register(SlideSettings.class, SlideSettings.SECTION, SlideSettings.CODEC);
        // No codec, so a slide is never saved to disk. The supplier is unused: a slide needs a path.
        PipeSlide.TYPE = getEntityStoreRegistry().registerComponent(PipeSlide.class, () -> {
            throw new UnsupportedOperationException("A PipeSlide can only be created with a path");
        });
        Carrier.TYPE = getEntityStoreRegistry().registerComponent(Carrier.class, () -> {
            throw new UnsupportedOperationException("A Carrier can only be created with a rider");
        });
        SlideCooldown.TYPE = getEntityStoreRegistry().registerComponent(SlideCooldown.class,
                () -> SlideCooldown.afterJump(0));
        getEventRegistry().register(PlayerInputActionEvent.Started.class, JumpKey.ACTION, JumpKey::onPressed);
        getEntityStoreRegistry().registerSystem(new PipeSlideStartSystem());
        getEntityStoreRegistry().registerSystem(new JumpWatchSystem());
        getEntityStoreRegistry().registerSystem(new PipeSlideSystem());
        getEntityStoreRegistry().registerSystem(new RideSystem());
        getEntityStoreRegistry().registerSystem(new CarrierCleanupSystem());
        getEntityStoreRegistry().registerSystem(new ArrivalSystem());
        getEntityStoreRegistry().registerSystem(new SlideCooldownSystem());
        getEntityStoreRegistry().registerSystem(new SlidePoseSystem());
        getEntityStoreRegistry().registerSystem(new SlidePoseEndSystem());
    }
}
