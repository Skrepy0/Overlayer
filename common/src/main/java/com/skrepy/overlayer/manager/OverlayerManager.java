package com.skrepy.overlayer.manager;

import com.skrepy.overlayer.CommonOverlayer;
import com.skrepy.overlayer.data.ImageEntry;
import com.skrepy.overlayer.data.OverlayerData;
import com.skrepy.overlayer.data.OverlayerDataManager;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import static com.skrepy.overlayer.PlatformUtils.invalidateSortCache;

public class OverlayerManager {
    private static final OverlayerManager INSTANCE = new OverlayerManager();
    private final List<ImageEntry> instances = new ArrayList<>();

    private OverlayerManager() {
    }

    public static OverlayerManager getInstance() {
        return INSTANCE;
    }

    public static String getFileExtension(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return "";
        }
        String fileName = filePath.substring(filePath.lastIndexOf('/') + 1);
        fileName = fileName.substring(fileName.lastIndexOf('\\') + 1); // Windows 兼容
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            return fileName.substring(dotIndex + 1);
        }
        return "";
    }

    public static boolean fileExists(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return false;
        }
        Path path = Paths.get(filePath);
        return Files.exists(path) && Files.isRegularFile(path);
    }

    public static void selectFile(long window, Executor screenExecutor, Consumer<String> onSelected) {
        String label = Component.translatable("overlayer.screen.common.select_pic").getString();
        ImageFileDialog.open(window, label, CommonOverlayer.validFormat,
                path -> screenExecutor.execute(() -> onSelected.accept(path)));
    }

    public List<ImageEntry> getInstances() {
        return instances;
    }

    public void load() {
        instances.clear();
        OverlayerData data = OverlayerDataManager.load();
        instances.addAll(data.getImageInstances());
    }

    public void save() {
        OverlayerData data = new OverlayerData();
        data.setImageInstances(new ArrayList<>(instances));
        OverlayerDataManager.save(data);
        invalidateSortCache();
    }

    public void addInstance(ImageEntry entry) {
        instances.add(entry);
        invalidateSortCache();
        save();
    }

    public void removeInstance(ImageEntry entry) {
        instances.remove(entry);
        invalidateSortCache();
        save();
    }

    public void updateInstance(ImageEntry entry) {
        invalidateSortCache();
        save();
    }
}
