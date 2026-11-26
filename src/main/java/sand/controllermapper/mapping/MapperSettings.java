package sand.controllermapper.mapping;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** All that is saved: the profiles, which is in use, and the settings for all of them. */
public final class MapperSettings {
	public static final int MIN_TURBO = 2;
	public static final int MAX_TURBO = 100;
	public static final int MIN_CURSOR_PERCENT = 10;
	public static final int MAX_CURSOR_PERCENT = 200;

	public List<Profile> profiles = new ArrayList<>(List.of(Defaults.profile()));
	public int active;
	/** The cheat switch: the turbo works only with it on. Off by default, and off it does nothing whatever else says. */
	public boolean cheatFeatures;
	public int turboPerSecond = 10;
	/** The cursor on a screen moves this share of the movement that turns the camera in the world. */
	public int cursorPercent = 50;
	/** In the world, with no screen open: the camera turns by this share of the rows' movement. */
	public int viewPercent = 100;
	/** A toggle that is on goes off when a screen opens. */
	public boolean releaseTogglesOnScreen = true;
	/** How much the mouse's movement is smoothed, 0 for not at all: see Mapper. */
	public int smoothing;
	public static final int MAX_SMOOTHING = 100;
	/** The device read, by its name; "" for the first gamepad found. */
	public String device = "";
	/** The notice that Controlify reads the same pad is shown once. */
	public boolean controlifyNoticeShown;

	public Profile activeProfile() {
		return profiles.get(active);
	}

	/** The profile with this id; null if there is none. */
	public Profile profile(String id) {
		for (Profile profile : profiles) {
			if (profile.id.equals(id)) {
				return profile;
			}
		}
		return null;
	}

	public void repair() {
		if (profiles == null) {
			profiles = new ArrayList<>();
		}
		profiles.removeIf(profile -> profile == null);
		if (profiles.isEmpty()) {
			profiles.add(Defaults.profile());
		}
		profiles.forEach(Profile::repair);
		// A copied file could have two the same
		Set<String> ids = new HashSet<>();
		for (Profile profile : profiles) {
			if (!ids.add(profile.id)) {
				profile.id = new Profile().id;
				ids.add(profile.id);
			}
		}
		active = Math.max(0, Math.min(profiles.size() - 1, active));
		turboPerSecond = Math.max(MIN_TURBO, Math.min(MAX_TURBO, turboPerSecond));
		cursorPercent = Math.max(MIN_CURSOR_PERCENT, Math.min(MAX_CURSOR_PERCENT, cursorPercent));
		viewPercent = Math.max(MIN_CURSOR_PERCENT, Math.min(MAX_CURSOR_PERCENT, viewPercent));
		smoothing = Math.max(0, Math.min(MAX_SMOOTHING, smoothing));
		if (device == null) {
			device = "";
		}
	}
}
