package sand.controllermapper.mapping;

import java.util.List;

/** The pad as read this frame. The game's is SDL's; the tests put in their own. */
public interface PadState {
	boolean connected();

	/** SDL knows its layout, so its inputs are by the gamepad layout rather than raw. */
	boolean isGamepad();

	String name();

	/** From 0 to 1: a button 0 or 1, an axis or hat that way. */
	double value(PadInput input);

	/** Every input it has, for pressing one to set a row. */
	List<PadInput> inputs();
}
