package dev.dijkstrazombies.neoforge;

import com.mojang.logging.LogUtils;
import dev.dijkstrazombies.core.ModConstants;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(ModConstants.MOD_ID)
public final class DijkstraZombies {
    public static final Logger LOGGER = LogUtils.getLogger();

    public DijkstraZombies(IEventBus modBus, ModContainer container) {
        LOGGER.info("{} bootstrap", ModConstants.MOD_NAME);
    }
}
