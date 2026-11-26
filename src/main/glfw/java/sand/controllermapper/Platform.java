package sand.controllermapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import sand.controllermapper.mixin.KeyboardHandlerInvoker;
import sand.controllermapper.mixin.MouseMoveInvoker;

/** What goes through the game's input library, GLFW before 26.3: keys are GLFW's key codes. */
final class Platform {
	private static final int[][] MODIFIER_KEYS = {
			{GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_MOD_SHIFT}, {GLFW.GLFW_KEY_RIGHT_SHIFT, GLFW.GLFW_MOD_SHIFT},
			{GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_MOD_CONTROL}, {GLFW.GLFW_KEY_RIGHT_CONTROL, GLFW.GLFW_MOD_CONTROL},
			{GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_MOD_ALT}, {GLFW.GLFW_KEY_RIGHT_ALT, GLFW.GLFW_MOD_ALT},
			{GLFW.GLFW_KEY_LEFT_SUPER, GLFW.GLFW_MOD_SUPER}, {GLFW.GLFW_KEY_RIGHT_SUPER, GLFW.GLFW_MOD_SUPER}};

	private Platform() {
	}

	static void key(int key, boolean down, int mods) {
		Minecraft minecraft = Minecraft.getInstance();
		KeyEvent event = new KeyEvent(key, GLFW.glfwGetKeyScancode(key), mods);
		((KeyboardHandlerInvoker) minecraft.keyboardHandler).controllerMapper$keyPress(minecraft.getWindow().handle(), down ? 1 : 0, event);
	}

	static KeyEvent withModifiers(KeyEvent event, int mods) {
		return new KeyEvent(event.key(), event.scancode(), mods);
	}

	/** The real keyboard's modifiers: GLFW keeps no state of them, so each key is asked. */
	static int keyboardModifiers() {
		long window = Minecraft.getInstance().getWindow().handle();
		int mods = 0;
		for (int[] pair : MODIFIER_KEYS) {
			if (GLFW.glfwGetKey(window, pair[0]) == GLFW.GLFW_PRESS) {
				mods |= pair[1];
			}
		}
		return mods;
	}

	static int modifierOf(int key) {
		for (int[] pair : MODIFIER_KEYS) {
			if (pair[0] == key) {
				return pair[1];
			}
		}
		return 0;
	}

	/** With the mouse grabbed: GLFW gives only a place, and the game turns by its distance from the last. */
	static void turn(double dx, double dy) {
		Minecraft minecraft = Minecraft.getInstance();
		MouseHandler mouse = minecraft.mouseHandler;
		((MouseMoveInvoker) mouse).controllerMapper$onMove(minecraft.getWindow().handle(), mouse.xpos() + dx, mouse.ypos() + dy);
	}

	/** The pointer to x, y: GLFW gives only where it is, and the game takes the distance from where it was. */
	static void move(double x, double y, double dx, double dy) {
		Minecraft minecraft = Minecraft.getInstance();
		((MouseMoveInvoker) minecraft.mouseHandler).controllerMapper$onMove(minecraft.getWindow().handle(), x, y);
	}

	/** The system's cursor to x, y in the window. */
	static void warp(double x, double y) {
		GLFW.glfwSetCursorPos(Minecraft.getInstance().getWindow().handle(), x, y);
	}
}
