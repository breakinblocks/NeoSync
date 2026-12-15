package com.breakinblocks.neosync.compat.nuclearradiation;

import com.breakinblocks.neosync.api.shell.ShellStateComponentFactoryRegistry;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

public final class NuclearRadiationCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean LOADED = ModList.get().isLoaded("nuclear_radiation");

    private NuclearRadiationCompat() {}

    public static void init() {
        if (!LOADED) {
            return;
        }

        try {
            ShellStateComponentFactoryRegistry.getInstance().register(new NuclearRadiationShellStateComponentFactory());
        } catch (Throwable t) {
            LOGGER.warn("Nuclear Radiation is loaded but the shell state integration failed to initialize", t);
        }
    }
}
