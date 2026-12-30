"""Run with python -m unittest discover -s tests -v (requires a JDK)."""
import pathlib
import subprocess
import tempfile
import textwrap
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[1]

class ImageFileDialogTest(unittest.TestCase):
    def test_native_boundary_and_screen_dispatch(self):
        sources = {
            "org/lwjgl/PointerBuffer.java": "package org.lwjgl; public class PointerBuffer { public int count; public java.util.List<Object> patterns = new java.util.ArrayList<>(); public PointerBuffer put(Object x) { count++; patterns.add(x); return this; } public void flip() {} }",
            "org/lwjgl/system/MemoryStack.java": "package org.lwjgl.system; public class MemoryStack implements AutoCloseable { public static volatile int closed; public static MemoryStack stackPush() { return new MemoryStack(); } public org.lwjgl.PointerBuffer mallocPointer(int n) { return new org.lwjgl.PointerBuffer(); } public Object UTF8(String s) { return s; } public void close() { closed++; } }",
            "com/skrepy/overlayer/Overlayer.java": "package com.skrepy.overlayer; public class Overlayer { public static final Logger LOGGER = new Logger(); public static class Logger { public void error(String s, Throwable t) {} } }",
            "org/lwjgl/util/tinyfd/TinyFileDialogs.java": "package org.lwjgl.util.tinyfd; public class TinyFileDialogs { public static volatile int calls; public static volatile Thread thread; public static volatile String result; public static volatile boolean fail; public static volatile java.util.concurrent.CountDownLatch entered, release, done; public static String tinyfd_openFileDialog(String title, String path, org.lwjgl.PointerBuffer filters, String desc, boolean multi) { calls++; thread=Thread.currentThread(); if (!filters.patterns.equals(java.util.List.of(\"*.png\",\"*.gif\")) || multi) throw new AssertionError(\"filters\"); entered.countDown(); try { release.await(); if(fail) throw new UnsatisfiedLinkError(\"native missing\"); return result; } catch(InterruptedException e) { throw new RuntimeException(e); } finally { done.countDown(); } } }",
            "com/skrepy/overlayer/manager/DialogRegression.java": r"""
                package com.skrepy.overlayer.manager;
                import java.util.*;
                import java.util.concurrent.*;
                import org.lwjgl.util.tinyfd.TinyFileDialogs;
                public class DialogRegression {
                    static void check(boolean ok, String why) { if(!ok) throw new AssertionError(why); }
                    static void ready(String result, boolean fail) {
                        TinyFileDialogs.result=result; TinyFileDialogs.fail=fail;
                        TinyFileDialogs.entered=new CountDownLatch(1); TinyFileDialogs.release=new CountDownLatch(1); TinyFileDialogs.done=new CountDownLatch(1);
                    }
                    static void await(CountDownLatch latch) throws Exception { check(latch.await(5, TimeUnit.SECONDS), "worker timeout"); }
                    public static void main(String[] args) throws Exception {
                        BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>(); List<String> values=new ArrayList<>();
                        ready("C:/图片/my image.png", false);
                        ImageFileDialog.open("Images", List.of("png","gif"), ui::add, values::add);
                        await(TinyFileDialogs.entered);
                        check(TinyFileDialogs.thread != Thread.currentThread(), "native call blocks game thread");
                        check(TinyFileDialogs.thread.isDaemon(), "worker keeps JVM alive");
                        ImageFileDialog.open("Images", List.of("png","gif"), ui::add, values::add);
                        check(TinyFileDialogs.calls == 1, "duplicate native dialog");
                        TinyFileDialogs.release.countDown();
                        Runnable update=ui.poll(5,TimeUnit.SECONDS); check(update != null,"no screen dispatch");
                        TinyFileDialogs.thread.join(5000); check(values.isEmpty(),"callback escaped screen executor");
                        update.run(); check(values.equals(List.of("C:/图片/my image.png")),"UTF-8 selection lost");
                        ready(null, false); ImageFileDialog.open("Images",List.of("png","gif"),ui::add,values::add);
                        await(TinyFileDialogs.entered); TinyFileDialogs.release.countDown(); TinyFileDialogs.thread.join(5000);
                        check(ui.isEmpty() && values.size()==1,"cancel changed value");
                        ready(null, true); ImageFileDialog.open("Images",List.of("png","gif"),ui::add,values::add);
                        await(TinyFileDialogs.entered); TinyFileDialogs.release.countDown(); TinyFileDialogs.thread.join(5000);
                        ready("recovered.png",false); ImageFileDialog.open("Images",List.of("png","gif"),ui::add,values::add);
                        await(TinyFileDialogs.entered); TinyFileDialogs.release.countDown();
                        update=ui.poll(5,TimeUnit.SECONDS); check(update!=null,"failure left dialog busy");
                        TinyFileDialogs.thread.join(5000); update.run();
                        check(org.lwjgl.system.MemoryStack.closed==4,"native stack leak");
                        ready("rejected.png",false); ImageFileDialog.open("Images",List.of("png","gif"),r -> { throw new RejectedExecutionException(); },values::add);
                        await(TinyFileDialogs.entered); TinyFileDialogs.release.countDown(); TinyFileDialogs.thread.join(5000);
                        ready("callback.png",false); ImageFileDialog.open("Images",List.of("png","gif"),ui::add,p -> { throw new IllegalStateException(); });
                        await(TinyFileDialogs.entered); TinyFileDialogs.release.countDown(); update=ui.poll(5,TimeUnit.SECONDS);
                        check(update!=null,"executor rejection left busy"); TinyFileDialogs.thread.join(5000); update.run();
                        ready("after-callback.png",false); ImageFileDialog.open("Images",List.of("png","gif"),ui::add,p -> {});
                        await(TinyFileDialogs.entered); TinyFileDialogs.release.countDown(); update=ui.poll(5,TimeUnit.SECONDS);
                        check(update!=null,"callback exception left busy"); TinyFileDialogs.thread.join(5000); update.run();
                        check(values.equals(List.of("C:/图片/my image.png","recovered.png")),"recovery result");
                    }
                }
            """,
        }
        helper = ROOT / "src/main/java/com/skrepy/overlayer/manager/ImageFileDialog.java"
        self.assertTrue(helper.exists(), "missing asynchronous native dialog boundary")
        with tempfile.TemporaryDirectory() as tmp:
            tmp = pathlib.Path(tmp)
            files = [str(helper)]
            for relative, source in sources.items():
                path = tmp / relative
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(textwrap.dedent(source), encoding="utf-8")
                files.append(str(path))
            subprocess.run(["javac", "-encoding", "UTF-8", "-d", str(tmp)] + files, check=True)
            subprocess.run(["java", "-cp", str(tmp), "com.skrepy.overlayer.manager.DialogRegression"], check=True, timeout=30)

    def test_screens_use_lifecycle_executor(self):
        for name in ("ImageEditScreen", "OverlayerSettingsScreen"):
            source = (ROOT / f"src/main/java/com/skrepy/overlayer/client/gui/{name}.java").read_text(encoding="utf-8")
            self.assertFalse("selectFile(stack)" in source, "blocking native selection remains on screen")
            self.assertTrue("selectFile(this.executor," in source or "selectFile(this.screenExecutor," in source, "selection must use the screen lifecycle executor")

if __name__ == "__main__":
    unittest.main()
