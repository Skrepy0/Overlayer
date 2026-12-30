package com.skrepy.overlayer;

import java.nio.file.Path;

import dev.architectury.injectables.annotations.ExpectPlatform;

public class PlatformUtils {
    @ExpectPlatform
    public static Path getGameDir() {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void invalidateSortCache() {
        throw new AssertionError();
    }
}
