package sand.controllermapper.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import sand.controllermapper.Mapper;
import sand.controllermapper.mapping.Output;
import sand.controllermapper.mapping.Role;

/** A row's output set by the next key or mouse button pressed, as the game's controls screen does. Escape leaves it as it was. */
final class OutputCapture {
	private Role role;
	private Runnable then;

	void start(Role role, Runnable then) {
		this.role = role;
		this.then = then;
		Mapper.paused = true;
	}

	boolean isFor(Role role) {
		return this.role == role;
	}

	boolean isActive() {
		return role != null;
	}

	boolean key(KeyEvent event) {
		if (role == null) {
			return false;
		}
		if (!event.isEscape()) {
			set(InputConstants.getKey(event));
		}
		finish();
		return true;
	}

	boolean mouse(MouseButtonEvent event) {
		if (role == null) {
			return false;
		}
		set(InputConstants.Type.MOUSE.getOrCreate(event.button()));
		finish();
		return true;
	}

	private void set(InputConstants.Key key) {
		role.output = Output.key(key.getName());
	}

	private void finish() {
		Runnable done = then;
		cancel();
		if (done != null) {
			done.run();
		}
	}

	void cancel() {
		role = null;
		then = null;
		Mapper.paused = false;
	}
}
