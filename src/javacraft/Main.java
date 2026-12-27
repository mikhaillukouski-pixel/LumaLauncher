package javacraft;

import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.IntBuffer;
import java.time.LocalDateTime;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33.*;

public class Main {
    public static long window;
    public static int width = 1280, height = 720;
    public static boolean autotest;
    public static boolean fullscreen;
    private static int wx, wy, ww = 1280, wh = 720;

    // Draw before the font, texture atlas or shaders are available.
    static void bootFrame(float progress) {
        if (autotest || window == 0) return;
        glDisable(GL_SCISSOR_TEST);
        glClearColor(0.80f, 0.12f, 0.19f, 1);
        glClear(GL_COLOR_BUFFER_BIT);
        glEnable(GL_SCISSOR_TEST);
        int w = Math.round(width * 0.52f), x = (width - w) / 2, y = Math.round(height * 0.30f);
        int unit = Math.max(2, height / 55);
        glClearColor(1, 0.94f, 0.89f, 1);
        for (int i = 0; i < 3; i++) {
            glScissor(width / 2 + (i - 1) * (unit + 3) - unit / 2, height / 2, unit, unit * (i + 1));
            glClear(GL_COLOR_BUFFER_BIT);
        }
        glScissor(x, y, w, Math.max(3, height / 80));
        glClearColor(0.52f, 0.06f, 0.10f, 1);
        glClear(GL_COLOR_BUFFER_BIT);
        glScissor(x, y, (int) (w * progress), Math.max(3, height / 80));
        glClearColor(1, 0.94f, 0.89f, 1);
        glClear(GL_COLOR_BUFFER_BIT);
        glDisable(GL_SCISSOR_TEST);
        glfwSwapBuffers(window);
        glfwPollEvents();
    }

    public static void main(String[] args) {
        for (String a : args) if (a.equals("--autotest")) autotest = true;
        GLFWErrorCallback.createPrint(System.err).set();
        if (!glfwInit()) throw new IllegalStateException("GLFW init failed");
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        window = glfwCreateWindow(width, height, "JavaCraft", 0, 0);
        if (window == 0) throw new IllegalStateException("Window creation failed");
        GLFWVidMode vm = glfwGetVideoMode(glfwGetPrimaryMonitor());
        if (vm != null) glfwSetWindowPos(window, (vm.width() - width) / 2, (vm.height() - height) / 2);
        glfwMakeContextCurrent(window);
        glfwSwapInterval(Settings.vsync ? 1 : 0);
        GL.createCapabilities();
        try (MemoryStack st = MemoryStack.stackPush()) {
            IntBuffer w = st.mallocInt(1), h = st.mallocInt(1);
            glfwGetFramebufferSize(window, w, h);
            width = Math.max(1, w.get(0));
            height = Math.max(1, h.get(0));
        }
        glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
            if (w > 0 && h > 0) { width = w; height = h; }
        });
        Input.init(window);
        if (!autotest && Settings.fullscreen) toggleFullscreen();
        glfwShowWindow(window);
        if (!autotest) {
            glfwShowWindow(window);
            glfwRestoreWindow(window);
            glfwFocusWindow(window);
        }

        Game game = new Game();
        double last = glfwGetTime();
        while (!glfwWindowShouldClose(window) && !game.quit) {
            double now = glfwGetTime();
            double dt = Math.min(0.1, now - last);
            last = now;
            glViewport(0, 0, width, height);
            if (autotest) {
                game.frame(dt);
            } else {
                try {
                    game.frame(dt);
                } catch (Exception ex) {
                    ex.printStackTrace();
                    logCrash(ex);
                }
            }
            glfwSwapBuffers(window);
            Input.endFrame();
            glfwPollEvents();
            if (Settings.maxFps > 0 && !autotest) {
                double target = 1.0 / Settings.maxFps;
                double spent = glfwGetTime() - now;
                if (spent < target) {
                    long ms = (long) ((target - spent) * 1000.0) - 1;
                    if (ms > 0) try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
                    while (glfwGetTime() - now < target) Thread.onSpinWait();
                }
            }
        }
        game.shutdown();
        glfwTerminate();
        System.exit(0);
    }

    public static void toggleFullscreen() {
        long mon = glfwGetPrimaryMonitor();
        GLFWVidMode vm = glfwGetVideoMode(mon);
        if (vm == null) return;
        if (!fullscreen) {
            try (MemoryStack st = MemoryStack.stackPush()) {
                IntBuffer a = st.mallocInt(1), b = st.mallocInt(1);
                glfwGetWindowPos(window, a, b); wx = a.get(0); wy = b.get(0);
                glfwGetWindowSize(window, a, b); ww = a.get(0); wh = b.get(0);
            }
            glfwSetWindowMonitor(window, mon, 0, 0, vm.width(), vm.height(), vm.refreshRate());
        } else {
            glfwSetWindowMonitor(window, 0, wx, wy, ww, wh, 0);
        }
        fullscreen = !fullscreen;
        Settings.fullscreen = fullscreen;
        glfwSwapInterval(Settings.vsync ? 1 : 0);
    }

    private static void logCrash(Throwable ex) {
        try (PrintWriter pw = new PrintWriter(new FileWriter("javacraft_crash.log", true))) {
            pw.println("=== " + LocalDateTime.now() + " ===");
            ex.printStackTrace(pw);
        } catch (Throwable ignored) {}
    }
}
