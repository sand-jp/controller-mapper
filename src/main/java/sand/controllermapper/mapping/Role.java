package sand.controllermapper.mapping;

/**
 * The middle of a row: a named slot, such as the A button, with the pad's input on one side and the output on the
 * other. The input is put in by pressing it, whatever number the maker gave it.
 */
public final class Role {
	public static final double MAX_DEADZONE = 0.5;
	public static final double MIN_PRESS_POINT = 0.05;
	public static final double MAX_PRESS_POINT = 0.95;
	public static final double MIN_CURVE = 1;
	public static final double MAX_CURVE = 4;
	public static final double MAX_MOVE = 4000;
	public static final double MAX_SCROLL = 10;

	/** A translation key of this mod's own for the roles it comes with, else the player's own text. */
	public String name = "";
	/** Null for none. */
	public PadInput input;
	public Output output = Output.none();
	public Mode mode = Mode.HOLD;
	/** For outputs that are pushed: how far a stick or trigger is tilted to count as pushed. */
	public double pressPoint = 0.5;
	/** For the proportional movement: the tilt below this is nothing, and the rest is spread from there. */
	public double deadzone = 0.15;
	/** For the proportional movement: the power of the tilt; higher stays fine near the middle. */
	public double curve = 2;

	public Role() {
	}

	public Role(String name, PadInput input, Output output) {
		this.name = name;
		this.input = input;
		this.output = output;
	}

	public Role mode(Mode mode) {
		this.mode = mode;
		return this;
	}

	public Role copy() {
		Role r = new Role(name, input == null ? null : input.copy(), output.copy());
		r.mode = mode;
		r.pressPoint = pressPoint;
		r.deadzone = deadzone;
		r.curve = curve;
		return r;
	}

	/** Every value taken from the other, kept as this same object (the rows hold it). */
	public void set(Role from) {
		Role c = from.copy();
		name = c.name;
		input = c.input;
		output = c.output;
		mode = c.mode;
		pressPoint = c.pressPoint;
		deadzone = c.deadzone;
		curve = c.curve;
	}

	/** A hand-edited file's gaps and numbers out of range, put right. */
	public void repair() {
		if (name == null) {
			name = "";
		}
		if (input != null && !input.isValid()) {
			input = null;
		}
		if (output == null || output.type == null) {
			output = Output.none();
		}
		if (output.key == null) {
			output.key = "";
		}
		if (output.special == null) {
			output.special = Output.Special.TURBO_ON;
		}
		output.factor = clamp(output.factor, Output.MIN_FACTOR, Output.MAX_FACTOR, Output.DEFAULT_FACTOR);
		output.viewFactor = output.viewFactor < 0 ? output.factor : clamp(output.viewFactor, Output.MIN_FACTOR, Output.MAX_FACTOR, Output.DEFAULT_FACTOR);
		output.repeatDelay = clamp(output.repeatDelay, Output.MIN_REPEAT_DELAY, Output.MAX_REPEAT_DELAY, Output.DEFAULT_REPEAT_DELAY);
		output.repeatInterval = clamp(output.repeatInterval, Output.MIN_REPEAT_INTERVAL, Output.MAX_REPEAT_INTERVAL, Output.DEFAULT_REPEAT_INTERVAL);
		if (output.profile == null) {
			output.profile = "";
		}
		if (mode == null) {
			mode = Mode.HOLD;
		}
		mode = fitMode(mode, output);
		double moveLimit = output.type == Output.Type.SCROLL ? MAX_SCROLL : MAX_MOVE;
		output.x = clamp(output.x, -moveLimit, moveLimit, 0);
		output.y = clamp(output.y, -moveLimit, moveLimit, 0);
		pressPoint = clamp(pressPoint, MIN_PRESS_POINT, MAX_PRESS_POINT, 0.5);
		deadzone = clamp(deadzone, 0, MAX_DEADZONE, 0.15);
		curve = clamp(curve, MIN_CURVE, MAX_CURVE, 2);
	}

	/** The mode if it goes with the output, else Hold: Switch is for the profile's special row only, and a special row is on or off. */
	public static Mode fitMode(Mode mode, Output output) {
		boolean special = output.type == Output.Type.SPECIAL;
		boolean profile = special && output.special == Output.Special.PROFILE;
		if (mode == Mode.SWITCH ? !profile : special && mode != Mode.HOLD && mode != Mode.TOGGLE) {
			return Mode.HOLD;
		}
		return mode;
	}

	static double clamp(double value, double min, double max, double fallback) {
		return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback;
	}
}
