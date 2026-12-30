package com.skrepy.overlayer.manager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

import com.skrepy.overlayer.Config;
import com.skrepy.overlayer.Overlayer;
import com.skrepy.overlayer.data.ImageEntry;
import com.skrepy.overlayer.data.OverlayerData;
import com.skrepy.overlayer.data.OverlayerDataManager;
import com.skrepy.overlayer.render.OverlayRenderer;

import net.minecraft.network.chat.Component;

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

    public static void selectFile(Executor screenExecutor, Consumer<String> onSelected) {
        String label = Component.translatable("overlayer.screen.common.select_pic").getString();
        ImageFileDialog.open(label, Overlayer.validFormat, screenExecutor, onSelected);
    }

    public List<ImageEntry> getInstances() {
        return instances;
    }

    public void load() {
        instances.clear();
        OverlayerData data = OverlayerDataManager.load();
        Config.init(data);
        instances.addAll(data.getImageInstances());
    }

    public void save() {
        OverlayerData data = new OverlayerData();
        data.setImageInstances(new ArrayList<>(instances));
        OverlayerDataManager.save(Config.writeData(data));
        OverlayRenderer.invalidateSortCache();
    }

    public void addInstance(ImageEntry entry) {
        instances.add(entry);
        OverlayRenderer.invalidateSortCache();
        save();
    }

    public void removeInstance(ImageEntry entry) {
        instances.remove(entry);
        OverlayRenderer.invalidateSortCache();
        save();
    }

    public void updateInstance(ImageEntry entry) {
        OverlayRenderer.invalidateSortCache();
        save();
    }
}
