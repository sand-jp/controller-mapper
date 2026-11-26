package sand.controllermapper.mapping;

/** How a push becomes the output being down. */
public enum Mode {
	/** Down while held. */
	HOLD,
	/** One push down, the next push up. */
	TOGGLE,
	/** A short press on each push, however long it is held. */
	TAP,
	/** Pressed again and again while held. Counts as a cheat: without the switch it is HOLD. */
	TURBO,
	/** For the special row that changes the profile only: each push puts the other profile in use for good. */
	SWITCH;

	/**
	 * A special row is on while held, or from one push to the next; the one that changes the profile can also put it
	 * in for good. Tap and turbo make no sense for them.
	 */
	public Mode nextForSpecial(boolean profile) {
		return switch (this) {
			case HOLD -> TOGGLE;
			case TOGGLE -> profile ? SWITCH : HOLD;
			default -> HOLD;
		};
	}

	public Mode next(boolean turboAllowed) {
		Mode next = values()[(ordinal() + 1) % values().length];
		return next == SWITCH || next == TURBO && !turboAllowed ? values()[0] : next;
	}
}
