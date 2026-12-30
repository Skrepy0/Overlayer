package com.skrepy.overlayer;

import static com.skrepy.overlayer.PlatformUtils.getGameDir;

import java.nio.file.Path;
import java.util.List;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.skrepy.overlayer.data.ImageEntry;
import com.skrepy.overlayer.data.loader.GifLoader;
import com.skrepy.overlayer.data.loader.StaticImageLoader;
import com.skrepy.overlayer.manager.OverlayerManager;

public final class CommonOverlayer {
    public static final String MOD_ID = "overlayer";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final List<String> validFormat = List.of("png", "jpg", "jpeg", "bmp", "tif", "tiff", "ico", "pcx", "gif");
    public static Path GAME_DIR;

    private static void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            StaticImageLoader.shutdownExecutor();
            GifLoader.shutdownExecutor();
            ImageEntry.shutdownExecutor();
        }, "CommonOverlayer-Shutdown"));
    }

    public static void init() {
        GAME_DIR = getGameDir();
        LOGGER.info("GAME_DIR:{}", GAME_DIR);
        OverlayerManager.getInstance().load();
        registerShutdownHook();
    }
}
