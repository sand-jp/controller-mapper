package sand.controllermapper;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import sand.controllermapper.mixin.MouseHandlerInvoker;

/**
 * Puts keys, buttons, movement and the wheel into the game where the input library's own events go in, so it cannot
 * tell them from the keyboard and mouse: other mods' key mappings work as they are. Nothing reaches the system. Keys
 * held here also count as held for the game's own checks of the keyboard, and modifiers held here go with the real
 * mouse's clicks. What differs between SDL (26.3) and GLFW (before) is in {@link Platform}.
 */
public final class InputSender {
	private static final Map<InputConstants.Key, Integer> HELD = new HashMap<>();

	private InputSender() {
	}

	public static void press(InputConstants.Key key) {
		int count = HELD.merge(key, 1, Integer::sum);
		if (count == 1) {
			send(key, true);
		}
	}

	public static void release(InputConstants.Key key) {
		Integer count = HELD.get(key);
		if (count == null) {
			return;
		}
		if (count > 1) {
			HELD.put(key, count - 1);
			return;
		}
		HELD.remove(key);
		send(key, false);
	}

	public static void releaseAll() {
		for (InputConstants.Key key : HELD.keySet().toArray(InputConstants.Key[]::new)) {
			HELD.remove(key);
			send(key, false);
		}
	}

	private static void send(InputConstants.Key key, boolean down) {
		Minecraft minecraft = Minecraft.getInstance();
		if (key.getType() == InputConstants.Type.MOUSE) {
			((MouseHandlerInvoker) minecraft.mouseHandler).controllerMapper$onButton(minecraft.getWindow().handle(),
					new MouseButtonInfo(key.getValue(), modifiers()), down ? 1 : 0);
		} else {
			Platform.key(key.getValue(), down, modifiers());
		}
	}

	/** The real keyboard's modifiers and those held here. */
	public static int modifiers() {
		return Platform.keyboardModifiers() | heldModifiers();
	}

	public static int heldModifiers() {
		int mods = 0;
		for (InputConstants.Key key : HELD.keySet()) {
			if (key.getType() != InputConstants.Type.MOUSE) {
				mods |= Platform.modifierOf(key.getValue());
			}
		}
		return mods;
	}

	/** A key from the real keyboard, with the modifiers held here added. */
	public static KeyEvent withHeldModifiers(KeyEvent event) {
		int mods = event.modifiers() | heldModifiers();
		return mods == event.modifiers() ? event : Platform.withModifiers(event, mods);
	}

	/** Whether a key, by the game's own number for it, is held from here. */
	public static boolean isHeld(int key) {
		for (InputConstants.Key held : HELD.keySet()) {
			if (held.getType() != InputConstants.Type.MOUSE && held.getValue() == key) {
				return true;
			}
		}
		return false;
	}

	/**
	 * In the world, turns the camera as the mouse would. On a screen, moves the cursor, and the system's cursor with
	 * it, so the real mouse goes on from where it is.
	 */
	public static void move(double dx, double dy) {
		if (dx == 0 && dy == 0) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		Window window = minecraft.getWindow();
		MouseHandler mouse = minecraft.mouseHandler;
		if (mouse.isMouseGrabbed()) {
			Platform.turn(dx, dy);
			return;
		}
		double x = Math.max(0, Math.min(window.getScreenWidth() - 1, mouse.xpos() + dx));
		double y = Math.max(0, Math.min(window.getScreenHeight() - 1, mouse.ypos() + dy));
		Platform.move(x, y, x - mouse.xpos(), y - mouse.ypos());
		// The real cursor follows, except in the tests: there it would be the cursor of whoever is at the PC
		if (Mapper.testPad == null) {
			Platform.warp(x, y);
		}
	}

	public static void scroll(double clicks) {
		Minecraft minecraft = Minecraft.getInstance();
		((MouseHandlerInvoker) minecraft.mouseHandler).controllerMapper$onScroll(minecraft.getWindow().handle(), 0, clicks);
	}
}
