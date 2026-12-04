package com.maliopt;

import com.maliopt.config.MaliOptConfig;
import net.fabricmc.api.ClientModInitializer;

public class MaliOptClientMod implements ClientModInitializer {
    public static final String MOD_ID = "maliopt";
    public static final String MOD_NAME = "MaliOptBTW";

    @Override
    public void onInitializeClient() {
        MaliOptConfig.load();
        System.out.println("[" + MOD_NAME + "] Initialized client-side Mali-G68/GL4ES optimizations.");
    }
}
