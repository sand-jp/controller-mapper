package sand.controllermapper;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import sand.controllermapper.mapping.Analog;
import sand.controllermapper.mapping.MapperSettings;
import sand.controllermapper.mapping.Mode;
import sand.controllermapper.mapping.Output;
import sand.controllermapper.mapping.PadCapture;
import sand.controllermapper.mapping.PadInput;
import sand.controllermapper.mapping.PadState;
import sand.controllermapper.mapping.Profile;
import sand.controllermapper.mapping.Role;
import sand.controllermapper.mapping.RoleState;
import sand.controllermapper.mixin.KeyMappingAccessor;

/**
 * Each frame, before the game's ticks: the pad is read, and each row's output sent. Only while the game's window has
 * the focus; when it loses it, all that is held is let go and toggles are pressed again on its return. When the pad
 * goes, toggles are forgotten too, and when a screen opens (the game lets go of its keys then, so a toggle left on
 * would look on and do nothing).
 */
public final class Mapper {
	public static final String CONTROLIFY = "controlify";
	private static final PadReader READER = new PadReader();
	/** For the tests: read instead of the real pad when set. */
	public static PadState testPad;
	/** For the tests: as if the game's window had lost the focus. */
	public static boolean testFocusLost;
	private static final Map<Role, Run> RUNS = new IdentityHashMap<>();
	/** Inputs held when a capture ended: nothing until let go, or the push that set a row would also press its output. */
	private static final Set<PadInput> QUIET = new HashSet<>();
	/** The profile in use, as chosen; another may act for now in its place (see {@link #layer}). */
	private static Profile running;
	/** The row of the profile in use that has another profile act for now, held or toggled on; null for none. */
	private static Role layer;
	/** The profile whose rows acted on the last frame, to see when it changes. */
	private static Profile acting;
	/** The keys the rows hold now: as the profile changes, only those that differ are let go or pressed. */
	private static final Set<InputConstants.Key> PRESSED = new HashSet<>();
	private static long lastNanos;
	private static PadCapture capture;
	private static Consumer<PadInput> captured;
	private static boolean screenWasOpen;
	/** Key mappings a turbo makes no sense for: moving, the modifiers, what opens a screen or changes the view. */
	private static final Pattern FUNCTION_KEY = Pattern.compile("key\\.keyboard\\.f\\d+");
	private static final Set<String> NO_TURBO = Set.of("key.forward", "key.back", "key.left", "key.right", "key.sneak", "key.sprint",
			"key.inventory", "key.chat", "key.command", "key.playerlist", "key.advancements", "key.socialInteractions",
			"key.togglePerspective", "key.smoothCamera", "key.screenshot", "key.fullscreen", "key.spectatorOutlines",
			"key.hotbar.1", "key.hotbar.2", "key.hotbar.3", "key.hotbar.4", "key.hotbar.5", "key.hotbar.6", "key.hotbar.7",
			"key.hotbar.8", "key.hotbar.9", "key.saveToolbarActivator", "key.loadToolbarActivator");

	/** While a screen waits for a key from the keyboard or mouse: what the pad would send must not be taken for it. */
	public static boolean paused;

	private static final class Run {
		final RoleState state = new RoleState();
		boolean down;
		/** A row that repeats, held: for how long, and when it goes next. */
		double heldFor;
		double nextClick;
	}

	/** The smoothing's movement still to send. */
	private static double pendingX;
	private static double pendingY;
	/** The smoothing's time at full strength, in seconds: how long it takes to send about 63% of a movement. */
	private static final double SMOOTHING_SECONDS = 0.25;

	private Mapper() {
	}

	public static PadState pad() {
		return testPad != null ? testPad : READER;
	}

	public static void frame() {
		Minecraft minecraft = Minecraft.getInstance();
		long now = Util.getNanos();
		double seconds = lastNanos == 0 ? 0 : Math.min(0.1, (now - lastNanos) / 1e9);
		lastNanos = now;
		if (testPad == null) {
			if (!READER.start()) {
				return;
			}
			READER.refresh(now / 1e9, MapperConfig.current.device);
		}
		PadState pad = pad();
		if (!pad.connected()) {
			stop();
			return;
		}
		if (!minecraft.isWindowActive() || testFocusLost) {
			// Toggles are kept, and pressed again when the window is back
			letGo();
			return;
		}
		controlifyNotice(minecraft);
		if (paused) {
			stop();
			return;
		}
		if (capture != null) {
			stop();
			PadInput found = capture.step(pad);
			if (found != null) {
				// What is pushed now, the input just set among it, waits to be let go before it sends anything
				for (PadInput input : pad.inputs()) {
					if (pad.value(input) > PadCapture.LET_GO) {
						QUIET.add(input);
					}
				}
				Consumer<PadInput> then = captured;
				capture = null;
				captured = null;
				then.accept(found);
			}
			return;
		}
		MapperSettings settings = MapperConfig.current;
		if (settings.activeProfile() != running) {
			// Chosen on a screen, or the rows changed
			stop();
			running = settings.activeProfile();
		}
		QUIET.removeIf(input -> pad.value(input) < PadCapture.LET_GO);
		boolean screenOpen = GameScreens.current() != null;
		if (screenOpen && !screenWasOpen && settings.releaseTogglesOnScreen) {
			dropToggles();
		}
		screenWasOpen = screenOpen;

		Role layerBefore = layer;
		boolean ownScreen = screenOpen && GameScreens.current().getClass().getPackageName().startsWith("sand.controllermapper");
		Profile profile = profileActing(pad, settings, seconds, ownScreen);
		if (layerBefore != null && layer == null && value(pad, layerBefore) >= layerBefore.pressPoint) {
			// A toggle pushed off: the push is not also one for the rows on that button now back
			QUIET.add(layerBefore.input);
		}
		if (profile != acting) {
			if (acting != null && acting != settings.activeProfile()) {
				// A profile in for now is left: its toggles are forgotten, not on again the next time it is in
				for (Role role : acting.roles) {
					RUNS.remove(role);
				}
			}
			handOver(pad, profile);
			acting = profile;
		}

		// The special rows first: what they turn on goes for all the others this same frame
		boolean turboOn = false;
		boolean turboOff = false;
		double cursorFactor = 1;
		double viewFactor = 1;
		for (Role role : profile.roles) {
			if (role.output.type != Output.Type.SPECIAL || role.output.special == Output.Special.PROFILE || skipped(role)) {
				continue;
			}
			Run run = RUNS.computeIfAbsent(role, r -> new Run());
			Mode mode = role.mode == Mode.TOGGLE ? Mode.TOGGLE : Mode.HOLD;
			run.down = run.state.step(mode, value(pad, role) >= role.pressPoint, seconds, settings.turboPerSecond, false);
			if (run.down) {
				switch (role.output.special) {
					case TURBO_ON -> turboOn = settings.cheatFeatures;
					case TURBO_OFF -> turboOff = true;
					case SENSITIVITY -> {
						cursorFactor *= role.output.factor;
						viewFactor *= role.output.viewFactor;
					}
				}
			}
		}
		boolean world = minecraft.mouseHandler.isMouseGrabbed();
		double scale = world ? settings.viewPercent / 100.0 * viewFactor : settings.cursorPercent / 100.0 * cursorFactor;
		double moveX = 0;
		double moveY = 0;
		double scroll = 0;
		// In the rows' order: a modifier on an earlier row is down before the key or the click of a later one
		Set<InputConstants.Key> wanted = new LinkedHashSet<>();
		for (Role role : profile.roles) {
			Output output = role.output;
			if (output.type == Output.Type.SPECIAL || skipped(role)) {
				continue;
			}
			Run run = RUNS.computeIfAbsent(role, r -> new Run());
			double value = value(pad, role);
			if (output.isFlow()) {
				double share = Analog.shape(value, role.deadzone, role.curve) * seconds * scale;
				moveX += output.x * share;
				moveY += output.y * share;
				continue;
			}
			Mode mode = role.mode;
			if (mode == Mode.TURBO && turboOff) {
				mode = Mode.HOLD;
			} else if (mode == Mode.HOLD && turboOn && turboFits(output)) {
				mode = Mode.TURBO;
			}
			boolean down = run.state.step(mode, value >= role.pressPoint, seconds, settings.turboPerSecond, settings.cheatFeatures);
			if (output.repeats() && (mode == Mode.HOLD || mode == Mode.TOGGLE)) {
				// Held as a key on a keyboard is: once at once, then on and on after a wait
				int times = 0;
				if (down && !run.down) {
					times = 1;
					run.heldFor = 0;
					run.nextClick = output.repeatDelay;
				} else if (down) {
					run.heldFor += seconds;
					while (run.heldFor >= run.nextClick) {
						times++;
						run.nextClick += Math.max(Output.MIN_REPEAT_INTERVAL, output.repeatInterval);
					}
				}
				run.down = down;
				if (output.type == Output.Type.SCROLL) {
					scroll += output.y * times;
				} else {
					moveX += output.x * scale * times;
					moveY += output.y * scale * times;
				}
				continue;
			}
			if (output.isHeld()) {
				// Pressed and let go below, all rows together
				InputConstants.Key key = down ? resolve(output) : null;
				if (key != null) {
					wanted.add(key);
				}
				run.down = down;
				continue;
			}
			if (down == run.down) {
				continue;
			}
			run.down = down;
			if (!down) {
				continue;
			}
			switch (output.type) {
				case MOUSE_MOVE -> {
					moveX += output.x * scale;
					moveY += output.y * scale;
				}
				case SCROLL -> scroll += output.y;
				case NONE, SPECIAL, KEY, KEY_MAPPING -> {
				}
			}
		}
		// Only what differs: a key held by a row of the profile left and one of the profile come in stays down
		for (InputConstants.Key key : PRESSED.toArray(InputConstants.Key[]::new)) {
			if (!wanted.contains(key)) {
				InputSender.release(key);
				PRESSED.remove(key);
			}
		}
		for (InputConstants.Key key : wanted) {
			if (PRESSED.add(key)) {
				InputSender.press(key);
			}
		}
		if (settings.smoothing > 0) {
			// The movement goes out a share each frame, the rest kept: an exponential fall, the whole sent in the end
			double keep = Math.exp(-seconds / (settings.smoothing / (double) MapperSettings.MAX_SMOOTHING * SMOOTHING_SECONDS));
			pendingX += moveX;
			pendingY += moveY;
			moveX = pendingX * (1 - keep);
			moveY = pendingY * (1 - keep);
			pendingX -= moveX;
			pendingY -= moveY;
			if (Math.abs(pendingX) < 0.01 && Math.abs(pendingY) < 0.01) {
				pendingX = 0;
				pendingY = 0;
			}
		}
		InputSender.move(moveX, moveY);
		if (scroll != 0) {
			InputSender.scroll(scroll);
		}
	}

	/**
	 * The profile-changing rows of the profile in use: one on Switch puts its profile in use for good; one held or
	 * toggled on has its profile act for now. While another acts for now, only the row that put it in is read, so
	 * nothing changes it further, and that row's input does nothing there. On this mod's own screens none of them
	 * acts, as the screens show and change the profile in use; what is held there waits to be let go.
	 */
	private static Profile profileActing(PadState pad, MapperSettings settings, double seconds, boolean ownScreen) {
		Profile base = settings.activeProfile();
		if (layer != null && !base.roles.contains(layer)) {
			layer = null;
		}
		if (ownScreen) {
			for (Role role : base.roles) {
				if (role.output.type == Output.Type.SPECIAL && role.output.special == Output.Special.PROFILE) {
					RUNS.computeIfAbsent(role, r -> new Run()).state.prime(value(pad, role) >= role.pressPoint);
				}
			}
			layer = null;
			return base;
		}
		Role nowLayer = null;
		Profile layerProfile = null;
		for (Role role : base.roles) {
			if (role.output.type != Output.Type.SPECIAL || role.output.special != Output.Special.PROFILE || layer != null && role != layer) {
				continue;
			}
			Run run = RUNS.computeIfAbsent(role, r -> new Run());
			Mode mode = role.mode == Mode.SWITCH || role.mode == Mode.TOGGLE ? role.mode : Mode.HOLD;
			boolean on = run.state.step(mode, value(pad, role) >= role.pressPoint, seconds, settings.turboPerSecond, false);
			Profile to = settings.profile(role.output.profile);
			if (!on || to == null || to == base) {
				continue;
			}
			if (mode == Mode.SWITCH) {
				settings.active = settings.profiles.indexOf(to);
				MapperConfig.save();
				// The rows of the one left are done with: their toggles go off
				RUNS.keySet().removeIf(r -> !to.roles.contains(r));
				running = to;
				layer = null;
				return to;
			}
			if (nowLayer == null) {
				nowLayer = role;
				layerProfile = to;
			}
		}
		layer = nowLayer;
		return layerProfile != null ? layerProfile : base;
	}

	/** A row of the profile acting for now that is not read: one on the input that put it in, and those that change the profile. */
	private static boolean skipped(Role role) {
		if (layer == null) {
			return false;
		}
		return role.input != null && role.input.equals(layer.input)
				|| role.output.type == Output.Type.SPECIAL && role.output.special == Output.Special.PROFILE;
	}

	/**
	 * As another profile's rows begin to act: what is held then counts as held from before, so a row on Hold goes on
	 * at once and a key both press stays down, while a toggle, a tap or a switch waits for the next push.
	 */
	private static void handOver(PadState pad, Profile profile) {
		for (Role role : profile.roles) {
			Run run = RUNS.computeIfAbsent(role, r -> new Run());
			boolean pushed = value(pad, role) >= role.pressPoint;
			run.state.prime(pushed);
			if (role.output.repeats()) {
				// Not sent again at once for being held
				run.down = pushed && role.mode == Mode.HOLD;
				run.heldFor = 0;
				run.nextClick = role.output.repeatDelay;
			}
		}
	}

	private static double value(PadState pad, Role role) {
		double value = role.input == null ? 0 : pad.value(role.input);
		return value > 0 && QUIET.contains(role.input) ? 0 : value;
	}

	/** Whether the special row that turns the turbo on takes this row in: a held key that is not for moving, a screen and such. */
	public static boolean turboFits(Output output) {
		if (!output.isHeld()) {
			return false;
		}
		if (output.type == Output.Type.KEY_MAPPING && NO_TURBO.contains(output.key)) {
			return false;
		}
		InputConstants.Key key = resolve(output);
		if (key == null) {
			return false;
		}
		String name = key.getName();
		if (name.equals("key.keyboard.escape") || FUNCTION_KEY.matcher(name).matches()) {
			return false;
		}
		for (String mapping : NO_TURBO) {
			KeyMapping bound = KeyMapping.get(mapping);
			if (bound != null && !bound.isUnbound() && key.equals(((KeyMappingAccessor) bound).controllerMapper$key())) {
				return false;
			}
		}
		return true;
	}

	/** Every toggle that is on goes off, a profile toggled in among them; its key is let go on the same frame. */
	private static void dropToggles() {
		for (Run run : RUNS.values()) {
			// Only those: a held key let go and pressed again would act twice, as E closing the inventory it opened
			run.state.dropToggle();
		}
	}

	/** The key a row presses now: its own, or the one its key mapping is bound to. Null for none. */
	public static InputConstants.Key resolve(Output output) {
		if (output.type == Output.Type.KEY) {
			return keyByName(output.key);
		}
		if (output.type == Output.Type.KEY_MAPPING) {
			KeyMapping mapping = KeyMapping.get(output.key);
			if (mapping == null || mapping.isUnbound()) {
				return null;
			}
			return ((KeyMappingAccessor) mapping).controllerMapper$key();
		}
		return null;
	}

	public static InputConstants.Key keyByName(String name) {
		if (name == null || name.isEmpty()) {
			return null;
		}
		try {
			InputConstants.Key key = InputConstants.getKey(name);
			return key.equals(InputConstants.UNKNOWN) ? null : key;
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** Lets go of all that is held, but keeps the rows' toggles: what is still on is pressed again on the next frame. */
	private static void letGo() {
		for (Run run : RUNS.values()) {
			run.down = false;
		}
		PRESSED.clear();
		InputSender.releaseAll();
	}

	/** A device that could be read: its name, and whether the game's input library knows its gamepad layout. */
	public record Device(String name, boolean gamepad) {
	}

	/** The devices that could be read now. */
	public static List<Device> devices() {
		return testPad != null ? List.of(new Device(testPad.name(), testPad.isGamepad())) : READER.devices();
	}

	/** Lets go of all and forgets the rows' toggles, as after the rows change. */
	public static void stop() {
		RUNS.clear();
		PRESSED.clear();
		running = null;
		layer = null;
		acting = null;
		pendingX = 0;
		pendingY = 0;
		InputSender.releaseAll();
	}

	/** The next input pushed goes to the consumer, on the render thread. Nothing is sent meanwhile. */
	public static void capture(Consumer<PadInput> then) {
		capture = new PadCapture();
		captured = then;
	}

	public static void cancelCapture() {
		capture = null;
		captured = null;
	}

	public static boolean isCapturing() {
		return capture != null;
	}

	/** Controlify reads the same pad, so both act on it: said once, the first time a pad is there with it. */
	private static void controlifyNotice(Minecraft minecraft) {
		MapperSettings settings = MapperConfig.current;
		if (settings.controlifyNoticeShown || testPad != null || GameScreens.overlayOpen() || !FabricLoader.getInstance().isModLoaded(CONTROLIFY)) {
			return;
		}
		settings.controlifyNoticeShown = true;
		MapperConfig.save();
		SystemToast.add(GameScreens.toasts(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
				Component.translatable("controller_mapper.controlify.title"), Component.translatable("controller_mapper.controlify.body"));
		ControllerMapper.LOGGER.info("Controlify is here too and reads the same controller; turning it off in Controlify keeps them apart");
	}
}
