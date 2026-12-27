package com.tacticalarchetypes;

import com.mojang.logging.LogUtils;
import com.tacticalarchetypes.client.TaClientConfig;
import com.tacticalarchetypes.client.TaClientEvents;
import com.tacticalarchetypes.creative.CreativeTabContributor;
import com.tacticalarchetypes.creative.TaCreativeTabs;
import com.tacticalarchetypes.network.TaNetwork;
import com.tacticalarchetypes.state.TaAttachments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Tactical Archetypes mod entry point.
 *
 * <p>Target: Minecraft 1.21.1 / NeoForge 21.1.x / Java 21.</p>
 */
@Mod(TacticalArchetypes.MODID)
public final class TacticalArchetypes {

    /** Mod id, also the registry namespace for all mod content. */
    public static final String MODID = "tactical_archetypes";
    public static final String MOD_NAME = "Tactical Archetypes";
    public static final String MOD_VERSION = "0.3.0";

    public static final Logger LOGGER = LogUtils.getLogger();

    public TacticalArchetypes(IEventBus modBus, ModContainer container) {
        TaAttachments.ATTACHMENTS.register(modBus);
        TaCreativeTabs.CREATIVE_MODE_TABS.register(modBus);
        modBus.addListener(CreativeTabContributor::onBuildContents);
        modBus.addListener(TaNetwork::onRegisterPayloads);
        modBus.addListener(TaConfig::onConfigLoading);
        container.registerConfig(ModConfig.Type.COMMON, TaConfig.SPEC, "tactical_archetypes-common.toml");
        TaEvents.register();
        if (FMLEnvironment.dist.isClient()) {
            ClientBootstrap.init(container);
        }
        LOGGER.info("{} {} loaded", MOD_NAME, MOD_VERSION);
    }

    /** Inner class isolates client-only registration from dedicated-server classloading. */
    private static final class ClientBootstrap {
        private static void init(ModContainer container) {
            container.registerConfig(ModConfig.Type.CLIENT, TaClientConfig.SPEC, "tactical_archetypes-client.toml");
            TaClientEvents.register();
        }
    }
}
