package net.nesil.endoriaconfig;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.nesil.integrations.CuriosReforgeIntegration;
import net.nesil.integrations.ReforgeConfig;
import net.nesil.integrations.ReforgeNetwork;
import org.slf4j.Logger;

@Mod(EndoriaConfig.MODID)
public class EndoriaConfig {

    public static final String MODID = "endoriaconfig";

    public static final Logger LOGGER = LogUtils.getLogger();

    public EndoriaConfig() {

        ReforgeConfig.load();

        ReforgeNetwork.register();

        if (ModList.get().isLoaded("curios")) {
            CuriosReforgeIntegration.register();
        }

        LOGGER.info("Endoria Config has been loaded!");
    }
}