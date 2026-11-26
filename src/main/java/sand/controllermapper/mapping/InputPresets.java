package sand.controllermapper.mapping;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Common button layouts, put in the left column of the rows the mod comes with, by their role. Makers differ, so
 * these are starting points: a button that does not match is set again by pushing it.
 */
public final class InputPresets {
	private static final int HAT_UP = 1;
	private static final int HAT_RIGHT = 2;
	private static final int HAT_DOWN = 4;
	private static final int HAT_LEFT = 8;

	/** Translated as controller_mapper.preset.(id), with a .tooltip. */
	public record Preset(String id, Map<String, PadInput> inputs) {
	}

	public static final List<Preset> ALL = List.of(gamepad(), dinputGeneric(), dinputLogitech(), dinputElecom());

	private InputPresets() {
	}

	/** SDL's gamepad layout, for pads SDL knows: the same as a new profile's. */
	private static Preset gamepad() {
		Map<String, PadInput> inputs = new HashMap<>();
		for (Role role : Defaults.profile().roles) {
			if (role.name.startsWith(Defaults.ROLE)) {
				inputs.put(role.name.substring(Defaults.ROLE.length()), role.input);
			}
		}
		return new Preset("gamepad", java.util.Collections.unmodifiableMap(inputs));
	}

	/** Many plain USB pads: buttons 0 to 3 are top, right, bottom, left; then L1, R1, L2, R2, Select, Start, L3, R3. */
	private static Preset dinputGeneric() {
		Map<String, PadInput> inputs = raw("y", "b", "a", "x");
		return new Preset("dinput_generic", java.util.Collections.unmodifiableMap(inputs));
	}

	/** Logitech's DirectInput mode and pads like it: buttons 0 to 3 are left, bottom, right, top. */
	private static Preset dinputLogitech() {
		Map<String, PadInput> inputs = raw("x", "a", "b", "y");
		return new Preset("dinput_logitech", java.util.Collections.unmodifiableMap(inputs));
	}

	/**
	 * ELECOM's pads in DirectInput, as the GP20X read here (261111, the player's own): buttons 0 to 3 are bottom, right,
	 * left, top (Xbox's order); then LB, RB, LT, RT, the stick clicks, Back, Start, and the guide at 12.
	 */
	private static Preset dinputElecom() {
		Map<String, PadInput> inputs = raw("a", "b", "x", "y");
		String[] rest = {"lb", "rb", "lt", "rt", "ls", "rs", "back", "start", "guide"};
		for (int i = 0; i < rest.length; i++) {
			inputs.put(rest[i], new PadInput(PadInput.Kind.BUTTON, true, 4 + i, 0));
		}
		return new Preset("dinput_elecom", java.util.Collections.unmodifiableMap(inputs));
	}

	/** The raw layout the DirectInput ones share past the first four buttons, given in their order. */
	private static Map<String, PadInput> raw(String first, String second, String third, String fourth) {
		Map<String, PadInput> inputs = new HashMap<>();
		String[] buttons = {first, second, third, fourth, "lb", "rb", "lt", "rt", "back", "start", "ls", "rs"};
		for (int i = 0; i < buttons.length; i++) {
			inputs.put(buttons[i], new PadInput(PadInput.Kind.BUTTON, true, i, 0));
		}
		inputs.put("guide", null);
		inputs.put("c", null);
		inputs.put("z", null);
		inputs.put("dpad_up", hat(HAT_UP));
		inputs.put("dpad_down", hat(HAT_DOWN));
		inputs.put("dpad_left", hat(HAT_LEFT));
		inputs.put("dpad_right", hat(HAT_RIGHT));
		// Up is negative, as on SDL's gamepad axes
		inputs.put("left_up", axis(1, -1));
		inputs.put("left_down", axis(1, 1));
		inputs.put("left_left", axis(0, -1));
		inputs.put("left_right", axis(0, 1));
		inputs.put("right_up", axis(3, -1));
		inputs.put("right_down", axis(3, 1));
		inputs.put("right_left", axis(2, -1));
		inputs.put("right_right", axis(2, 1));
		return inputs;
	}

	private static PadInput hat(int direction) {
		return new PadInput(PadInput.Kind.HAT, true, 0, direction);
	}

	private static PadInput axis(int index, int direction) {
		return new PadInput(PadInput.Kind.AXIS, true, index, direction);
	}

	/** Every row's input to none, added rows too. The outputs stay. */
	public static void clearInputs(Profile profile) {
		for (Role role : profile.roles) {
			role.input = null;
		}
	}

	/**
	 * Puts the preset's inputs in the rows the mod comes with, found by their role. Rows the player renamed or added
	 * stay as they are.
	 *
	 * @return how many rows were set
	 */
	public static int apply(Preset preset, Profile profile) {
		int set = 0;
		for (Role role : profile.roles) {
			if (!role.name.startsWith(Defaults.ROLE)) {
				continue;
			}
			String id = role.name.substring(Defaults.ROLE.length());
			if (preset.inputs().containsKey(id)) {
				PadInput input = preset.inputs().get(id);
				role.input = input == null ? null : input.copy();
				set++;
			}
		}
		return set;
	}

	/** Every row's output to none: the left column and the roles stay. */
	public static void clearOutputs(Profile profile) {
		for (Role role : profile.roles) {
			role.output = Output.none();
		}
	}
}
