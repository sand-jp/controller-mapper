package sand.controllermapper;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;
import sand.controllermapper.mapping.PadInput;
import sand.controllermapper.mapping.PadState;

/**
 * The pad chosen on the screen by its name, or else the first gamepad, or else the first device of any kind, read
 * through the game's own GLFW (before 26.3). A pad GLFW knows is read by its gamepad layout, put in SDL's numbers so
 * that the rows are the same as on 26.3; one it does not, raw only. Read once a frame, in {@link #refresh}.
 */
final class PadReader implements PadState {
	/** SDL's number for each of GLFW's gamepad buttons (A B X Y, LB RB, Back Start Guide, the sticks, up right down left). */
	private static final int[] SDL_BUTTON = {0, 1, 2, 3, 9, 10, 4, 6, 5, 7, 8, 11, 14, 12, 13};
	/** SDL's buttons, so the rows read the same numbers on every version. */
	private static final int SDL_BUTTONS = 26;
	/** GLFW's gamepad axes are in SDL's order: the sticks, then the triggers. */
	private static final int AXES = 6;
	private static final int[] HAT_BITS = {GLFW.GLFW_HAT_UP, GLFW.GLFW_HAT_RIGHT, GLFW.GLFW_HAT_DOWN, GLFW.GLFW_HAT_LEFT};
	private static final double LOOK_EVERY = 1;

	private final int[] glfwButton = new int[SDL_BUTTONS];
	private final GLFWGamepadState state = GLFWGamepadState.create();
	private int joystick = -1;
	private boolean gamepad;
	private String name = "";
	private String opened = "";
	private double lastLook = Double.NEGATIVE_INFINITY;
	private final List<PadInput> inputs = new ArrayList<>();
	private float[] axes = new float[0];
	private byte[] buttons = new byte[0];
	private byte[] hats = new byte[0];

	PadReader() {
		Arrays.fill(glfwButton, -1);
		for (int i = 0; i < SDL_BUTTON.length; i++) {
			glfwButton[SDL_BUTTON[i]] = i;
		}
	}

	/** GLFW's joysticks are always there. */
	boolean start() {
		return true;
	}

	/**
	 * Lets a pad go when it is unplugged or another is chosen, looks for one now and then while there is none, and
	 * reads the one there is.
	 *
	 * @param wanted the device's name, or "" for the first one found
	 */
	void refresh(double now, String wanted) {
		if (joystick >= 0 && !GLFW.glfwJoystickPresent(joystick)) {
			ControllerMapper.LOGGER.info("Controller unplugged: {}", name);
			close();
		}
		if (!wanted.equals(opened)) {
			close();
			opened = wanted;
			lastLook = Double.NEGATIVE_INFINITY;
		}
		if (joystick < 0 && now - lastLook >= LOOK_EVERY) {
			lastLook = now;
			open(wanted);
		}
		if (joystick >= 0) {
			read();
		}
	}

	List<Mapper.Device> devices() {
		List<Mapper.Device> devices = new ArrayList<>();
		for (int id = GLFW.GLFW_JOYSTICK_1; id <= GLFW.GLFW_JOYSTICK_LAST; id++) {
			if (GLFW.glfwJoystickPresent(id)) {
				devices.add(new Mapper.Device(String.valueOf(GLFW.glfwGetJoystickName(id)), GLFW.glfwJoystickIsGamepad(id)));
			}
		}
		return devices;
	}

	private void open(String wanted) {
		int chosen = -1;
		int firstAny = -1;
		for (int id = GLFW.GLFW_JOYSTICK_1; id <= GLFW.GLFW_JOYSTICK_LAST && chosen < 0; id++) {
			if (!GLFW.glfwJoystickPresent(id)) {
				continue;
			}
			if (wanted.isEmpty()) {
				if (GLFW.glfwJoystickIsGamepad(id)) {
					chosen = id;
				} else if (firstAny < 0) {
					firstAny = id;
				}
			} else if (String.valueOf(GLFW.glfwGetJoystickName(id)).equals(wanted)) {
				chosen = id;
			}
		}
		if (chosen < 0) {
			chosen = wanted.isEmpty() ? firstAny : -1;
		}
		if (chosen < 0) {
			return;
		}
		joystick = chosen;
		gamepad = GLFW.glfwJoystickIsGamepad(chosen);
		name = String.valueOf(GLFW.glfwGetJoystickName(chosen));
		read();
		listInputs();
		ControllerMapper.LOGGER.info("Controller found: {} ({})", name, gamepad ? "gamepad layout" : "raw numbers only");
	}

	private void read() {
		if (gamepad && !GLFW.glfwGetGamepadState(joystick, state)) {
			gamepad = false;
		}
		FloatBuffer rawAxes = GLFW.glfwGetJoystickAxes(joystick);
		axes = new float[rawAxes == null ? 0 : rawAxes.remaining()];
		for (int i = 0; i < axes.length; i++) {
			axes[i] = rawAxes.get(rawAxes.position() + i);
		}
		ByteBuffer rawHats = GLFW.glfwGetJoystickHats(joystick);
		hats = copy(rawHats);
		// GLFW also lists each hat as four buttons after the real ones: those are read as hats
		byte[] allButtons = copy(GLFW.glfwGetJoystickButtons(joystick));
		buttons = Arrays.copyOf(allButtons, Math.max(0, allButtons.length - 4 * hats.length));
	}

	private static byte[] copy(ByteBuffer buffer) {
		byte[] bytes = new byte[buffer == null ? 0 : buffer.remaining()];
		for (int i = 0; i < bytes.length; i++) {
			bytes[i] = buffer.get(buffer.position() + i);
		}
		return bytes;
	}

	private void listInputs() {
		inputs.clear();
		if (gamepad) {
			for (int sdl : SDL_BUTTON) {
				inputs.add(PadInput.button(sdl));
			}
			for (int i = 0; i < AXES; i++) {
				inputs.add(PadInput.axis(i, 1));
				inputs.add(PadInput.axis(i, -1));
			}
			return;
		}
		for (int i = 0; i < buttons.length; i++) {
			inputs.add(new PadInput(PadInput.Kind.BUTTON, true, i, 0));
		}
		for (int i = 0; i < axes.length; i++) {
			inputs.add(new PadInput(PadInput.Kind.AXIS, true, i, 1));
			inputs.add(new PadInput(PadInput.Kind.AXIS, true, i, -1));
		}
		for (int i = 0; i < hats.length; i++) {
			for (int bit : HAT_BITS) {
				inputs.add(new PadInput(PadInput.Kind.HAT, true, i, bit));
			}
		}
	}

	private void close() {
		joystick = -1;
		gamepad = false;
		name = "";
		inputs.clear();
		axes = new float[0];
		buttons = new byte[0];
		hats = new byte[0];
	}

	@Override
	public boolean connected() {
		return joystick >= 0;
	}

	@Override
	public boolean isGamepad() {
		return gamepad;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public List<PadInput> inputs() {
		return inputs;
	}

	/** A tilt one way, from GLFW's -1 to 1. */
	private static double tilt(double value, int direction) {
		return Math.max(0, Math.min(1, value * direction));
	}

	@Override
	public double value(PadInput input) {
		if (input.index < 0 || joystick < 0) {
			return 0;
		}
		if (!input.raw) {
			if (!gamepad) {
				return 0;
			}
			return switch (input.kind) {
				case BUTTON -> input.index < SDL_BUTTONS && glfwButton[input.index] >= 0
						&& state.buttons(glfwButton[input.index]) == GLFW.GLFW_PRESS ? 1 : 0;
				// The triggers rest at -1 in GLFW and at 0 in SDL
				case AXIS -> input.index >= AXES ? 0 : input.index >= GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER
						? tilt((state.axes(input.index) + 1) / 2, input.direction) : tilt(state.axes(input.index), input.direction);
				case HAT -> 0;
			};
		}
		return switch (input.kind) {
			case BUTTON -> input.index < buttons.length && buttons[input.index] == GLFW.GLFW_PRESS ? 1 : 0;
			case AXIS -> input.index < axes.length ? tilt(axes[input.index], input.direction) : 0;
			case HAT -> input.index < hats.length && (hats[input.index] & input.direction) != 0 ? 1 : 0;
		};
	}
}
