package sand.controllermapper.mapping;

/** What a role sends to the game, as the keyboard and mouse would. */
public final class Output {
	public enum Type {
		NONE,
		/** A keyboard key or a mouse button, by the game's name for it. */
		KEY,
		/** Whatever key a key mapping is bound to when pushed, so rebinding it in the game's controls follows. */
		KEY_MAPPING,
		MOUSE_MOVE,
		SCROLL,
		/** Acts on the other rows while it is on: see {@link Special}. */
		SPECIAL;

		public Type next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	public Type type = Type.NONE;
	/** KEY: the game's key name, as key.keyboard.a or key.mouse.left. KEY_MAPPING: the mapping's name, as key.jump. */
	public String key = "";
	/** MOUSE_MOVE: in dots, once a push, or each second at full tilt when proportional. SCROLL: y is the clicks a push. */
	public double x;
	public double y;
	/** MOUSE_MOVE only: moves all the time it is held, as fast as it is tilted. */
	public boolean proportional;
	/** SPECIAL only: what it does. */
	public Special special = Special.TURBO_ON;
	/** SPECIAL with SENSITIVITY: the cursor's speed on a screen is multiplied by this while it is on. */
	public double factor = DEFAULT_FACTOR;
	/**
	 * SPECIAL with SENSITIVITY: the view's speed in the world is multiplied by this while it is on. Below 0 in a file
	 * from before it was there (Gson leaves the field as made): then the same as {@link #factor}, as it was.
	 */
	public double viewFactor = -1;
	/** SPECIAL with PROFILE: the profile put in, by its id; "" for none. */
	public String profile = "";
	/** SCROLL and a push's MOUSE_MOVE on Hold or Toggle: the first at once, then after this many seconds again and again. */
	public double repeatDelay = DEFAULT_REPEAT_DELAY;
	/** SCROLL and a push's MOUSE_MOVE on Hold or Toggle: seconds between the ones that follow. */
	public double repeatInterval = DEFAULT_REPEAT_INTERVAL;

	public static final double MIN_REPEAT_DELAY = 0.05;
	public static final double MAX_REPEAT_DELAY = 2;
	public static final double DEFAULT_REPEAT_DELAY = 0.4;
	public static final double MIN_REPEAT_INTERVAL = 0.02;
	public static final double MAX_REPEAT_INTERVAL = 1;
	public static final double DEFAULT_REPEAT_INTERVAL = 0.1;

	public static final double MIN_FACTOR = 0.1;
	public static final double MAX_FACTOR = 3;
	public static final double DEFAULT_FACTOR = 0.5;

	/** What a special row does while it is on. */
	public enum Special {
		/** The rows that fit, held keys and buttons on Hold, become turbo. Only with the cheat switch. */
		TURBO_ON,
		/** The turbo rows become Hold. */
		TURBO_OFF,
		/** The cursor's and the view's speeds are multiplied by the factor. */
		SENSITIVITY,
		/** Another profile's rows act instead: while held or toggled on, or for good with the Switch mode. */
		PROFILE;

		public Special next() {
			return values()[(ordinal() + 1) % values().length];
		}
	}

	public static Output special(Special special) {
		Output o = new Output();
		o.type = Type.SPECIAL;
		o.special = special;
		o.viewFactor = DEFAULT_FACTOR;
		return o;
	}

	public static Output none() {
		return new Output();
	}

	public static Output key(String name) {
		Output o = new Output();
		o.type = Type.KEY;
		o.key = name;
		return o;
	}

	public static Output mapping(String name) {
		Output o = new Output();
		o.type = Type.KEY_MAPPING;
		o.key = name;
		return o;
	}

	public static Output move(double x, double y, boolean proportional) {
		Output o = new Output();
		o.type = Type.MOUSE_MOVE;
		o.x = x;
		o.y = y;
		o.proportional = proportional;
		return o;
	}

	public static Output scroll(double clicks) {
		Output o = new Output();
		o.type = Type.SCROLL;
		o.y = clicks;
		return o;
	}

	/** Held down and let go, as a key is; the rest are pushes or a flow. */
	public boolean isHeld() {
		return type == Type.KEY || type == Type.KEY_MAPPING;
	}

	/** Sent once a push, and again and again while held as a held key repeats: the wheel, and a movement by pushes. */
	public boolean repeats() {
		return type == Type.SCROLL || (type == Type.MOUSE_MOVE && !proportional);
	}

	/** Follows the tilt every frame, without a push: the mode does not apply. */
	public boolean isFlow() {
		return type == Type.MOUSE_MOVE && proportional;
	}

	public Output copy() {
		Output o = new Output();
		o.type = type;
		o.key = key;
		o.x = x;
		o.y = y;
		o.proportional = proportional;
		o.special = special;
		o.factor = factor;
		o.viewFactor = viewFactor;
		o.profile = profile;
		o.repeatDelay = repeatDelay;
		o.repeatInterval = repeatInterval;
		return o;
	}
}
