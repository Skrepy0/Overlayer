package com.skrepy.overlayer.manager;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import com.skrepy.overlayer.CommonOverlayer;

final class ImageFileDialog {
    private static final AtomicReference<ImageFileDialog> ACTIVE = new AtomicReference<>();
    private static final SDL_DialogFileCallback CALLBACK = SDL_DialogFileCallback.create(ImageFileDialog::onResult);

    // SDL retains the filters until its callback. A thread-local stack frame would expire too early.
    private final MemoryStack storage = MemoryStack.create();
    private final Consumer<String> onSelected;

    private ImageFileDialog(Consumer<String> onSelected) {
        this.onSelected = onSelected;
    }

    static void open(long window, String label, List<String> extensions, Consumer<String> onSelected) {
        ImageFileDialog dialog = new ImageFileDialog(onSelected);
        if (!ACTIVE.compareAndSet(null, dialog)) {
            return;
        }
        try {
            MemoryStack storage = dialog.storage;
            SDL_DialogFileFilter.Buffer filters = SDL_DialogFileFilter.calloc(1, storage);
            filters.name(storage.UTF8(label));
            filters.pattern(storage.UTF8(String.join(";", extensions)));
            SDLDialog.SDL_ShowOpenFileDialog(CALLBACK, 0L, window, filters, (String) null, false);
        } catch (RuntimeException | LinkageError error) {
            ACTIVE.compareAndSet(dialog, null);
            CommonOverlayer.LOGGER.error("Could not open the image file dialog", error);
        }
    }

    private static void onResult(long userdata, long files, int filter) {
        ImageFileDialog dialog = ACTIVE.getAndSet(null);
        if (dialog == null) return;
        if (files == 0L) {
            CommonOverlayer.LOGGER.error("Image file dialog failed: {}", SDLError.SDL_GetError());
            return;
        }
        // SDL owns the list. Copy the UTF-8 path before returning; an empty list means cancel.
        String path = MemoryUtil.memUTF8Safe(MemoryUtil.memGetAddress(files));
        if (path == null) return;
        try {
            dialog.onSelected.accept(path);
        } catch (RuntimeException error) {
            // Do not propagate a screen update failure through the native callback.
            CommonOverlayer.LOGGER.error("Could not apply the selected image path", error);
        }
    }
}
