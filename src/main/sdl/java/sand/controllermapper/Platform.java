package sand.controllermapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLKeycode;
import org.lwjgl.sdl.SDLMouse;
import sand.controllermapper.mixin.KeyboardHandlerInvoker;
import sand.controllermapper.mixin.MouseMoveInvoker;

/** What goes through the game's input library, SDL from 26.3: keys are SDL's scancodes. */
final class Platform {
	private Platform() {
	}

	static void key(int scancode, boolean down, int mods) {
		Minecraft minecraft = Minecraft.getInstance();
		KeyEvent event = new KeyEvent(scancode, SDLKeyboard.SDL_GetKeyFromScancode(scancode, (short) mods, false), mods);
		((KeyboardHandlerInvoker) minecraft.keyboardHandler).controllerMapper$keyPress(minecraft.getWindow().handle(), down ? 1 : 0, event);
	}

	static KeyEvent withModifiers(KeyEvent event, int mods) {
		return new KeyEvent(event.key(), event.keycode(), mods);
	}

	/** The real keyboard's modifiers. */
	static int keyboardModifiers() {
		return SDLKeyboard.SDL_GetModState();
	}

	/** SDL's scancodes of the modifier keys (SDL_SCANCODE_LCTRL 224 to SDL_SCANCODE_RGUI 231). */
	static int modifierOf(int scancode) {
		return switch (scancode) {
			case 224 -> SDLKeycode.SDL_KMOD_LCTRL;
			case 225 -> SDLKeycode.SDL_KMOD_LSHIFT;
			case 226 -> SDLKeycode.SDL_KMOD_LALT;
			case 227 -> SDLKeycode.SDL_KMOD_LGUI;
			case 228 -> SDLKeycode.SDL_KMOD_RCTRL;
			case 229 -> SDLKeycode.SDL_KMOD_RSHIFT;
			case 230 -> SDLKeycode.SDL_KMOD_RALT;
			case 231 -> SDLKeycode.SDL_KMOD_RGUI;
			default -> 0;
		};
	}

	/** With the mouse grabbed: SDL gives how far it went, and the place stays. */
	static void turn(double dx, double dy) {
		Minecraft minecraft = Minecraft.getInstance();
		MouseHandler mouse = minecraft.mouseHandler;
		((MouseMoveInvoker) mouse).controllerMapper$onMove(minecraft.getWindow().handle(), mouse.xpos(), mouse.ypos(), dx, dy);
	}

	/** The pointer to x, y, having gone dx, dy. */
	static void move(double x, double y, double dx, double dy) {
		Minecraft minecraft = Minecraft.getInstance();
		((MouseMoveInvoker) minecraft.mouseHandler).controllerMapper$onMove(minecraft.getWindow().handle(), x, y, dx, dy);
	}

	/** The system's cursor to x, y in the window. */
	static void warp(double x, double y) {
		SDLMouse.SDL_WarpMouseInWindow(Minecraft.getInstance().getWindow().handle(), (float) x, (float) y);
	}
}
