package sand.controllermapper;

import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLGamepad;
import org.lwjgl.sdl.SDLInit;
import org.lwjgl.sdl.SDLJoystick;
import org.lwjgl.sdl.SDLStdinc;
import sand.controllermapper.mapping.Analog;
import sand.controllermapper.mapping.PadInput;
import sand.controllermapper.mapping.PadState;

/**
 * The pad chosen on the screen by its name, or else the first gamepad, or else the first device of any kind, read
 * through the game's own SDL. The game starts only SDL's video, so the gamepad part is
 * started here, on the render thread. A pad SDL knows is read by its gamepad layout, and its raw numbers too; one it
 * does not, raw only.
 */
final class PadReader implements PadState {
	private static final int GAMEPAD_BUTTONS = SDLGamepad.SDL_GAMEPAD_BUTTON_COUNT;
	private static final int GAMEPAD_AXES = SDLGamepad.SDL_GAMEPAD_AXIS_COUNT;
	private static final int[] HAT_BITS = {SDLJoystick.SDL_HAT_UP, SDLJoystick.SDL_HAT_RIGHT, SDLJoystick.SDL_HAT_DOWN, SDLJoystick.SDL_HAT_LEFT};
	/** In seconds, how often to look for a pad while there is none. */
	private static final double LOOK_EVERY = 1;

	private boolean started;
	private boolean failed;
	private long gamepad;
	private long joystick;
	private String name = "";
	/** The name asked for when the device was opened: "" for the first one found. */
	private String opened = "";
	private double lastLook = Double.NEGATIVE_INFINITY;
	private final List<PadInput> inputs = new ArrayList<>();

	/** False when SDL's gamepad part could not start: then there is never a pad, said once in the log. */
	boolean start() {
		if (started || failed) {
			return started;
		}
		if (SDLInit.SDL_InitSubSystem(SDLInit.SDL_INIT_GAMEPAD)) {
			started = true;
		} else {
			failed = true;
			ControllerMapper.LOGGER.warn("SDL's gamepad support could not start, so no controller is read: {}", SDLError.SDL_GetError());
		}
		return started;
	}

	/**
	 * Lets a pad go when it is unplugged or another is chosen, and looks for one now and then while there is none.
	 *
	 * @param wanted the device's name, or "" for the first one found
	 */
	void refresh(double now, String wanted) {
		if (!started) {
			return;
		}
		if (joystick != 0 && !SDLJoystick.SDL_JoystickConnected(joystick)) {
			ControllerMapper.LOGGER.info("Controller unplugged: {}", name);
			close();
		}
		if (!wanted.equals(opened)) {
			close();
			opened = wanted;
			lastLook = Double.NEGATIVE_INFINITY;
		}
		if (joystick == 0 && now - lastLook >= LOOK_EVERY) {
			lastLook = now;
			open(wanted);
		}
	}

	/** Every device SDL sees now, by the name shown for it, and whether SDL knows its gamepad layout. */
	List<Mapper.Device> devices() {
		List<Mapper.Device> devices = new ArrayList<>();
		if (started) {
			int[] gamepads = ids(SDLGamepad.SDL_GetGamepads());
			for (int id : ids(SDLJoystick.SDL_GetJoysticks())) {
				boolean gamepad = false;
				for (int known : gamepads) {
					gamepad |= known == id;
				}
				devices.add(new Mapper.Device(String.valueOf(SDLJoystick.SDL_GetJoystickNameForID(id)), gamepad));
			}
		}
		return devices;
	}

	/** One of SDL's lists of devices, copied out and freed. */
	private static int[] ids(IntBuffer list) {
		if (list == null) {
			return new int[0];
		}
		try {
			// Read without moving the position: SDL_free frees from the buffer's position, so a moved one frees the wrong place
			int[] ids = new int[list.remaining()];
			for (int i = 0; i < ids.length; i++) {
				ids[i] = list.get(list.position() + i);
			}
			return ids;
		} finally {
			SDLStdinc.SDL_free(list);
		}
	}

	private void open(String wanted) {
		int[] gamepads = ids(SDLGamepad.SDL_GetGamepads());
		int[] all = ids(SDLJoystick.SDL_GetJoysticks());
		int chosen = 0;
		if (wanted.isEmpty()) {
			chosen = gamepads.length > 0 ? gamepads[0] : all.length > 0 ? all[0] : 0;
		} else {
			for (int id : all) {
				if (String.valueOf(SDLJoystick.SDL_GetJoystickNameForID(id)).equals(wanted)) {
					chosen = id;
					break;
				}
			}
		}
		if (chosen == 0) {
			return;
		}
		boolean isGamepad = false;
		for (int id : gamepads) {
			isGamepad |= id == chosen;
		}
		if (isGamepad) {
			gamepad = SDLGamepad.SDL_OpenGamepad(chosen);
			if (gamepad != 0) {
				joystick = SDLGamepad.SDL_GetGamepadJoystick(gamepad);
			}
		}
		if (joystick == 0) {
			if (gamepad != 0) {
				SDLGamepad.SDL_CloseGamepad(gamepad);
			}
			gamepad = 0;
			joystick = SDLJoystick.SDL_OpenJoystick(chosen);
		}
		if (joystick != 0) {
			// The device's own name, the same as in the list; the layout's name only shows what SDL makes of it
			name = String.valueOf(SDLJoystick.SDL_GetJoystickName(joystick));
			listInputs();
			ControllerMapper.LOGGER.info("Controller found: {} ({})", name, gamepad != 0 ? "gamepad layout" : "raw numbers only");
		}
	}

	private void listInputs() {
		inputs.clear();
		if (gamepad != 0) {
			for (int i = 0; i < GAMEPAD_BUTTONS; i++) {
				inputs.add(PadInput.button(i));
			}
			for (int i = 0; i < GAMEPAD_AXES; i++) {
				inputs.add(PadInput.axis(i, 1));
				inputs.add(PadInput.axis(i, -1));
			}
			// Raw only for what the layout leaves out
			return;
		}
		for (int i = 0; i < SDLJoystick.SDL_GetNumJoystickButtons(joystick); i++) {
			inputs.add(new PadInput(PadInput.Kind.BUTTON, true, i, 0));
		}
		for (int i = 0; i < SDLJoystick.SDL_GetNumJoystickAxes(joystick); i++) {
			inputs.add(new PadInput(PadInput.Kind.AXIS, true, i, 1));
			inputs.add(new PadInput(PadInput.Kind.AXIS, true, i, -1));
		}
		for (int i = 0; i < SDLJoystick.SDL_GetNumJoystickHats(joystick); i++) {
			for (int bit : HAT_BITS) {
				inputs.add(new PadInput(PadInput.Kind.HAT, true, i, bit));
			}
		}
	}

	private void close() {
		if (gamepad != 0) {
			// The gamepad owns its joystick
			SDLGamepad.SDL_CloseGamepad(gamepad);
		} else if (joystick != 0) {
			SDLJoystick.SDL_CloseJoystick(joystick);
		}
		gamepad = 0;
		joystick = 0;
		name = "";
		inputs.clear();
	}

	@Override
	public boolean connected() {
		return joystick != 0;
	}

	@Override
	public boolean isGamepad() {
		return gamepad != 0;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public List<PadInput> inputs() {
		return inputs;
	}

	@Override
	public double value(PadInput input) {
		if (input.index < 0) {
			return 0;
		}
		if (joystick == 0) {
			return 0;
		}
		if (!input.raw) {
			if (gamepad == 0) {
				return 0;
			}
			return switch (input.kind) {
				case BUTTON -> input.index < GAMEPAD_BUTTONS && SDLGamepad.SDL_GetGamepadButton(gamepad, input.index) ? 1 : 0;
				case AXIS -> input.index < GAMEPAD_AXES ? Analog.axisTilt(SDLGamepad.SDL_GetGamepadAxis(gamepad, input.index), input.direction) : 0;
				case HAT -> 0;
			};
		}
		return switch (input.kind) {
			case BUTTON -> input.index < SDLJoystick.SDL_GetNumJoystickButtons(joystick) && SDLJoystick.SDL_GetJoystickButton(joystick, input.index) ? 1 : 0;
			case AXIS -> input.index < SDLJoystick.SDL_GetNumJoystickAxes(joystick)
					? Analog.axisTilt(SDLJoystick.SDL_GetJoystickAxis(joystick, input.index), input.direction) : 0;
			case HAT -> input.index < SDLJoystick.SDL_GetNumJoystickHats(joystick)
					&& (SDLJoystick.SDL_GetJoystickHat(joystick, input.index) & input.direction) != 0 ? 1 : 0;
		};
	}
}
