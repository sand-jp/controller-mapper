package sand.controllermapper.mapping;

/** What a role remembers between frames: whether it was pushed, its toggle, and its tap and turbo clocks. */
public final class RoleState {
	/** How long a tap stays down, in seconds: past a game tick, so what checks held keys each tick sees it. */
	public static final double TAP_SECONDS = 0.07;

	private boolean pushed;
	private boolean toggled;
	private double tapLeft;
	private double turboClock;

	/**
	 * Whether the output is down for this frame.
	 *
	 * @param pushed         the input is past its press point now
	 * @param seconds        since the last frame
	 * @param turboPerSecond presses a second for the turbo
	 * @param turboAllowed   the cheat switch is on; else the turbo is a plain hold
	 */
	public boolean step(Mode mode, boolean pushed, double seconds, double turboPerSecond, boolean turboAllowed) {
		boolean started = pushed && !this.pushed;
		this.pushed = pushed;
		return switch (mode) {
			case HOLD -> pushed;
			case TOGGLE -> {
				if (started) {
					toggled = !toggled;
				}
				yield toggled;
			}
			case TAP -> {
				if (started) {
					tapLeft = TAP_SECONDS;
					yield true;
				}
				tapLeft -= seconds;
				yield tapLeft > 0;
			}
			case SWITCH -> started;
			case TURBO -> {
				if (!turboAllowed) {
					yield pushed;
				}
				if (!pushed) {
					turboClock = 0;
					yield false;
				}
				double period = 1 / Math.max(1, turboPerSecond);
				turboClock = started ? 0 : (turboClock + seconds) % period;
				// Down for the first half of each period, so the first press is at once
				yield turboClock < period / 2;
			}
		};
	}

	/**
	 * Taken as pushed or not without a push or a letting go: as the profile changes, what is held then goes on as
	 * held, and a toggle or a tap waits for the next push.
	 */
	public void prime(boolean pushed) {
		this.pushed = pushed;
	}

	/** A toggle that is on goes off; the rest is kept. Whether it was on. */
	public boolean dropToggle() {
		boolean was = toggled;
		toggled = false;
		return was;
	}

	/** Forgets all, as when the rows change or the pad goes away: a toggle is off again. */
	public void reset() {
		pushed = false;
		toggled = false;
		tapLeft = 0;
		turboClock = 0;
	}
}
