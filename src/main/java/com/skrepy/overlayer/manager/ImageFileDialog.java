package com.skrepy.overlayer.manager;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import com.skrepy.overlayer.Overlayer;

final class ImageFileDialog {
    private static final AtomicBoolean OPEN = new AtomicBoolean();

    private ImageFileDialog() {
    }

    static void open(String label, List<String> extensions, Executor screenExecutor, Consumer<String> onSelected) {
        List<String> formats = List.copyOf(extensions);
        if (!OPEN.compareAndSet(false, true)) return;
        try {
            Thread worker = new Thread(() -> {
                // These Minecraft versions already ship TinyFD and platform-specific natives.
                // Its blocking call and thread-local native buffers must stay on this worker.
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    PointerBuffer filters = stack.mallocPointer(formats.size());
                    for (String format : formats) filters.put(stack.UTF8("*." + format));
                    filters.flip();
                    String path = TinyFileDialogs.tinyfd_openFileDialog(label, null, filters, null, false);
                    if (path != null) {
                        screenExecutor.execute(() -> {
                            try {
                                onSelected.accept(path);
                            } catch (RuntimeException error) {
                                Overlayer.LOGGER.error("Could not apply the selected image path", error);
                            }
                        });
                    }
                } catch (RuntimeException | LinkageError error) {
                    Overlayer.LOGGER.error("Could not open the image file dialog", error);
                } finally {
                    OPEN.set(false);
                }
            }, "overlayer-image-file-dialog");
            worker.setDaemon(true);
            worker.start();
        } catch (RuntimeException | LinkageError error) {
            OPEN.set(false);
            Overlayer.LOGGER.error("Could not start the image file dialog", error);
        }
    }
}
