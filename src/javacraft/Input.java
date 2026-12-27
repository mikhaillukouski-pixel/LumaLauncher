package javacraft;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.GLFW.*;

/** Collects keyboard / mouse state and events. */
public final class Input {
    public static final boolean[] keys = new boolean[GLFW_KEY_LAST + 1];
    public static final boolean[] buttons = new boolean[8];
    public static double mouseX, mouseY, dx, dy, scroll;
    private static double lastX, lastY;
    private static boolean first = true;

    public static final class Ev {
        public final int type, code, mods; // type 0=key press/repeat,1=char,2=mouse down,3=mouse up,4=key release
        public final boolean repeat;
        Ev(int t, int c, int m, boolean r) { type = t; code = c; mods = m; repeat = r; }
    }
    public static final List<Ev> events = new ArrayList<>();

    static void init(long win) {
        glfwSetKeyCallback(win, (w, key, sc, action, mods) -> {
            if (key < 0 || key > GLFW_KEY_LAST) return;
            if (action == GLFW_PRESS) { keys[key] = true; events.add(new Ev(0, key, mods, false)); }
            else if (action == GLFW_REPEAT) events.add(new Ev(0, key, mods, true));
            else if (action == GLFW_RELEASE) { keys[key] = false; events.add(new Ev(4, key, mods, false)); }
        });
        glfwSetCharCallback(win, (w, cp) -> events.add(new Ev(1, cp, 0, false)));
        glfwSetMouseButtonCallback(win, (w, b, action, mods) -> {
            if (b < 0 || b >= buttons.length) return;
            buttons[b] = action == GLFW_PRESS;
            events.add(new Ev(action == GLFW_PRESS ? 2 : 3, b, mods, false));
        });
        glfwSetCursorPosCallback(win, (w, x, y) -> {
            if (first) { lastX = x; lastY = y; first = false; }
            dx += x - lastX; dy += y - lastY;
            lastX = x; lastY = y;
            mouseX = x; mouseY = y;
        });
        glfwSetScrollCallback(win, (w, sx, sy) -> scroll += sy);
        applyRawMouseInput();
    }

    public static void applyRawMouseInput() {
        if (Main.window != 0L && glfwRawMouseMotionSupported()) {
            glfwSetInputMode(Main.window, GLFW_RAW_MOUSE_MOTION, Settings.rawMouseInput ? GLFW_TRUE : GLFW_FALSE);
        }
    }

    public static boolean down(int key) { return key >= 0 && key < keys.length && keys[key]; }

    public static void setGrabbed(boolean g) {
        glfwSetInputMode(Main.window, GLFW_CURSOR, g ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL);
        if (!g) {
            double cx = Main.width / 2.0, cy = Main.height / 2.0;
            glfwSetCursorPos(Main.window, cx, cy);
            mouseX = lastX = cx;
            mouseY = lastY = cy;
        }
        first = true; dx = 0; dy = 0;
    }

    static void endFrame() {
        dx = 0; dy = 0; scroll = 0;
        events.clear();
    }

    public static boolean shift() { return down(GLFW_KEY_LEFT_SHIFT) || down(GLFW_KEY_RIGHT_SHIFT); }
    public static boolean ctrl() { return down(GLFW_KEY_LEFT_CONTROL) || down(GLFW_KEY_RIGHT_CONTROL); }
}
