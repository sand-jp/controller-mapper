package sand.controllermapper.mapping;

import java.util.HashSet;
import java.util.Set;

/**
 * Waits for an input to be pushed, to set a row by it. What is already pushed when it starts, such as a trigger the
 * capture was clicked with or a stick resting off its middle, counts only after it has been let go.
 */
public final class PadCapture {
	public static final double PUSHED = 0.6;
	public static final double LET_GO = 0.3;

	private final Set<PadInput> held = new HashSet<>();
	private boolean started;

	/** The input pushed this frame, or null. */
	public PadInput step(PadState pad) {
		if (!pad.connected()) {
			return null;
		}
		if (!started) {
			started = true;
			for (PadInput input : pad.inputs()) {
				if (pad.value(input) > LET_GO) {
					held.add(input);
				}
			}
			return null;
		}
		PadInput found = null;
		for (PadInput input : pad.inputs()) {
			double value = pad.value(input);
			if (held.contains(input)) {
				if (value < LET_GO) {
					held.remove(input);
				}
			} else if (value > PUSHED && found == null) {
				found = input;
			}
		}
		return found == null ? null : found.copy();
	}
}
