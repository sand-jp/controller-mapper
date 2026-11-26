package sand.controllermapper.mapping;

/** A tilt from 0 to 1, shaped for output. */
public final class Analog {
	private Analog() {
	}

	/** Nothing up to the deadzone, then 0 to 1 over the rest, raised to the curve. */
	public static double shape(double tilt, double deadzone, double curve) {
		if (!(tilt > deadzone)) {
			return 0;
		}
		double spread = Math.min(1, (tilt - deadzone) / (1 - deadzone));
		return Math.pow(spread, curve);
	}

	/** An SDL axis, -32768 to 32767, as the tilt one way: 0 the other way. */
	public static double axisTilt(short raw, int direction) {
		double value = raw / 32767.0 * direction;
		return Math.max(0, Math.min(1, value));
	}
}
