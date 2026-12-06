package dev.dijkstrazombies.neoforge;

import com.mojang.logging.LogUtils;
import dev.dijkstrazombies.bridge.config.ConfigManager;
import dev.dijkstrazombies.bridge.state.AttachmentTypes;
import dev.dijkstrazombies.core.ModConstants;
import dev.dijkstrazombies.neoforge.config.ModConfigSpecs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(ModConstants.MOD_ID)
public final class DijkstraZombies {
    public static final Logger LOGGER = LogUtils.getLogger();

    public DijkstraZombies(IEventBus modBus, ModContainer container) {
        LOGGER.info("{} bootstrap", ModConstants.MOD_NAME);

        AttachmentTypes.ATTACHMENTS.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, ModConfigSpecs.SERVER_SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            container.registerConfig(ModConfig.Type.CLIENT, ModConfigSpecs.CLIENT_SPEC);
        }

        modBus.addListener((ModConfigEvent.Loading event) -> {
            if (event.getConfig().getSpec() == ModConfigSpecs.SERVER_SPEC) {
                ConfigManager.INSTANCE.onLoading(ModConfigSpecs.asConfigSource());
            }
        });
        modBus.addListener((ModConfigEvent.Reloading event) -> {
            if (event.getConfig().getSpec() == ModConfigSpecs.SERVER_SPEC) {
                ConfigManager.INSTANCE.onReloading(ModConfigSpecs.asConfigSource());
            }
        });
        modBus.addListener((ModConfigEvent.Unloading event) -> {
            if (event.getConfig().getSpec() == ModConfigSpecs.SERVER_SPEC) {
                ConfigManager.INSTANCE.onUnloading();
            }
        });
    }
}
