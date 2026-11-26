package sand.controllermapper.mapping;

import java.util.ArrayList;
import java.util.List;

/**
 * The rows a new profile starts with: every input of SDL's gamepad layout, named for its place on the pad, set for
 * playing on foot. Outputs go through the game's key mappings, so rebinding a key in the game's controls follows.
 */
public final class Defaults {
	public static final String ROLE = "controller_mapper.role.";
	public static final String PROFILE = "controller_mapper.profile.default";
	/** A row the player added, with its number after "#". */
	public static final String NEW_ROLE = "controller_mapper.new_role";

	/** The name of a row added to these: its number one past the highest of the rows added before, so none is shown twice. */
	public static String newRoleName(java.util.List<Role> roles) {
		int highest = 0;
		for (Role role : roles) {
			if (role.name.startsWith(NEW_ROLE + "#")) {
				try {
					highest = Math.max(highest, Integer.parseInt(role.name.substring(NEW_ROLE.length() + 1)));
				} catch (NumberFormatException e) {
					// A name typed in by hand
				}
			}
		}
		return NEW_ROLE + "#" + Math.max(highest + 1, roles.size() + 1);
	}
	private static final int SPARE_ROWS = 2;

	// SDL's gamepad buttons and axes (SDL_GAMEPAD_BUTTON_*, SDL_GAMEPAD_AXIS_*)
	public static final int SOUTH = 0;
	public static final int EAST = 1;
	public static final int WEST = 2;
	public static final int NORTH = 3;
	public static final int BACK = 4;
	public static final int GUIDE = 5;
	public static final int START = 6;
	public static final int LEFT_STICK = 7;
	public static final int RIGHT_STICK = 8;
	public static final int LEFT_SHOULDER = 9;
	public static final int RIGHT_SHOULDER = 10;
	public static final int DPAD_UP = 11;
	public static final int DPAD_DOWN = 12;
	public static final int DPAD_LEFT = 13;
	public static final int DPAD_RIGHT = 14;
	public static final int AXIS_LEFT_X = 0;
	public static final int AXIS_LEFT_Y = 1;
	public static final int AXIS_RIGHT_X = 2;
	public static final int AXIS_RIGHT_Y = 3;
	public static final int AXIS_LEFT_TRIGGER = 4;
	public static final int AXIS_RIGHT_TRIGGER = 5;

	/** Dots a second at full tilt: about 180 degrees a second at the game's default mouse sensitivity. */
	public static final double LOOK_SPEED = 1200;

	private Defaults() {
	}

	public static Profile profile() {
		List<Role> roles = new ArrayList<>();
		roles.add(role("a", PadInput.button(SOUTH), Output.mapping("key.jump")));
		roles.add(role("b", PadInput.button(EAST), Output.mapping("key.drop")));
		roles.add(role("x", PadInput.button(WEST), Output.mapping("key.swapOffhand")));
		roles.add(role("y", PadInput.button(NORTH), Output.mapping("key.inventory")));
		// Six-button pads: SDL has no fixed place for C and Z, so they are set by pressing
		roles.add(role("c", null, Output.none()));
		roles.add(role("z", null, Output.none()));
		roles.add(role("lb", PadInput.button(LEFT_SHOULDER), Output.scroll(1)));
		roles.add(role("rb", PadInput.button(RIGHT_SHOULDER), Output.scroll(-1)));
		roles.add(role("lt", PadInput.axis(AXIS_LEFT_TRIGGER, 1), Output.mapping("key.use")));
		roles.add(role("rt", PadInput.axis(AXIS_RIGHT_TRIGGER, 1), Output.mapping("key.attack")));
		roles.add(role("back", PadInput.button(BACK), Output.mapping("key.playerlist")));
		roles.add(role("start", PadInput.button(START), Output.key("key.keyboard.escape")));
		roles.add(role("guide", PadInput.button(GUIDE), Output.none()));
		roles.add(role("ls", PadInput.button(LEFT_STICK), Output.mapping("key.sprint")));
		roles.add(role("rs", PadInput.button(RIGHT_STICK), Output.mapping("key.sneak")));
		roles.add(role("dpad_up", PadInput.button(DPAD_UP), Output.mapping("key.togglePerspective")));
		roles.add(role("dpad_down", PadInput.button(DPAD_DOWN), Output.mapping("key.pickItem")));
		roles.add(role("dpad_left", PadInput.button(DPAD_LEFT), Output.scroll(1)));
		roles.add(role("dpad_right", PadInput.button(DPAD_RIGHT), Output.scroll(-1)));
		// SDL's sticks are negative up
		roles.add(stick("left_up", PadInput.axis(AXIS_LEFT_Y, -1), Output.mapping("key.forward")));
		roles.add(stick("left_down", PadInput.axis(AXIS_LEFT_Y, 1), Output.mapping("key.back")));
		roles.add(stick("left_left", PadInput.axis(AXIS_LEFT_X, -1), Output.mapping("key.left")));
		roles.add(stick("left_right", PadInput.axis(AXIS_LEFT_X, 1), Output.mapping("key.right")));
		roles.add(role("right_up", PadInput.axis(AXIS_RIGHT_Y, -1), Output.move(0, -LOOK_SPEED, true)));
		roles.add(role("right_down", PadInput.axis(AXIS_RIGHT_Y, 1), Output.move(0, LOOK_SPEED, true)));
		roles.add(role("right_left", PadInput.axis(AXIS_RIGHT_X, -1), Output.move(-LOOK_SPEED, 0, true)));
		roles.add(role("right_right", PadInput.axis(AXIS_RIGHT_X, 1), Output.move(LOOK_SPEED, 0, true)));
		// Empty rows, so it shows that rows are free slots to fill
		for (int i = 0; i < SPARE_ROWS; i++) {
			roles.add(new Role(NEW_ROLE + "#" + (roles.size() + 1), null, Output.none()));
		}
		return new Profile(PROFILE, roles);
	}

	private static Role role(String id, PadInput input, Output output) {
		return new Role(ROLE + id, input, output);
	}

	/** Walking from a stick: a light tilt is enough. */
	private static Role stick(String id, PadInput input, Output output) {
		Role role = role(id, input, output);
		role.pressPoint = 0.35;
		return role;
	}
}
