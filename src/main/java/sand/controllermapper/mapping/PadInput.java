package sand.controllermapper.mapping;

import java.util.Objects;

/**
 * One physical input: a button, one direction of an axis, or one direction of a hat. By SDL's gamepad layout, the same
 * on every maker's pad SDL knows, or raw by the joystick's own numbers, for pads it does not.
 */
public final class PadInput {
	public enum Kind {
		BUTTON, AXIS, HAT
	}

	public Kind kind = Kind.BUTTON;
	/** The joystick's own numbers rather than SDL's gamepad layout. Hats are only raw. */
	public boolean raw;
	public int index;
	/** An axis: 1 or -1. A hat: its SDL bit (up 1, right 2, down 4, left 8). A button: unused. */
	public int direction;

	public PadInput() {
	}

	public PadInput(Kind kind, boolean raw, int index, int direction) {
		this.kind = kind;
		this.raw = raw;
		this.index = index;
		this.direction = direction;
	}

	public static PadInput button(int index) {
		return new PadInput(Kind.BUTTON, false, index, 0);
	}

	public static PadInput axis(int index, int direction) {
		return new PadInput(Kind.AXIS, false, index, direction);
	}

	public PadInput copy() {
		return new PadInput(kind, raw, index, direction);
	}

	/** A hand-edited file may leave out the kind, or give a direction that cannot be. */
	public boolean isValid() {
		if (kind == null || index < 0) {
			return false;
		}
		return switch (kind) {
			case BUTTON -> true;
			case AXIS -> direction == 1 || direction == -1;
			case HAT -> raw && (direction == 1 || direction == 2 || direction == 4 || direction == 8);
		};
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof PadInput p && p.kind == kind && p.raw == raw && p.index == index && p.direction == direction;
	}

	@Override
	public int hashCode() {
		return Objects.hash(kind, raw, index, direction);
	}

	@Override
	public String toString() {
		return (raw ? "raw " : "") + kind + " " + index + (kind == Kind.BUTTON ? "" : " " + direction);
	}
}
