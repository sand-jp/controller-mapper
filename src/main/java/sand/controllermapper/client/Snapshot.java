package sand.controllermapper.client;

import com.google.gson.Gson;
import sand.controllermapper.Mapper;
import sand.controllermapper.MapperConfig;
import sand.controllermapper.mapping.MapperSettings;

/** All the settings as they were, to put back on a Cancel. Compared as text, so any change is seen. */
final class Snapshot {
	private static final Gson GSON = new Gson();
	private final String saved = now();
	private int frames;
	private boolean changed;

	private static String now() {
		return GSON.toJson(MapperConfig.current);
	}

	/** Checked every few frames: the text of all the rows is not free to make. */
	boolean changed() {
		if (frames-- <= 0) {
			frames = 5;
			changed = !saved.equals(now());
		}
		return changed;
	}

	void restore() {
		MapperSettings read = GSON.fromJson(saved, MapperSettings.class);
		read.repair();
		MapperConfig.current = read;
		Mapper.stop();
		MapperConfig.save();
	}
}
