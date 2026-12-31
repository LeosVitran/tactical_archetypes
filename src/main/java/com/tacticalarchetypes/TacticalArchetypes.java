package com.tacticalarchetypes;

import com.mojang.logging.LogUtils;
import com.tacticalarchetypes.client.TaClientConfig;
import com.tacticalarchetypes.client.TaClientEvents;
import com.tacticalarchetypes.creative.TaCreativeTabs;
import com.tacticalarchetypes.enchant.TaEnchantments;
import com.tacticalarchetypes.network.TaNetwork;
import com.tacticalarchetypes.state.TaAttachments;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Tactical Archetypes mod entry point.
 *
 * <p>Target: Minecraft 1.19.2 / Forge 43.4.x / Java 17.</p>
 */
@Mod(TacticalArchetypes.MODID)
public final class TacticalArchetypes {

    public static final String MODID = "tactical_archetypes";
    public static final String MOD_NAME = "Tactical Archetypes";
    public static final String MOD_VERSION = "0.3.1";

    public static final Logger LOGGER = LogUtils.getLogger();

    public TacticalArchetypes() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        TaEnchantments.ENCHANTMENTS.register(modBus);
        TaCreativeTabs.init();
        modBus.addListener(TaAttachments::onRegisterCapabilities);
        modBus.addListener(TaConfig::onConfigLoading);
        modBus.addListener(this::onCommonSetup);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, TaConfig.SPEC, "tactical_archetypes-common.toml");
        TaEvents.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientBootstrap::init);
        LOGGER.info("{} {} (Forge 1.19.2) loaded", MOD_NAME, MOD_VERSION);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(TaNetwork::register);
    }

    /** Inner class isolates client-only registration from dedicated-server classloading. */
    private static final class ClientBootstrap {
        private static void init() {
            ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, TaClientConfig.SPEC, "tactical_archetypes-client.toml");
            TaClientEvents.register();
        }
    }
}
